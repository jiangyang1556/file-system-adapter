package github.jiangyang1556.filesystemadapter.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * @ClassName OnlyOfficeConfig
 * @Description 注册onlyOffice节点
 * @Author jiangyang1556
 * @Date 2025/10/23 17:14
 * @Version 1.0
 **/
@Configuration
public class OnlyOfficeConfig {
    // 注册onlyoffice节点
    @Bean
    public List<String> onlyofficeNodes() {
        return List.of(
                "http://192.168.116.94:8888",
                "http://192.168.116.94:8890"
        );
    }
    // 探测onlyoffice节点活性使用
    @Bean
    public RestTemplate restTemplate() {
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(2000);
        return new RestTemplate(factory);
    }

}
