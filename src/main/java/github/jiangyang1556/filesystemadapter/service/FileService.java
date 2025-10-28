package github.jiangyang1556.filesystemadapter.service;

import com.baomidou.mybatisplus.extension.service.IService;
import github.jiangyang1556.filesystemadapter.common.result.Result;
import github.jiangyang1556.filesystemadapter.model.entity.File;
import github.jiangyang1556.filesystemadapter.model.dto.FileUploadDTO;
import github.jiangyang1556.filesystemadapter.model.vo.UploadUrlVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;

import java.util.List;


public interface FileService extends IService<File> {

    Result<FileUploadDTO> checkFileByMD5(String md5);

    Result<UploadUrlVO> initMultipartUpload(FileUploadDTO fileUploadDTO);

    Result<String> mergeMultipartUpload(String md5);

    ResponseEntity<byte[]> downloadMultipartFile(Long id, HttpServletRequest request, HttpServletResponse response);

    Result<List<File>> getFileList(Long userId);

    void saveEditedFile(String downloadUrl, Long fileId);
}
