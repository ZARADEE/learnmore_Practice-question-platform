package com.quiz.course.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateCourseRequest {
    @NotBlank(message = "Category name is required")
    private String name;

    private String code;

    @NotBlank(message = "Category description is required")
    private String description;

    private String status;
}