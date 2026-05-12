package com.quiz.analytics.repository;

import com.quiz.analytics.entity.ScoreRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ScoreRecordRepository extends MongoRepository<ScoreRecord, String> {
    List<ScoreRecord> findByUserIdOrderBySubmittedAtDesc(String userId);

    Optional<ScoreRecord> findByIdAndUserId(String id, String userId);
}
