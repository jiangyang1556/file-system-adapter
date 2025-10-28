package github.jiangyang1556.filesystemadapter.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @ClassName MinioProperties
 * @Description MinIO属性
 * @Author jiangyang1556
 * @Date 2025/10/24 15:00
 * @Version 1.0
 **/

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "minio")
public class MinioProperties {
    private String endPoint;
    private String bucket;
    private String accessKey;
    private String secretKey;
    private Integer expiry;
    private Integer breakPointTime;
}
