package com.quiz.question.dto;

import com.quiz.question.entity.QuestionType;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class QuestionDTO {
    private String id;
    private String courseId;
    private QuestionType type;
    private String content;
    private List<OptionDTO> options;
    private String answer;
    private Integer difficulty;
    private List<String> tags;
    private String analysis;
    private LocalDateTime createTime;
}
