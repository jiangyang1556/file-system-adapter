package github.jiangyang1556.filesystemadapter.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import github.jiangyang1556.filesystemadapter.common.exception.BusinessException;
import github.jiangyang1556.filesystemadapter.mapper.FileAclMapper;
import github.jiangyang1556.filesystemadapter.model.entity.File;
import github.jiangyang1556.filesystemadapter.model.entity.FileAcl;
import github.jiangyang1556.filesystemadapter.model.vo.FileAclVO;
import github.jiangyang1556.filesystemadapter.service.FileAclService;
import github.jiangyang1556.filesystemadapter.util.BeanCopyUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @ClassName FileAclServiceImpl
 * @Description TODO
 * @Author jiangyang1556
 * @Date 2025/10/27 9:31
 * @Version 1.0
 **/
@Service
public class FileAclServiceImpl extends ServiceImpl<FileAclMapper, FileAcl> implements FileAclService {
    @Autowired
    private FileAclMapper fileAclMapper;

    @Override
    public List<FileAclVO> findFilesSharedWithUser(Long userId) {
        List<FileAcl> fileAclList = fileAclMapper.selectList(new LambdaQueryWrapper<FileAcl>()
                .eq(FileAcl::getUserId, userId)
                .gt(FileAcl::getExpireTime, LocalDateTime.now()));
        List<FileAclVO> fileAclVOList = fileAclList.stream().map(acl -> {
            FileAclVO fileAclVO = new FileAclVO();
            fileAclVO.setFileId(acl.getFileId());
            fileAclVO.setFileName(acl.getFileName());
            fileAclVO.setUserId(acl.getUserId());
            fileAclVO.setExpireTime(acl.getExpireTime());
            fileAclVO.setPermissionType(acl.getPermissionType());
            return fileAclVO;
        }).collect(Collectors.toList());
        return fileAclVOList;
    }

    @Override
    public void addPermission(FileAcl fileAcl) {
        fileAcl.setCreateTime(LocalDateTime.now());
        fileAclMapper.insert(fileAcl);
    }
}
