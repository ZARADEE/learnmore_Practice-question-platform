package com.quiz.question.entity;

public enum QuestionType {
    SINGLE_CHOICE("单选题"),
    MULTIPLE_CHOICE("多选题"),
    JUDGMENT("判断题"),
    FILL_BLANK("填空题");

    private final String description;

    QuestionType(String description) {
        this.description = description;
    }
}
