package github.jiangyang1556.filesystemadapter.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import github.jiangyang1556.filesystemadapter.common.constant.CommonConstants;
import github.jiangyang1556.filesystemadapter.common.enums.ErrorCode;
import github.jiangyang1556.filesystemadapter.common.result.Result;
import github.jiangyang1556.filesystemadapter.config.SecurityConfig;
import github.jiangyang1556.filesystemadapter.config.properties.MinioProperties;
import github.jiangyang1556.filesystemadapter.model.entity.File;
import github.jiangyang1556.filesystemadapter.model.entity.User;
import github.jiangyang1556.filesystemadapter.model.dto.FileUploadDTO;
import github.jiangyang1556.filesystemadapter.model.vo.UploadUrlVO;
import github.jiangyang1556.filesystemadapter.mapper.FileMapper;
import github.jiangyang1556.filesystemadapter.service.FileService;
import github.jiangyang1556.filesystemadapter.util.BeanCopyUtil;
import github.jiangyang1556.filesystemadapter.util.MinioUtil;
import github.jiangyang1556.filesystemadapter.util.RedisUtil;
import io.minio.GetObjectResponse;
import io.minio.StatObjectResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.io.BufferedOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @ClassName FileServiceImpl
 * @Description 文件服务
 * @Author jiangyang1556
 * @Date 2025/10/24 15:29
 * @Version 1.0
 **/
@Service
@Slf4j
public class FileServiceImpl extends ServiceImpl<FileMapper, File> implements FileService {
    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private MinioUtil minioUtil;
    @Autowired
    private FileMapper fileMapper;
    @Autowired
    private MinioProperties minioProperties;

    @Override
    public Result<FileUploadDTO> checkFileByMD5(String md5) {
        // 1. 检查MD5是否在redis中
        log.info("check md5:{} in redis", md5);
        User user = (User) SecurityContextHolder.getContext().getAuthentication();
        md5 = md5 + "-" + user.getId();
        FileUploadDTO fileUploadDTO = (FileUploadDTO) redisUtil.get(CommonConstants.RedisKey.MD5_PREFIX_KEY + md5);
        if (fileUploadDTO != null) {
            // 单文件上传 不用获取分片
            if(fileUploadDTO.getChunkCount() == 1 || fileUploadDTO.getUploadId() == null){
                return Result.success(ErrorCode.UPLOAD_SUCCESS, fileUploadDTO);
            }
            // 分片上传 需要获取分片
            List<Integer> listParts = minioUtil.getListParts(fileUploadDTO.getObject(), fileUploadDTO.getUploadId());
            fileUploadDTO.setListParts(listParts);
            return Result.success(ErrorCode.UPLOADING, fileUploadDTO);
        }
        log.info("md5:{} is not exist in redis", md5);
        // 2.检查MD5是否在mysql中
        File file = fileMapper.selectOne(new LambdaQueryWrapper<File>().eq(File::getMd5, md5));
        if (file != null) {
            log.info("md5:{} is exist in mysql", md5);
            FileUploadDTO dbFileInfoDTO = BeanCopyUtil.copyBean(file, FileUploadDTO.class);
            return Result.success(ErrorCode.UPLOAD_SUCCESS, dbFileInfoDTO);
        }
        log.info("md5:{} is not exist in mysql", md5);
        // 3. md5不在redis和mysql中
        return Result.success(ErrorCode.NOT_UPLOADED, null);
    }

