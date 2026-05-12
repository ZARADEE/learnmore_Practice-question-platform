package com.quiz.question.service;

import com.quiz.question.dto.CreateQuestionRequest;
import com.quiz.question.dto.ImportResult;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.util.List;

public interface QuestionImporter {

    ImportResult importFromExcel(MultipartFile file, String courseId);

    List<CreateQuestionRequest> parseExcel(InputStream inputStream) throws Exception;
}
