package com.quiz.exam.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ExamDetailDTO {
    private String id;
    private String name;
    private String courseId;
    private String courseName;
    private int totalScore;
    private int duration;
    private int questionCount;
    private String status;
    private String generationMode;
    private List<ExamSectionDTO> sections = new ArrayList<>();
    private List<ExamQuestionDetailDTO> questions = new ArrayList<>();
}
