package github.jiangyang1556.filesystemadapter.common.enums;

import lombok.Getter;

/**
 * @ClassName ErrorCode
 * @Description 错误状态码
 * @Author jiangyang1556
 * @Date 2025/10/23 19:11
 * @Version 1.0
 **/

/**
 * 错误码枚举类
 */
@Getter
public enum ErrorCode {

    // 认证相关错误
    INVALID_TOKEN(401, "无效的访问令牌"),
    INVALID_PASSWORD(401, "密码错误"),
    USER_NOT_LOGGED_IN(401, "用户未登录"),
    MISSING_PASSWORD(401, "请提供访问密码"),
    // 文件存储错误
    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),
    UPLOAD_SUCCESS(2001, "上传成功"),
    UPLOADING(2002, "上传中"),
    NOT_UPLOADED(2003, "未上传"),
    UPLOAD_FILE_FAILED(5001, "文件上传失败"),

    // 系统错误 (500)
    SYSTEM_ERROR(500, "系统错误");



    private final Integer code; // HTTP状态码作为错误码
    private final String message;    // 错误消息

    ErrorCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    /**
     * 根据错误消息查找对应的枚举
     */
    public static ErrorCode getByMessage(String message) {
        for (ErrorCode errorCode : ErrorCode.values()) {
            if (errorCode.getMessage().equals(message)) {
                return errorCode;
            }
        }
        // 默认返回系统错误
        return SYSTEM_ERROR;
    }
}
