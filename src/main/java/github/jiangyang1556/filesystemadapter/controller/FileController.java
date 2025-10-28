package github.jiangyang1556.filesystemadapter.controller;

import github.jiangyang1556.filesystemadapter.common.result.Result;
import github.jiangyang1556.filesystemadapter.mapper.FileAclMapper;
import github.jiangyang1556.filesystemadapter.model.entity.File;
import github.jiangyang1556.filesystemadapter.model.dto.FileUploadDTO;
import github.jiangyang1556.filesystemadapter.model.entity.FileAcl;
import github.jiangyang1556.filesystemadapter.model.entity.User;
import github.jiangyang1556.filesystemadapter.model.vo.FileAclVO;
import github.jiangyang1556.filesystemadapter.model.vo.UploadUrlVO;
import github.jiangyang1556.filesystemadapter.service.FileAclService;
import github.jiangyang1556.filesystemadapter.service.FileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/files")
@Slf4j
public class FileController {
    @Autowired
    private FileService fileService;

    /**
     * 检查文件是否存在
     */
    @GetMapping("/multipart/check/{md5}")
    public Result<FileUploadDTO> checkFileByMd5(@PathVariable String md5) {
        log.info("check file md5: {}", md5);
        return fileService.checkFileByMD5(md5);
    }

    /**
     * 初始化文件分片地址及相关数据
     */
    @PostMapping("/multipart/init")
    public Result<UploadUrlVO> initMultiPartUpload(@RequestBody FileUploadDTO fileUploadDTO) {
        log.info("init multipart: {}", fileUploadDTO);
        return fileService.initMultipartUpload(fileUploadDTO);
    }

    /**
     * 文件合并（单文件不会合并，仅信息入库）
     */
    @PostMapping("/multipart/merge/{md5}")
    public Result<String> mergeMultipartUpload(@PathVariable String md5) {
        log.info("md5: {} try to merge", md5);
        return fileService.mergeMultipartUpload(md5);
    }

    /**
     * 下载文件（分片）
     */
    @GetMapping("/download/{id}")
    public ResponseEntity<byte[]> downloadMultipartFile(@PathVariable Long id, HttpServletRequest request, HttpServletResponse response) throws Exception {
        log.info("download file where id is: {}", id);
        return fileService.downloadMultipartFile(id, request, response);
    }

    @GetMapping("/list")
    public Result<List<File>> getFileList() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return fileService.getFileList(user.getId());
    }

    @Autowired
    private FileAclService fileAclService;

    @GetMapping("/shared-with-me")
    public Result<List<FileAclVO>> getSharedWithMeFile() {
        // 1.从上下文中获取用户信息
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        // 2.查数据库找到分享给他的未过期的文件
        List<FileAclVO> fileAclList = fileAclService.findFilesSharedWithUser(user.getId());
        // 3.返回
        return Result.success(fileAclList);
    }

    @PutMapping("/add-permission")
    public Result<Void> addFilePermission(@RequestBody FileAcl fileAcl) {
        log.info("fileAcl:{}", fileAcl);
        fileAclService.addPermission(fileAcl);
        return Result.success();
    }
}
