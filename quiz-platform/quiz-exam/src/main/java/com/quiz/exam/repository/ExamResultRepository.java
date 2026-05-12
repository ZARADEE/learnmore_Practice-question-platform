package com.quiz.exam.repository;

import com.quiz.exam.entity.ExamResult;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ExamResultRepository extends MongoRepository<ExamResult, String> {
    List<ExamResult> findByExamId(String examId);

    List<ExamResult> findByStudentId(String studentId);

    List<ExamResult> findByStudentIdOrderBySubmitTimeDesc(String studentId);

    Optional<ExamResult> findByIdAndStudentId(String id, String studentId);

    Optional<ExamResult> findByExamIdAndStudentId(String examId, String studentId);

    void deleteByExamId(String examId);
}
