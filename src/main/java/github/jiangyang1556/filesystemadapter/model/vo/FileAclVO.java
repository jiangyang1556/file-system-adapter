package github.jiangyang1556.filesystemadapter.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @ClassName FileAclVO
 * @Description FileAclVO
 * @Author jiangyang1556
 * @Date 2025/10/27 10:02
 * @Version 1.0
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileAclVO {
    private Long fileId;
    private Long userId;
    private String fileName;
    private String permissionType;
    private LocalDateTime expireTime;
}
