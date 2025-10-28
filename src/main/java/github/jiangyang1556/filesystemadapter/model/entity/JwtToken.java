package github.jiangyang1556.filesystemadapter.model.entity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
/**
 * @ClassName JwtToken
 * @Description 返回给前端token对象
 * @Author jiangyang1556
 * @Date 2025/10/23 18:52
 * @Version 1.0
 **/

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtToken {
    private String accessToken;
    private String refreshToken;
}

