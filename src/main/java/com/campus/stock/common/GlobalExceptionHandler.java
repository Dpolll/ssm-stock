package com.campus.stock.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

/** 全局异常 → 统一 JSON（答辩时不会看到 500 堆栈糊在页面上）。 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    @ResponseBody
    public Result<Void> handle(Exception e) {
        log.error("请求处理异常", e);
        return Result.fail(500, "服务异常：" + e.getMessage());
    }
}
