package com.ymcloud.pojo.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * @Author: Yemiao
 * @CreateTime: 2027-01-01
 * @Description: 批量添加比赛参赛人员请求参数
 */
@Data
public class ContestUserBatchDTO {

    /**
     * 待添加的用户名列表，单次最多提交 200 个
     */
    @NotEmpty(message = "用户名列表不能为空")
    @Size(max = 200, message = "单次最多添加200名参赛人员")
    private List<@NotBlank(message = "用户名不能为空") String> usernames;

}
