package github.jiangyang1556.filesystemadapter.common.enums;

import lombok.AllArgsConstructor;

/**
 * @ClassName CallBackStatusEnum
 * @Description onlyOffice返回值状态码
 * @Author jiangyang1556
 * @Date 2025/10/24 10:37
 * @Version 1.0
 **/
@AllArgsConstructor
public enum CallBackStatus {
    NOT_FOUND(0, "文件尚未上传到 Document Server"),
    EDITING(1, "正在编辑中"),
    MUST_SAVE(2, "文档已被更改，需要保存"),
    CORRUPTED(3, "文档保存出错或损坏"),
    CLOSED(4, "编辑会话已经结束，文件已成功保存"),
    FORCE_SAVE(6, "需要强制保存"),
    CORRUPTED_FORCE_SAVE(7, "强制保存时出错");
    private Integer code;
    private String description;

    public Integer getCode() {
        return code;
    }
}
