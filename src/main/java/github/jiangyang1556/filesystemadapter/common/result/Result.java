package github.jiangyang1556.filesystemadapter.common.result;

import github.jiangyang1556.filesystemadapter.common.constant.CommonConstants;
import github.jiangyang1556.filesystemadapter.common.enums.ErrorCode;
import lombok.Data;

@Data
public class Result<T> {
    private Integer code;
    private String message;
    private T data;

    private Result(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> success() {
        return new Result<>(CommonConstants.StatusCode.SUCCESS, "success", null);
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(CommonConstants.StatusCode.SUCCESS, "success", data);
    }
    public static <T> Result<T> success(ErrorCode code, T data) {
        return new Result<>(code.getCode(), "success", data);
    }
    public static <T> Result<T> error(String message) {
        return new Result<>(CommonConstants.StatusCode.SERVER_ERROR, message, null);
    }

    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }
} 