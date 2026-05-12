package com.quiz.course.repository;

import com.quiz.course.entity.Course;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface CourseRepository extends MongoRepository<Course, String> {

    @Query("{ '$or': [ { 'deleted': false }, { 'deleted': { '$exists': false } } ] }")
    List<Course> findActiveCourses();

    @Query(value = "{ '$or': [ { 'deleted': false }, { 'deleted': { '$exists': false } } ] }", count = true)
    long countActiveCourses();
}
