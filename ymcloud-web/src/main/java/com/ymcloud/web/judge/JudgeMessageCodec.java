package com.ymcloud.web.judge;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ymcloud.pojo.bo.judge.JudgeResult;
import com.ymcloud.pojo.bo.judge.JudgeTask;
import com.ymcloud.pojo.bo.judge.SpjCompileRequest;
import com.ymcloud.pojo.bo.judge.SpjCompileResult;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * @Author: Yemiao
 * @CreateTime: 2026-10-12
 * @Description: 按固定判题契约严格解析消息，不使用 AMQP Java 类型头或任意类型反序列化
 */
@Component
public class JudgeMessageCodec {

    private static final int MAX_TASK_MESSAGE_BYTES = 3 * 1024 * 1024;
    private static final int MAX_RESULT_MESSAGE_BYTES = 16 * 1024 * 1024;
    private static final int MAX_SPJ_RESULT_MESSAGE_BYTES = 64 * 1024;
    private final ObjectMapper objectMapper;

    /**
     * 构造独立的严格消息映射器，不改变普通 HTTP 的 JSON 配置
     * @param objectMapper 项目 JSON 映射器，不修改其全局解析选项
     */
    public JudgeMessageCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper.copy();
        this.objectMapper.setConfig(this.objectMapper.getDeserializationConfig()
                .without(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .with(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES));
    }

    /**
     * 序列化任务、结果或 SPJ 编译请求，并按 UTF-8 字节数限制消息大小
     * @param message JudgeTask、JudgeResult 或 SpjCompileRequest，不允许 null
     * @return JSON 消息正文
     * @throws IllegalArgumentException 类型不支持、序列化失败或超过大小限制
     */
    public String write(Object message) {
        if (!(message instanceof JudgeTask) && !(message instanceof JudgeResult)
                && !(message instanceof SpjCompileRequest)) {
            throw new IllegalArgumentException("判题消息类型无效");
        }
        try {
            String payload = objectMapper.writeValueAsString(message);
            checkLength(payload, message instanceof JudgeResult ? MAX_RESULT_MESSAGE_BYTES : MAX_TASK_MESSAGE_BYTES);
            return payload;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("判题消息序列化失败", e);
        }
    }

    /**
     * 解析任务快照，身份和业务约束由调用入口继续校验
     * @param payload 单份任务 JSON
     * @return 非 null 的任务对象
     * @throws IllegalArgumentException 消息为空、超限或格式非法
     */
    public JudgeTask task(String payload) {
        checkLength(payload, MAX_TASK_MESSAGE_BYTES);
        return parse(payload, JudgeTask.class);
    }

    /**
     * 解析数据库持久结果快照，执行身份和状态转换由结果服务校验
     * @param payload 单份结果 JSON
     * @return 非 null 的结果对象
     * @throws IllegalArgumentException 消息为空、超限或格式非法
     */
    public JudgeResult result(String payload) {
        checkLength(payload, MAX_RESULT_MESSAGE_BYTES);
        return parse(payload, JudgeResult.class);
    }

    /**
     * 从原始 UTF-8 消息字节直接解析结果，避免重复编码检查字节长度
     * @param body 原始 AMQP 消息字节
     * @return 非 null 的结果对象
     * @throws IllegalArgumentException 消息超限、非合法 UTF-8 或格式非法
     */
    public JudgeResult result(byte[] body) {
        return readBytes(body, JudgeResult.class, MAX_RESULT_MESSAGE_BYTES);
    }

    /**
     * 严格解析 SPJ 或交互程序编译响应，不信任消息类型头
     * @param body 原始 AMQP 响应字节
     * @return 编译响应，身份由调用方核对
     * @throws IllegalArgumentException 消息超限、非合法 UTF-8 或格式非法
     */
    public SpjCompileResult spjResult(byte[] body) {
        return readBytes(body, SpjCompileResult.class, MAX_SPJ_RESULT_MESSAGE_BYTES);
    }

    /**
     * 按字节上限校验并严格解码 UTF-8，再解析固定契约对象
     * @param body 原始消息字节
     * @param type 目标契约类型
     * @param maxBytes 允许的最大字节数
     * @param <T> 契约类型
     * @return 非 null 的消息对象
     * @throws IllegalArgumentException 字节超限、编码非法或 JSON 无效
     */
    private <T> T readBytes(byte[] body, Class<T> type, int maxBytes) {
        if (body == null || body.length == 0 || body.length > maxBytes) {
            throw new IllegalArgumentException("判题消息为空或超出大小限制");
        }
        String payload;
        try {
            payload = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body))
                    .toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("判题消息不是合法的 UTF-8 编码", e);
        }
        if (payload.isBlank()) {
            throw new IllegalArgumentException("判题消息为空或超出大小限制");
        }
        return parse(payload, type);
    }

    /**
     * 按固定契约解析，拒绝重复字段和尾随 JSON
     * @param payload 已完成容量校验的 JSON 正文
     * @param type 调用方指定的契约类型
     * @param <T> 消息契约类型
     * @return 非 null 的消息对象
     * @throws IllegalArgumentException 格式非法或解析结果为 null
     */
    private <T> T parse(String payload, Class<T> type) {
        try {
            T message = objectMapper.readerFor(type)
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .with(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                    .readValue(payload);
            if (message == null) {
                throw new IllegalArgumentException("判题消息不得为 null");
            }
            return message;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("判题消息格式无效", e);
        }
    }

    /**
     * 校验字符串形式的 UTF-8 字节上限，短于三分之一上限时跳过整串重编码
     * @param payload 序列化后的 JSON，不允许空白
     * @param maxBytes 当前消息类型允许的最大字节数
     * @throws IllegalArgumentException 消息为空或超过限制
     */
    private void checkLength(String payload, int maxBytes) {
        if (payload == null || payload.isBlank() || payload.length() > maxBytes) {
            throw new IllegalArgumentException("判题消息为空或超出大小限制");
        }
        if (payload.length() > maxBytes / 3
                && payload.getBytes(StandardCharsets.UTF_8).length > maxBytes) {
            throw new IllegalArgumentException("判题消息为空或超出大小限制");
        }
    }
}
