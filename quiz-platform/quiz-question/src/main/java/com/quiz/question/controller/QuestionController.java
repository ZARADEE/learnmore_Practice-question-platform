package com.quiz.question.controller;

import com.quiz.common.response.R;
import com.quiz.question.dto.CreateQuestionRequest;
import com.quiz.question.dto.ImportResult;
import com.quiz.question.dto.QuestionDTO;
import com.quiz.question.dto.UpdateQuestionRequest;
import com.quiz.question.service.QuestionImporter;
import com.quiz.question.service.QuestionService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionService questionService;
    private final QuestionImporter questionImporter;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public R<List<QuestionDTO>> listQuestions(
            @RequestParam(required = false) String courseId,
            @RequestParam(required = false) Integer difficulty) {
        return R.ok(questionService.listQuestions(courseId, difficulty));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<QuestionDTO> getQuestion(@PathVariable String id) {
        return R.ok(questionService.getQuestionById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public R<QuestionDTO> createQuestion(@RequestBody @Validated CreateQuestionRequest request) {
        return R.ok(questionService.createQuestion(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<QuestionDTO> updateQuestion(
            @PathVariable String id,
            @RequestBody UpdateQuestionRequest request) {
        return R.ok(questionService.updateQuestion(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public R<Void> deleteQuestion(@PathVariable String id) {
        questionService.deleteQuestion(id);
        return R.ok();
    }

    @PostMapping("/import/excel")
    @PreAuthorize("hasRole('ADMIN')")
    public R<ImportResult> importFromExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam("courseId") String courseId) {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.endsWith(".xlsx")) {
            throw new IllegalArgumentException("仅支持 Excel (.xlsx) 格式文件");
        }

        ImportResult result = questionImporter.importFromExcel(file, courseId);
        return R.ok(result);
    }

    @GetMapping("/template")
    @PreAuthorize("hasRole('ADMIN')")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=\"题目导入模板.xlsx\"");

        try (Workbook workbook = new XSSFWorkbook()) {
            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("模板");

            Row header = sheet.createRow(0);
            String[] headers = {"序号", "题型", "题干", "选项 A", "选项 B", "选项 C", "选项 D", "答案", "难度", "标签", "解析"};

            for (int i = 0; i < headers.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(headers[i]);
            }

            Row example = sheet.createRow(1);
            example.createCell(0).setCellValue(1);
            example.createCell(1).setCellValue("SINGLE_CHOICE");
            example.createCell(2).setCellValue("Java 中以下哪个是基本数据类型？");
            example.createCell(3).setCellValue("String");
            example.createCell(4).setCellValue("Integer");
            example.createCell(5).setCellValue("int");
            example.createCell(6).setCellValue("Object");
            example.createCell(7).setCellValue("C");
            example.createCell(8).setCellValue(2);
            example.createCell(9).setCellValue("Java 基础，数据类型");
            example.createCell(10).setCellValue("int 是 8 种基本数据类型之一");

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(response.getOutputStream());
        }
    }
}
