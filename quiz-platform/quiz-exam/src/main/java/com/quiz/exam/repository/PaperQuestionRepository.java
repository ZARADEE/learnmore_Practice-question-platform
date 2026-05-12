package com.quiz.exam.repository;

import com.quiz.exam.entity.PaperQuestion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface PaperQuestionRepository extends MongoRepository<PaperQuestion, String> {
    List<PaperQuestion> findByPaperId(String paperId);

    boolean existsByPaperId(String paperId);

    void deleteByPaperId(String paperId);
}
