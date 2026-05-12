package com.quiz.question.service;

import com.quiz.question.dto.*;
import java.util.List;

public interface QuestionService {

    List<QuestionDTO> listQuestions(String courseId, Integer difficulty);

    QuestionDTO getQuestionById(String id);

    QuestionDTO createQuestion(CreateQuestionRequest request);

    QuestionDTO updateQuestion(String id, UpdateQuestionRequest request);

    void deleteQuestion(String id);

    List<QuestionDTO> importQuestions(List<CreateQuestionRequest> requests);

    long countByCourseId(String courseId);
}
