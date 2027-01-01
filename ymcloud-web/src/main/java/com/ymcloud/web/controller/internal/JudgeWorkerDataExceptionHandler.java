package com.ymcloud.web.controller.internal;

import com.ymcloud.common.exception.problem.ProblemException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-12
 * @Description: Worker 内部数据接口异常处理，仅返回真实 HTTP 状态，不暴露业务详情或私有内容
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = JudgeWorkerDataController.class)
public class JudgeWorkerDataExceptionHandler {

    /**
     * 透传受控的 HTTP 状态异常，不附带响应体
     * @param exception 携带状态码的内部数据异常
     * @return 空正文状态响应
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Void> status(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).build();
    }

    /**
     * 将题目或测试版本不可用统一映射为 404
     * @param exception 题目领域异常
     * @return 404 空正文响应
     */
    @ExceptionHandler(ProblemException.class)
    public ResponseEntity<Void> unavailableVersion(ProblemException exception) {
        return ResponseEntity.notFound().build();
    }

    /**
     * 拦截其他未预期故障并返回 500，避免数据库、路径和存储细节泄露
     * @param exception 未预期的服务异常
     * @return 500 空正文响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Void> unavailableService(Exception exception) {
        return ResponseEntity.internalServerError().build();
    }
}
