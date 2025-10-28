package github.jiangyang1556.filesystemadapter.config;

import com.google.common.collect.Multimap;
import io.minio.CreateMultipartUploadResponse;
import io.minio.ListPartsResponse;
import io.minio.MinioAsyncClient;
import io.minio.ObjectWriteResponse;
import io.minio.messages.Part;


/**
 * @ClassName AsyncMinioClient
 * @Description Minio异步客户端异步转同步使用
 * @Author jiangyang1556
 * @Date 2025/10/24 15:12
 * @Version 1.0
 **/

public class AsyncMinioClient extends MinioAsyncClient {
    public AsyncMinioClient(MinioAsyncClient client) {
        super(client);
    }

    /**
     * 初始化分片上传
     * 返回获取上传任务ID
     */
    public String initMultipartPartUpload(String bucket, String region, String object,
                                          Multimap<String, String> headers, Multimap<String, String> extraQueryParams) throws Exception {
        CreateMultipartUploadResponse response = super.createMultipartUploadAsync(bucket, region, object, headers, extraQueryParams).get();
        return response.result().uploadId();
    }

    /**
     * 分片上传完成后合并分片
     * 返回最终合并对象的唯一标识etag和versionID
     */
    public ObjectWriteResponse mergeMultipartUpload(String bucketName, String region, String objectName, String uploadId,
                                                    Part[] parts, Multimap<String, String> extraHeaders, Multimap<String, String> extraQueryParams) throws Exception {
        return super.completeMultipartUploadAsync(bucketName, region, objectName, uploadId, parts, extraHeaders, extraQueryParams).get();
    }
    /**
     * 获取分片信息
     * 返回分片集合
     */
    public ListPartsResponse listMultipart(String bucketName, String region, String objectName, Integer maxParts, Integer partNumberMarker, String uploadId, Multimap<String, String> extraHeaders, Multimap<String, String> extraQueryParams) throws Exception {
        return super.listPartsAsync(bucketName, region, objectName, maxParts, partNumberMarker, uploadId, extraHeaders, extraQueryParams).get();
    }
}
