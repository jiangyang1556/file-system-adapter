package github.jiangyang1556.filesystemadapter.common.exception;

import github.jiangyang1556.filesystemadapter.common.enums.ErrorCode;
import github.jiangyang1556.filesystemadapter.common.result.Result;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @ClassName ExceptionHandler
 * @Description 全局异常处理
 * @Author jiangyang1556
 * @Date 2025/10/23 19:10
 * @Version 1.0
 **/
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    @ResponseBody
    @ExceptionHandler(value = Exception.class)
    public Result<?> commonExceptionHandler(HttpServletRequest request, Exception e) {
        String errorMsg = e.getMessage();
        log.error("[全局异常] 错误信息： {}; 请求地址：{} {}", errorMsg, request.getMethod(), request.getRequestURI());
        return Result.error(ErrorCode.FAIL.getCode(), errorMsg);
    }

    @ResponseBody
    @ExceptionHandler(value = BusinessException.class)
    public Result<?> MyExceptionHandler(HttpServletRequest request, BusinessException e) {
        String errorMsg = e.getMessage();
        int errorCode = e.getCode();
        log.error("[自定义异常] 错误信息： {};  请求地址：{} {}", errorMsg, request.getMethod(), request.getRequestURI());
        return Result.error(errorCode, errorMsg);
    }
}
