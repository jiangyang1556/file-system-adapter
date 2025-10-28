package github.jiangyang1556.filesystemadapter.util;

import com.google.common.collect.HashMultimap;
import github.jiangyang1556.filesystemadapter.common.enums.ErrorCode;
import github.jiangyang1556.filesystemadapter.common.exception.BusinessException;
import github.jiangyang1556.filesystemadapter.config.AsyncMinioClient;
import github.jiangyang1556.filesystemadapter.config.properties.MinioProperties;
import github.jiangyang1556.filesystemadapter.model.dto.FileUploadDTO;
import github.jiangyang1556.filesystemadapter.model.vo.UploadUrlVO;
import io.minio.*;
import io.minio.http.Method;
import io.minio.messages.Part;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @ClassName MinioUtil
 * @Description MinIO工具包
 * @Author jiangyang1556
 * @Date 2025/10/24 15:31
 * @Version 1.0
 **/
@Slf4j
@Component
public class MinioUtil {
    @Autowired
    private AsyncMinioClient minioClient;
    @Autowired
    private MinioProperties minioProperties;

    /**
     * 获取已上传的分片的编号集合
     */
    @SneakyThrows
    public List<Integer> getListParts(String object, String uploadId) {
        List<Part> parts = getParts(object, uploadId);
        return parts.stream()
                .map(Part::partNumber)
                .collect(Collectors.toList());
    }

    @SneakyThrows
    public String getPresignedObject(String objectName) {
        return minioClient.getPresignedObjectUrl(
                GetPresignedObjectUrlArgs.builder()
                        .method(Method.GET)
                        .bucket(minioProperties.getBucket())
                        .object(objectName)
                        .expiry(minioProperties.getExpiry(), TimeUnit.MILLISECONDS)
                        .build()
        );
    }

    public long uploadFromUrl(String objectName, String downloadUrl) throws Exception {
        URL url = new URL(downloadUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(60000);

        int responseCode = connection.getResponseCode();
        if (responseCode != 200) {
            throw new IOException("下载失败: HTTP " + responseCode);
        }

        String actualContentType = connection.getContentType();
        long actualLength = connection.getContentLengthLong();

        try (InputStream in = connection.getInputStream()) {
            log.info("开启:{}的Stream流", downloadUrl);
            PutObjectArgs.Builder builder = PutObjectArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .object(objectName)
                    .contentType(actualContentType != null ? actualContentType : "application/octet-stream");

            // 注意: 若 contentLength < 0，用 -1 表示未知长度
            builder.stream(in, actualLength > 0 ? actualLength : -1, 10485760);

            minioClient.putObject(builder.build());
            log.info("上传成功: type={}, length={}", actualContentType, actualLength);

            return actualLength;
        } finally {
            connection.disconnect();
            log.info("关闭: {}的Stream流", downloadUrl);
        }

    }
    /**
     * 初始化单文件上传
     * 单文件上传
     */
    public UploadUrlVO initSingleObjectUpload(String contentType, String object) {
        try {
            log.info("init single object upload: object={}", object);

            HashMultimap<String, String> headers = HashMultimap.create();
            headers.put("Content-Type",
                    StringUtils.hasText(contentType) ? contentType : "application/octet-stream");

            String url = minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.PUT)
                            .bucket(minioProperties.getBucket())
                            .object(object)
                            .extraHeaders(headers)
                            .expiry(minioProperties.getExpiry(), TimeUnit.MILLISECONDS)
                            .build());

            return new UploadUrlVO(null, List.of(url)); // 单文件上传无需 uploadId

        } catch (Exception e) {
            log.error("单文件上传失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.UPLOAD_FILE_FAILED);
        }
    }

