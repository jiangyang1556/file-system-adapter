package github.jiangyang1556.filesystemadapter.config;

import github.jiangyang1556.filesystemadapter.config.properties.MinioProperties;
import io.minio.MinioAsyncClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @ClassName MinioConfig
 * @Description 向容器中注入Minio客户端
 * @Author jiangyang1556
 * @Date 2025/10/24 15:08
 * @Version 1.0
 **/
@Configuration
public class MinioConfig {
    @Autowired
    private MinioProperties minioProperties;

    @Bean
    public AsyncMinioClient minioClient() {
        MinioAsyncClient minioAsyncClient = MinioAsyncClient.builder()
                .endpoint(minioProperties.getEndPoint())
                .credentials(minioProperties.getAccessKey(), minioProperties.getSecretKey())
                .build();
        return new AsyncMinioClient(minioAsyncClient);
    }
}
