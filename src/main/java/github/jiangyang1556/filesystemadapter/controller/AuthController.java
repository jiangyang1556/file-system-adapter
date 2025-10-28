package github.jiangyang1556.filesystemadapter.controller;
import github.jiangyang1556.filesystemadapter.common.result.Result;
import github.jiangyang1556.filesystemadapter.model.entity.JwtToken;
import github.jiangyang1556.filesystemadapter.model.entity.User;
import github.jiangyang1556.filesystemadapter.model.dto.LoginRequestDTO;
import github.jiangyang1556.filesystemadapter.service.UserService;
import github.jiangyang1556.filesystemadapter.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * @ClassName AuthController
 * @Description 授权控制器
 * @Author jiangyang1556
 * @Date 2025/10/23 18:54
 * @Version 1.0
 **/

@Slf4j
@RestController
@RequestMapping("/auth")
public class AuthController {
    @Autowired
    private UserService userService;
    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/register")
    public Result<String> register(@RequestBody LoginRequestDTO loginRequestDTO) {
        User user = new User();
        user.setPassword(loginRequestDTO.getPassword());
        user.setUsername(loginRequestDTO.getUsername());
        userService.register(user);
        return Result.success("注册成功");
    }

    @PostMapping("/login")
    public Result<JwtToken> login(LoginRequestDTO loginRequestDTO) {
        JwtToken jwtToken = userService.login(loginRequestDTO);
        return Result.success(jwtToken);
    }

    /**
     * 刷新access token
     * @param refreshToken
     * @return
     */
    @PostMapping("/refresh")
    public Result<JwtToken> refreshToken(@RequestParam String refreshToken) {
        if (!jwtUtil.isTokenValid(refreshToken) || jwtUtil.isExpired(refreshToken)) {
            log.info("refresh token: {} is invalid", refreshToken);
            return Result.success(null);
        }
        Long userId = jwtUtil.getUserId(refreshToken);
        User user = userService.getUserById(userId);
        String newAccessToken = jwtUtil.generateAccessToken(user);
        JwtToken jwtToken = new JwtToken(newAccessToken, refreshToken);
        return Result.success(jwtToken);
    }

    /**
     * 退出后拉黑 refresh token
     * @return
     */
    @PostMapping("/logout")
    public Result<String> logout() {
        SecurityContextHolder.clearContext();
        return Result.success("注销成功");
    }
}


