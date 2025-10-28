package github.jiangyang1556.filesystemadapter.service;

import github.jiangyang1556.filesystemadapter.model.entity.JwtToken;
import github.jiangyang1556.filesystemadapter.model.entity.User;
import github.jiangyang1556.filesystemadapter.model.dto.LoginRequestDTO;

/**
* @author jiangyang1556
* @description 表user的数据库操作Service
* @createDate 2025-10-23 18:36:37
*/
public interface UserService {
    JwtToken login(LoginRequestDTO loginRequestDTO);
    void register(User user);
    void logout();
    User getUserByName(String username);
    User getUserById(Long userId);
}
