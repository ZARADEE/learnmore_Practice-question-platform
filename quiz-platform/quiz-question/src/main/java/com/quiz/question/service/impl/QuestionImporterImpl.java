package com.quiz.question.service.impl;

import com.quiz.question.dto.CreateQuestionRequest;
import com.quiz.question.dto.ImportResult;
import com.quiz.question.dto.OptionRequest;
import com.quiz.question.entity.QuestionType;
import com.quiz.question.service.QuestionImporter;
import com.quiz.question.service.QuestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionImporterImpl implements QuestionImporter {

    private final QuestionService questionService;

    @Override
    public ImportResult importFromExcel(MultipartFile file, String courseId) {
        List<String> errors = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        try (InputStream inputStream = file.getInputStream()) {
            List<CreateQuestionRequest> requests = parseExcel(inputStream);

            for (int i = 0; i < requests.size(); i++) {
                try {
                    CreateQuestionRequest request = requests.get(i);
                    request.setCourseId(courseId);
                    questionService.createQuestion(request);
                    successCount++;
                } catch (Exception e) {
                    errors.add("第" + (i + 2) + "行：" + e.getMessage());
                    failCount++;
                    log.error("导入第{}行失败", i + 2, e);
                }
            }

            log.info("导入完成：成功{}, 失败{}", successCount, failCount);

        } catch (Exception e) {
            log.error("导入 Excel 失败", e);
            throw new RuntimeException("导入失败：" + e.getMessage(), e);
        }

        return ImportResult.builder()
                .total(successCount + failCount)
                .success(successCount)
                .failed(failCount)
                .errors(errors)
                .build();
    }

    @Override
    public List<CreateQuestionRequest> parseExcel(InputStream inputStream) throws Exception {
        List<CreateQuestionRequest> requests = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isRowEmpty(row)) continue;

                CreateQuestionRequest request = new CreateQuestionRequest();

                String typeStr = getCellValue(row.getCell(1));
                if (typeStr == null || typeStr.trim().isEmpty()) continue;
                request.setType(QuestionType.valueOf(typeStr.trim().toUpperCase()));

                request.setContent(getCellValue(row.getCell(2)));

                List<OptionRequest> options = parseOptions(row, request.getType());
                request.setOptions(options);

                String answer = getCellValue(row.getCell(getAnswerColumnIndex(request.getType())));
                request.setAnswer(parseAnswer(answer, request.getType()));

                String difficultyStr = getCellValue(row.getCell(7));
                if (difficultyStr != null && !difficultyStr.trim().isEmpty()) {
                    request.setDifficulty(Integer.parseInt(difficultyStr.trim()));
                }

                String tagsStr = getCellValue(row.getCell(8));
                if (tagsStr != null && !tagsStr.trim().isEmpty()) {
                    request.setTags(List.of(tagsStr.trim().split(",")));
                }

                request.setAnalysis(getCellValue(row.getCell(9)));

                requests.add(request);
            }
        }

        return requests;
    }

    private boolean isRowEmpty(Row row) {
        for (int i = 0; i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                String value = getCellValue(cell);
                if (value != null && !value.trim().isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    private List<OptionRequest> parseOptions(Row row, QuestionType type) {
        List<OptionRequest> options = new ArrayList<>();

        if (type == QuestionType.FILL_BLANK) {
            return options;
        }

        String optionA = getCellValue(row.getCell(3));
        String optionB = getCellValue(row.getCell(4));
        String optionC = getCellValue(row.getCell(5));
        String optionD = getCellValue(row.getCell(6));

        if (optionA != null) options.add(createOption("A", optionA));
        if (optionB != null) options.add(createOption("B", optionB));
        if (optionC != null) options.add(createOption("C", optionC));
        if (optionD != null) options.add(createOption("D", optionD));

        return options;
    }

    private OptionRequest createOption(String key, String content) {
        OptionRequest option = new OptionRequest();
        option.setKey(key);
        option.setContent(content);
        return option;
    }

    private int getAnswerColumnIndex(QuestionType type) {
        return switch (type) {
            case FILL_BLANK -> 3;
            default -> 7;
        };
    }

    private String parseAnswer(String answerStr, QuestionType type) {
        if (answerStr == null) return "";
        answerStr = answerStr.trim();

        return switch (type) {
            case JUDGMENT -> "正确".equals(answerStr) ? "正确" : "错误";
            case FILL_BLANK -> answerStr;
            default -> answerStr.toUpperCase();
        };
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return null;

        return switch (cell.getCellType()) {
            case STRING -> {
                String value = cell.getStringCellValue().trim();
                yield value.isEmpty() ? null : value;
            }
            case NUMERIC -> {
                double value = cell.getNumericCellValue();
                if (value == (int) value) {
                    yield String.valueOf((int) value);
                } else {
                    yield String.valueOf(value);
                }
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }
}
