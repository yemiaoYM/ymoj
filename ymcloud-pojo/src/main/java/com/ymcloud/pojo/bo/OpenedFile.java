package com.ymcloud.pojo.bo;

import com.ymcloud.pojo.entity.FileInfo;
import lombok.Getter;
import lombok.ToString;

import java.io.IOException;
import java.io.InputStream;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 文件服务打开后的纯业务流句柄，将 HTTP 响应组装留给控制器
 */
@Getter
@ToString(exclude = "stream")
public class OpenedFile implements AutoCloseable {

    /**
     * 已授权的逻辑文件元数据
     */
    private final FileInfo file;

    /**
     * 规范化后的媒体类型字符串
     */
    private final String contentType;

    /**
     * 由调用方负责关闭的对象输入流
     */
    private final InputStream stream;

    /**
     * 构造打开的文件句柄
     * @param file 逻辑文件元数据
     * @param contentType 合法媒体类型
     * @param stream 对象存储输入流
     */
    public OpenedFile(FileInfo file, String contentType, InputStream stream) {
        this.file = file;
        this.contentType = contentType;
        this.stream = stream;
    }

    /**
     * 关闭底层对象输入流
     * @throws IOException 关闭输入流失败
     */
    @Override
    public void close() throws IOException {
        if (stream != null) {
            stream.close();
        }
    }
}