    @Override
    public Result<UploadUrlVO> initMultipartUpload(FileUploadDTO fileUploadDTO) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication();
        String md5RedisKey = CommonConstants.RedisKey.MD5_PREFIX_KEY + fileUploadDTO.getMd5() + "-" + user.getId();
        FileUploadDTO redisFileUploadDto = (FileUploadDTO) redisUtil.get(md5RedisKey);
        // 如果Redis中存在该MD5的记录 以Redis中为主
        String object;
        // 1. 不是第一次初始化上传信息 直接使用redis中的数据
        if (redisFileUploadDto != null) {
            fileUploadDTO = redisFileUploadDto;
            object = redisFileUploadDto.getObject();
        } else {
            // 2.第一次初始化上传
            String originFileName = fileUploadDTO.getOriginFileName();
            String subfix = FileUtil.extName(originFileName);
            String fileName = FileUtil.mainName(originFileName);
            // 对文件重命令，并以年月日作为文件名前缀
            String nestFile = DateUtil.format(LocalDateTime.now(), "yyyy/MM/dd");
            object = nestFile + "/" + fileName + "_" + fileUploadDTO.getMd5() + "." + subfix;

            fileUploadDTO.setObject(object).setType(subfix);
        }
        UploadUrlVO uploadUrlVO;
        // 单文件上传
        if (fileUploadDTO.getChunkCount() == 1) {
            log.info("md5: {} single upload", fileUploadDTO.getMd5());
            uploadUrlVO = minioUtil.initSingleObjectUpload(fileUploadDTO.getContentType(), object);
        } else {
            log.info("md5: {} multipart upload", fileUploadDTO.getMd5());
            uploadUrlVO = minioUtil.initMultipartUpload(fileUploadDTO, object);
        }
        fileUploadDTO.setUploadId(uploadUrlVO.getUploadId());

