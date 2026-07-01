package com.demo.comicdrama.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProjectCreateRequest {
    @NotBlank(message = "标题不能为空")
    private String title;
    private String description;
    /** 风格: japanese/american/realistic/ink */
    private String style;
    /** 故事大纲, 用于AI生成剧本 */
    private String outline;
}
