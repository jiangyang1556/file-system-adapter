package github.jiangyang1556.filesystemadapter.common.exception;


import github.jiangyang1556.filesystemadapter.common.constant.CommonConstants;
import github.jiangyang1556.filesystemadapter.common.enums.ErrorCode;

/**
 * @ClassName BusinessException
 * @Description 业务异常
 * @Author jiangyang1556
 * @Date 2025/10/23 19:10
 * @Version 1.0
 **/
public class BusinessException extends RuntimeException{
    private Integer code;
    private String message;

    public BusinessException(String message) {
        super(message);
        this.code = CommonConstants.StatusCode.SERVER_ERROR;
        this.message = message;
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode(); // 使用枚举中的HttpStatus作为错误码
        this.message = errorCode.getMessage();
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    @Override
    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
