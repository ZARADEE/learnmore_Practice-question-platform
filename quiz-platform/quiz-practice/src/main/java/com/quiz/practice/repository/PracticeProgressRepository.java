package com.quiz.practice.repository;

import com.quiz.practice.entity.PracticeProgressRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PracticeProgressRepository extends MongoRepository<PracticeProgressRecord, String> {
    Optional<PracticeProgressRecord> findByUserIdAndCourseId(String userId, String courseId);

    List<PracticeProgressRecord> findByUserId(String userId);
}
