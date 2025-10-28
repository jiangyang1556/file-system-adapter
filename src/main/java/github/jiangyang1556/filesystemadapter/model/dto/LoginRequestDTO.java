package github.jiangyang1556.filesystemadapter.model.dto;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * @ClassName LoginRequestDTO
 * @Description 登录请求体
 * @Author jiangyang1556
 * @Date 2025/10/25 14:20
 * @Version 1.0
 **/
@Data
@Accessors(chain = true)
public class LoginRequestDTO {
    private String username;
    private String password;
}
