package com.quiz.question.entity;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "question")
public class Question {

    @Id
    private String id;

    @Field("course_id")
    private String courseId;

    @Field("type")
    private QuestionType type;

    @Field("content")
    private String content;

    @Field("options")
    private List<QuestionOption> options;

    @Field("answer")
    private String answer;

    @Field("difficulty")
    private Integer difficulty;

    @Field("tags")
    private List<String> tags;

    @Field("analysis")
    private String analysis;

    @Field("create_time")
    private LocalDateTime createTime;

    @Field("update_time")
    private LocalDateTime updateTime;

    @Field("created_by")
    private String createdBy;

    @Field("status")
    private Integer status;
}
