package com.quiz.question.admin.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QuestionOptionPayload {
    @NotBlank(message = "选项标识不能为空")
    private String key;

    @NotBlank(message = "选项内容不能为空")
    private String content;
}
