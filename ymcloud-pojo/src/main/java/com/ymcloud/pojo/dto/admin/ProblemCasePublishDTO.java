package com.ymcloud.pojo.dto.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 按已上传测试文件主键批量发布测试点清单请求
 */
@Data
public class ProblemCasePublishDTO {

    /**
     * 客户端编辑基线版本，首次发布时为空
     */
    private Long version;

    /**
     * 本次新增或覆盖的成对测试点列表
     */
    @NotEmpty(message = "测试点列表不能为空")
    @Size(max = 500, message = "单次最多发布500组测试点")
    @Valid
    private List<CaseItem> cases;

    /**
     * @Author: Yemiao
     * @CreateTime: 2027-01-01
     * @Description: 单组测试点的输入与输出文件引用
     */
    @Data
    public static class CaseItem {

        /**
         * 测试点名称，不含扩展名
         */
        @NotBlank(message = "测试点名称不能为空")
        @Size(max = 196, message = "测试点名称长度超出限制")
        private String name;

        /**
         * 已上传的输入文件主键
         */
        @NotNull(message = "输入文件不能为空")
        private Long inputFileId;

        /**
         * 已上传的输出文件主键
         */
        @NotNull(message = "输出文件不能为空")
        private Long outputFileId;
    }
}
