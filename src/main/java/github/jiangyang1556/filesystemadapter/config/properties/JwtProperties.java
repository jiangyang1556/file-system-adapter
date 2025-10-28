package github.jiangyang1556.filesystemadapter.config.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * @ClassName JwtProperties
 * @Description 从yml文件中读取配置信息
 * @Author jiangyang1556
 * @Date 2025/10/23 18:46
 * @Version 1.0
 **/

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
    /**
     * 签名密钥
     */
    private String secret;

    /**
     * Access Token 过期时间（毫秒）
     */
    private long accessExpiration;

    /**
     * Refresh Token 过期时间（毫秒）
     */
    private long refreshExpiration;

}

