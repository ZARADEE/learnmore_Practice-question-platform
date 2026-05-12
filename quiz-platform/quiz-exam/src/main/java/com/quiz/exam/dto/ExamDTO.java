package com.quiz.exam.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ExamDTO {
    private String id;
    private String name;
    private String courseId;
    private String courseName;
    private int totalScore;
    private int duration;
    private int questionCount;
    private String status;
    private List<ExamSectionDTO> sections = new ArrayList<>();
}