        redisUtil.set(md5RedisKey, fileUploadDTO, minioProperties.getBreakPointTime(), TimeUnit.MILLISECONDS);
        return Result.success(uploadUrlVO);
    }

    /**
     * 文件合并逻辑
     *
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> mergeMultipartUpload(String md5) {
        User currentUser = ((User) SecurityContextHolder.getContext().getAuthentication());
        String md5RedisKey = CommonConstants.RedisKey.MD5_PREFIX_KEY + md5 + "-" + currentUser.getId();
        FileUploadDTO redisFileUploadDTO = (FileUploadDTO) redisUtil.get(md5RedisKey);
        if (redisFileUploadDTO != null) {
            String url = StrUtil.format("{}/{}/{}", minioProperties.getEndPoint(), minioProperties.getBucket(), redisFileUploadDTO.getObject());
            File file = BeanCopyUtil.copyBean(redisFileUploadDTO, File.class);
            file.setUrl(url)
                    .setBucket(minioProperties.getBucket())
                    .setCreateTime(LocalDateTime.now())
                    .setUpdateTime(LocalDateTime.now());
            Integer chunkCount = redisFileUploadDTO.getChunkCount();
            boolean isSuccess = chunkCount == 1 || minioUtil.mergeMultipartUpload(redisFileUploadDTO.getObject(), redisFileUploadDTO.getUploadId());
            // 文件合并成功后需要在数据库中插入一条记录 并删除在缓存中的记录
            if (isSuccess) {
                // 从SpringSecurity中拿到当前请求的用户信息
                file.setUserId(currentUser.getId());
                fileMapper.insert(file);
                redisUtil.del(md5RedisKey);
                return Result.success(ErrorCode.SUCCESS, url);
            }
        } else {
            log.info("MD5:{} 在缓存中的记录已过期，无法完成合并", md5);
        }
        return Result.success(ErrorCode.UPLOAD_FILE_FAILED, null);
    }

    private static final int BUFFER_SIZE = 1024 * 64;
    @Override
    public ResponseEntity<byte[]> downloadMultipartFile(Long id, HttpServletRequest request, HttpServletResponse response) {
        // redis 缓存当前文件信息，避免分片下载时频繁查库
        String redisKey = CommonConstants.RedisKey.DOWNLOAD_PREFIX_KEY + id;
        File file = null;
        File redisFile = (File) redisUtil.get(redisKey);
        if (redisFile == null) {
            File dbFile = fileMapper.selectById(id);
            if (dbFile == null) {
                return null;
            } else {
                file = dbFile;
                redisUtil.set(redisKey, file, 1, TimeUnit.DAYS);
            }
        } else {
            file = redisFile;
        }

        String range = request.getHeader("Range");
        String fileName = file.getOriginFileName();
        log.info("minio file {} is downloading", file.getObject());
        // 获取 bucket 桶中的文件元信息，获取不到会抛出异常
        StatObjectResponse objectResponse = minioUtil.statObject(file.getObject());
        long startByte = 0; // 开始下载位置
        long fileSize = objectResponse.size();
        long endByte = fileSize - 1; // 结束下载位置
        log.info("file total len is: {}, cur range is: {}", fileSize, range);

        // 存在 range，需要根据前端下载长度进行下载，即分段下载
        // 例如：range=bytes=0-52428800
        if (range != null && range.contains("bytes=") && range.contains("-")) {
            range = range.substring(range.lastIndexOf("=") + 1).trim(); // 0-52428800
            String[] ranges = range.split("-");
            // 判断range的类型
            if (ranges.length == 1) {
                // -endByte
                if (range.startsWith("-")) endByte = Long.parseLong(ranges[0]);
                // startByte-
                if (range.endsWith("-")) startByte = Long.parseLong(ranges[0]);
            } else if (ranges.length == 2) {
                // startByte-endByte
                startByte = Long.parseLong(ranges[0]);
                endByte = Long.parseLong(ranges[1]);
            }
        }

        // 下载长度要小于文件总长度
        long contentLength = Math.min(endByte - startByte + 1, fileSize - startByte);
        // 文件类型
//        String contentType = request.getServletContext().getMimeType(fileName);

        // 解决下载文件时文件名乱码问题
        byte[] fileNameBytes = fileName.getBytes(StandardCharsets.UTF_8);
        fileName = new String(fileNameBytes, StandardCharsets.ISO_8859_1);

        // 响应头设置---------------------------------------------------------------------------------------------
        // 断点续传，获取部分字节内容：
        response.setHeader("Accept-Ranges", "bytes");
        // http状态码要为206：表示获取部分内容,SC_PARTIAL_CONTENT,若部分浏览器不支持，改成 SC_OK
        response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
//        response.setContentType(contentType);
        response.setHeader("Last-Modified", objectResponse.lastModified().toString());
        response.setHeader("Content-Disposition", "attachment;filename=" + fileName);
        response.setHeader("Content-Length", String.valueOf(contentLength));
        // Content-Range，格式为：[要下载的开始位置]-[结束位置]/[文件总大小]
        response.setHeader("Content-Range", "bytes " + startByte + "-" + endByte + "/" + objectResponse.size());
        response.setHeader("ETag", "\"".concat(objectResponse.etag()).concat("\""));
        response.setContentType("application/octet-stream;charset=UTF-8");

        try(GetObjectResponse stream = minioUtil.getObject(objectResponse.object(), startByte, contentLength);
            BufferedOutputStream os = new BufferedOutputStream(response.getOutputStream())) {
            // 将读取的文件写入到 OutputStream
            byte[] bytes = new byte[BUFFER_SIZE];
            long bytesWritten = 0;
            int bytesRead = -1;
            while ((bytesRead = stream.read(bytes)) != -1) {
                if (bytesWritten + bytesRead >= contentLength) {
                    // 读多了不全写入
                    os.write(bytes, 0, (int) (contentLength - bytesWritten));
                    break;
                } else {
                    // 读的正好则直接写出
                    os.write(bytes, 0, bytesRead);
                    bytesWritten += bytesRead;
                }
            }
            os.flush();
            response.flushBuffer();
            return new ResponseEntity<>(bytes, HttpStatus.OK);
        } catch (Exception e) {
            log.error("分块下载时出错");
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public Result<List<File>> getFileList(Long userId) {
        List<File> fileList = fileMapper.selectList(new LambdaQueryWrapper<File>().eq(File::getUserId, userId));
        return Result.success(fileList);
    }
    @Transactional
    @Override
    public void saveEditedFile(String downloadUrl, Long fileId) {

        File file = getById(fileId);
        long contentLength;
        String contentType;
        try{
            // 调用minio工具修改
            contentLength = minioUtil.uploadFromUrl(file.getObject(), downloadUrl);
            log.info("文件: {}的修改前大小: {}, 修改后大小: {}", file.getOriginFileName(), file.getSize(), contentLength);
            // 修改数据库中记录
            file.setSize(contentLength);
            file.setUpdateTime(LocalDateTime.now());
            updateById(file);
        } catch (Exception ex) {
            throw new RuntimeException("获取文件元信息出错", ex.getCause());
        }
    }
}
