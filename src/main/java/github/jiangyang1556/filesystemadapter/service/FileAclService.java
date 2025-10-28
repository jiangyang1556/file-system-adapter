package github.jiangyang1556.filesystemadapter.service;

import com.baomidou.mybatisplus.extension.service.IService;
import github.jiangyang1556.filesystemadapter.model.entity.File;
import github.jiangyang1556.filesystemadapter.model.entity.FileAcl;
import github.jiangyang1556.filesystemadapter.model.vo.FileAclVO;

import java.util.List;

public interface FileAclService extends IService<FileAcl> {
    List<FileAclVO> findFilesSharedWithUser(Long userId);
    void addPermission(FileAcl fileAcl);
}