    /**
     * 初始化分片上传
     */
    public UploadUrlVO initMultipartUpload(FileUploadDTO uploadDTO, String object) {

        Integer chunkCount = uploadDTO.getChunkCount();
        String contentType = uploadDTO.getContentType();
        String uploadId = uploadDTO.getUploadId();

        try {
            log.info("init multipart upload: object={}, chunkCount={}", object, chunkCount);

            //准备请求头
            HashMultimap<String, String> headers = HashMultimap.create();
            headers.put("Content-Type",
                    StringUtils.hasText(contentType) ? contentType : "application/octet-stream");

            // 如果没有 uploadId，说明是首次上传
            if (!StringUtils.hasText(uploadId)) {
                uploadId = minioClient.initMultipartPartUpload(
                        minioProperties.getBucket(), null, object, headers, null);
                log.info("Created new multipart upload: uploadId={}", uploadId);
            } else {
                log.info("Resume multipart upload: uploadId={}", uploadId);
            }

            //为每个分片生成独立预签名上传 URL
            List<String> uploadUrls = new ArrayList<>();

            for (int i = 1; i <= chunkCount; i++) { // 注意 partNumber 从 1 开始
                Map<String, String> partParams = new HashMap<>();
                partParams.put("uploadId", uploadId);
                partParams.put("partNumber", String.valueOf(i));

                String uploadUrl = minioClient.getPresignedObjectUrl(
                        GetPresignedObjectUrlArgs.builder()
                                .method(Method.PUT) // 分片上传必须是 PUT
                                .bucket(minioProperties.getBucket())
                                .object(object)
                                .expiry(minioProperties.getExpiry(), TimeUnit.MILLISECONDS)
                                .extraQueryParams(partParams)
                                .build());

                uploadUrls.add(uploadUrl);
            }
            log.info("Generated {} upload URLs (expiry={}ms)", uploadUrls.size(),minioProperties.getBreakPointTime());

            return new UploadUrlVO(uploadId, uploadUrls);

        } catch (Exception ex) {
            log.error("init multipart upload fail: object={}, chunkCount={}", object, chunkCount);
            throw new BusinessException(ErrorCode.UPLOAD_FILE_FAILED);
        }
    }

    /**
     * 合并分片
     * 返回合并后文件的唯一标识
     */
    public boolean mergeMultipartUpload(String object, String uploadId) {
        log.info("Merging multipart file: bucket={}, object={}, uploadId={}",
                minioProperties.getBucket(), object, uploadId);
        try {
            List<Part> parts = getParts(object, uploadId);
            parts.sort(Comparator.comparingInt(Part::partNumber));

            minioClient.mergeMultipartUpload(
                    minioProperties.getBucket(), null, object, uploadId, parts.toArray(new Part[0]), null, null);
            log.info("Multipart file merged successfully: {}", object);
            return true;
        } catch (Exception e) {
            log.error("Failed to merge multipart file: object={}, uploadId={}", object, uploadId, e);
            return false;
        }
    }


    /**
     * 获取文件元信息和文件内容
     */
    @SneakyThrows
    public StatObjectResponse statObject(String object) {
        try {
            return minioClient
                    .statObject(StatObjectArgs.builder()
                            .bucket(minioProperties.getBucket())
                            .object(object)
                            .build()).get();
        } catch (Exception ex) {
            log.warn("Object not found: {}", object);
            throw ex;
        }
    }

    /**
     * 获取文件
     */
    @SneakyThrows
    public GetObjectResponse getObject(String object, Long offset, Long contentLength) {
        return minioClient
                .getObject(GetObjectArgs.builder()
                        .bucket(minioProperties.getBucket())
                        .object(object)
                        .offset(offset)
                        .length(contentLength)
                        .build()).get();
    }

    /**
     * 获取分片 List<Part>
     */
    private List<Part> getParts(String object, String uploadId) throws Exception {
        int marker = 0;
        List<Part> parts = new ArrayList<>();

        while (true) {
            ListPartsResponse resp = minioClient.listMultipart(
                    minioProperties.getBucket(), null, object, 1000, marker, uploadId, null, null);

            List<Part> chunkList = resp.result().partList();
            if (chunkList != null) {
                parts.addAll(chunkList);
            }

            if (!resp.result().isTruncated()) break;
            marker = resp.result().nextPartNumberMarker();
        }
        parts.sort(Comparator.comparingInt(Part::partNumber));
        log.info("Fetched {} parts for object={}, uploadId={}", parts.size(), object, uploadId);
        return parts;
    }

}
