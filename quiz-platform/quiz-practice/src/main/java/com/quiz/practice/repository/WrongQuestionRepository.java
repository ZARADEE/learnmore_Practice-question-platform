package com.quiz.practice.repository;

import com.quiz.practice.entity.WrongQuestionRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface WrongQuestionRepository extends MongoRepository<WrongQuestionRecord, String> {
    List<WrongQuestionRecord> findByUserIdOrderByLastWrongAtDesc(String userId);

    List<WrongQuestionRecord> findByUserIdAndCourseIdOrderByLastWrongAtDesc(String userId, String courseId);

    Optional<WrongQuestionRecord> findByUserIdAndCourseIdAndQuestionId(String userId, String courseId, String questionId);
}
