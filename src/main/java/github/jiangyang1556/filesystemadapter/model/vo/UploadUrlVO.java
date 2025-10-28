package github.jiangyang1556.filesystemadapter.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * @ClassName UploadUrlVO
 * @Description 返回给前端的上传URL集合和上传任务Id
 * @Author jiangyang1556
 * @Date 2025/10/24 15:57
 * @Version 1.0
 **/
@Data
@AllArgsConstructor
public class UploadUrlVO {
    private String uploadId;
    private List<String> urls;
}
