package com.quiz.question.service.impl;

import com.quiz.common.exception.BusinessException;
import com.quiz.question.dto.*;
import com.quiz.question.entity.Question;
import com.quiz.question.repository.QuestionRepository;
import com.quiz.question.service.QuestionMapper;
import com.quiz.question.service.QuestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.mapstruct.factory.Mappers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final QuestionMapper questionMapper;

    @Override
    public List<QuestionDTO> listQuestions(String courseId, Integer difficulty) {
        List<Question> questions;

        if (courseId != null && difficulty != null) {
            questions = questionRepository.findByCourseIdAndDifficulty(courseId, difficulty);
        } else if (courseId != null) {
            questions = questionRepository.findByCourseId(courseId);
        } else {
            questions = questionRepository.findAll();
        }

        return questions.stream()
                .map(questionMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public QuestionDTO getQuestionById(String id) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new BusinessException("题目不存在"));
        return questionMapper.toDTO(question);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionDTO createQuestion(CreateQuestionRequest request) {
        Question question = questionMapper.toEntity(request);
        question.setCreateTime(LocalDateTime.now());
        question.setUpdateTime(LocalDateTime.now());
        question.setStatus(1);

        Question saved = questionRepository.save(question);
        log.info("创建题目成功，ID: {}", saved.getId());
        return questionMapper.toDTO(saved);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuestionDTO updateQuestion(String id, UpdateQuestionRequest request) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new BusinessException("题目不存在"));

        if (request.getContent() != null) {
            question.setContent(request.getContent());
        }
        if (request.getAnswer() != null) {
            question.setAnswer(request.getAnswer());
        }
        if (request.getDifficulty() != null) {
            question.setDifficulty(request.getDifficulty());
        }
        if (request.getTags() != null) {
            question.setTags(request.getTags());
        }
        if (request.getAnalysis() != null) {
            question.setAnalysis(request.getAnalysis());
        }
        if (request.getOptions() != null) {
            question.setOptions(questionMapper.toEntityOptions(request.getOptions()));
        }

        question.setUpdateTime(LocalDateTime.now());
        Question updated = questionRepository.save(question);
        log.info("更新题目成功，ID: {}", updated.getId());
        return questionMapper.toDTO(updated);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestion(String id) {
        if (!questionRepository.existsById(id)) {
            throw new BusinessException("题目不存在");
        }
        questionRepository.deleteById(id);
        log.info("删除题目成功，ID: {}", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<QuestionDTO> importQuestions(List<CreateQuestionRequest> requests) {
        return requests.stream()
                .map(this::createQuestion)
                .collect(Collectors.toList());
    }

    @Override
    public long countByCourseId(String courseId) {
        return questionRepository.countByCourseId(courseId);
    }
}
