package github.jiangyang1556.filesystemadapter.service.impl;

import github.jiangyang1556.filesystemadapter.common.exception.BusinessException;
import github.jiangyang1556.filesystemadapter.model.entity.JwtToken;
import github.jiangyang1556.filesystemadapter.model.entity.User;
import github.jiangyang1556.filesystemadapter.model.dto.LoginRequestDTO;
import github.jiangyang1556.filesystemadapter.mapper.UserMapper;
import github.jiangyang1556.filesystemadapter.service.UserService;
import github.jiangyang1556.filesystemadapter.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/**
* @author jiangyang1556
* @description user的数据库操作Service实现
* @createDate 2025-10-23 18:36:37
*/

@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private JwtUtil jwtUtil;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public JwtToken login(LoginRequestDTO loginRequestDTO) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, loginRequestDTO.getUsername())
        );
        if (user == null || !passwordEncoder.matches(loginRequestDTO.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }

        String access = jwtUtil.generateAccessToken(user);
        String refresh = jwtUtil.generateRefreshToken(user);
        return new JwtToken(access, refresh);
    }

    @Override
    @Transactional
    public void register(User user) {
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("USER");
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("用户名已存在");
        }
    }


    @Override
    public void logout() {

    }

    @Override
    public User getUserByName(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
    }

    @Override
    public User getUserById(Long userId) {
        return userMapper.selectById(userId);
    }
}





