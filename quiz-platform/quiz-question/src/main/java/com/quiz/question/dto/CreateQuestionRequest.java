package com.quiz.question.dto;

import com.quiz.question.entity.QuestionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class CreateQuestionRequest {

    @NotBlank(message = "课程 ID 不能为空")
    private String courseId;

    @NotNull(message = "题目类型不能为空")
    private QuestionType type;

    @NotBlank(message = "题干不能为空")
    private String content;

    private List<OptionRequest> options;

    @NotBlank(message = "答案不能为空")
    private String answer;

    @NotNull(message = "难度不能为空")
    private Integer difficulty;

    private List<String> tags;
    private String analysis;
}
