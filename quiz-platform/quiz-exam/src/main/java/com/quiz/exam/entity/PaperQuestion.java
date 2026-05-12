package com.quiz.exam.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "paper_questions")
public class PaperQuestion {
    @Id
    private String id;
    private String paperId;      // 试卷 ID
    private String questionId;   // 题目 ID
    private int score;           // 该题分值
    private int sortOrder;       // 题目在试卷中的顺序
}
