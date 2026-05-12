package com.quiz.question.repository;

import com.quiz.question.entity.Question;
import com.quiz.question.entity.QuestionType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface QuestionRepository extends MongoRepository<Question, String> {

    List<Question> findByCourseId(String courseId);

    List<Question> findByCourseIdAndDifficulty(String courseId, Integer difficulty);

    List<Question> findByType(QuestionType type);

    List<Question> findByTagsContaining(String tag);

    List<Question> findByCourseIdAndStatus(String courseId, Integer status);

    long countByCourseId(String courseId);
}
