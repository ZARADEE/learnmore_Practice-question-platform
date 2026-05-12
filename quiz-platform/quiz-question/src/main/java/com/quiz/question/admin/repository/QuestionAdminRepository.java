package com.quiz.question.admin.repository;

import com.quiz.question.admin.entity.QuestionRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface QuestionAdminRepository extends MongoRepository<QuestionRecord, String> {
    List<QuestionRecord> findByCourseId(String courseId);

    List<QuestionRecord> findByCourseIdAndType(String courseId, String type);

    long countByCourseId(String courseId);

    long countByCourseIdAndType(String courseId, String type);
}
