package com.quiz.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quiz.model.ImportMetadata;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class DataImportService implements ApplicationRunner {

    @Autowired
    private MongoTemplate mongoTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${quiz.data.path}")
    private String dataRootPathString;

    private Path dataRootPath;

    @PostConstruct
    public void init() {
        String normalizedPath = dataRootPathString == null ? "" : dataRootPathString.trim();
        if (normalizedPath.startsWith("\"") && normalizedPath.endsWith("\"") && normalizedPath.length() >= 2) {
            normalizedPath = normalizedPath.substring(1, normalizedPath.length() - 1).trim();
        }
        
        Path resolvedPath = Paths.get(normalizedPath);
        if (!resolvedPath.isAbsolute()) {
            try {
                Path userDir = Paths.get(System.getProperty("user.dir"));
                resolvedPath = userDir.resolve(normalizedPath).normalize();
                
                if (!Files.exists(resolvedPath)) {
                    Path projectRoot = userDir.getParent();
                    if (projectRoot != null) {
                        Path alternativePath = projectRoot.resolve(normalizedPath).normalize();
                        if (Files.exists(alternativePath)) {
                            resolvedPath = alternativePath;
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("解析数据目录路径时出错: " + e.getMessage());
            }
        }
        
        this.dataRootPath = resolvedPath;
    }

    private final Map<String, Long> collectionLastImportMap = new HashMap<>();

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("开始检查并导入初始数据...");
        try {
            if (!Files.exists(dataRootPath)) {
                System.err.println("数据目录不存在: " + dataRootPath);
                return;
            }

            loadLastImportTimestamps();
            Files.list(dataRootPath)
                    .filter(Files::isDirectory)
                    .forEach(this::processDataDirectory);

            normalizeImportedQuestions();
            synchronizeQuestionCourses();
            System.out.println("初始数据检查与导入完成。");
        } catch (IOException e) {
            System.err.println("处理数据目录时发生IO错误: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("数据导入过程中发生未知错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void processDataDirectory(Path dirPath) {
        String collectionName = dirPath.getFileName().toString();
        System.out.println("处理目录: " + dirPath + ", 对应集合: " + collectionName);

        try {
            List<Path> jsonFiles = Files.list(dirPath)
                    .filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .toList();

            if (jsonFiles.isEmpty()) {
                System.out.println("目录 " + dirPath + " 中没有JSON文件，跳过");
                return;
            }

            for (Path jsonFile : jsonFiles) {
                importJsonIfNewer(jsonFile, collectionName);
            }
        } catch (IOException e) {
            System.err.println("遍历目录 " + dirPath + " 失败: " + e.getMessage());
        }
    }

    private void importJsonIfNewer(Path jsonFilePath, String collectionName) {
        try {
            File jsonFile = jsonFilePath.toFile();
            if (!jsonFile.exists()) {
                System.err.println("文件不存在: " + jsonFilePath);
                return;
            }

            long fileLastModified = jsonFile.lastModified();
            System.out.println("检查文件: " + jsonFilePath + ", 最后修改时间: " + new Date(fileLastModified));

            Long lastImported = collectionLastImportMap.get(collectionName);
            if (lastImported != null && fileLastModified <= lastImported) {
                System.out.println("文件 " + jsonFilePath + " 未更新，跳过导入");
                return;
            }

            System.out.println("检测到更新文件: " + jsonFilePath + "，正在导入集合: " + collectionName);
            mongoTemplate.remove(new Query(), collectionName);
            System.out.println("已清空集合: " + collectionName);

            String jsonContent = Files.readString(jsonFilePath, StandardCharsets.UTF_8);
            if (jsonContent.startsWith("\uFEFF")) {
                jsonContent = jsonContent.substring(1);
            }
            JsonNode rootNode = objectMapper.readTree(jsonContent);
            List<Document> documents = new ArrayList<>();

            if (rootNode.isArray()) {
                for (JsonNode node : rootNode) {
                    documents.add(normalizeDocument(collectionName, convertJsonNodeToDocument(node)));
                }
            } else if (jsonContent.trim().startsWith("{")) {
                documents.add(normalizeDocument(collectionName, convertJsonNodeToDocument(rootNode)));
            } else {
                String[] lines = jsonContent.split("\\r?\\n");
                for (String line : lines) {
                    if (line.trim().isEmpty()) {
                        continue;
                    }
                    JsonNode lineNode = objectMapper.readTree(line);
                    documents.add(normalizeDocument(collectionName, convertJsonNodeToDocument(lineNode)));
                }
            }

            if (!documents.isEmpty()) {
                mongoTemplate.insert(documents, collectionName);
                System.out.println("成功导入 " + documents.size() + " 条数据到集合: " + collectionName);
            } else {
                System.out.println("没有可导入的数据");
            }

            saveLastImportTimestamp(collectionName, fileLastModified);
        } catch (IOException e) {
            System.err.println("导入文件 " + jsonFilePath + " 失败: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("处理文件 " + jsonFilePath + " 时发生错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Document convertJsonNodeToDocument(JsonNode node) {
        Document doc = new Document();
        Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            doc.put(field.getKey(), convertJsonNodeToJavaObject(field.getValue()));
        }
        return doc;
    }

    private Object convertJsonNodeToJavaObject(JsonNode node) {
        if (node.isObject()) {
            if (node.has("$oid")) {
                return new org.bson.types.ObjectId(node.get("$oid").asText());
            }
            if (node.has("$date")) {
                JsonNode dateNode = node.get("$date");
                if (dateNode.isNumber()) {
                    return new Date(dateNode.asLong());
                }
                if (dateNode.isTextual()) {
                    try {
                        return Date.from(Instant.parse(dateNode.asText()));
                    } catch (DateTimeParseException ignored) {
                        return dateNode.asText();
                    }
                }
                return null;
            }
            if (node.has("$numberLong")) {
                return node.get("$numberLong").asLong();
            }
            if (node.has("$numberDecimal")) {
                return node.get("$numberDecimal").asText();
            }
            if (node.has("$numberInt")) {
                return node.get("$numberInt").asInt();
            }

            Document doc = new Document();
            Iterator<Map.Entry<String, JsonNode>> fields = node.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                doc.put(field.getKey(), convertJsonNodeToJavaObject(field.getValue()));
            }
            return doc;
        }

        if (node.isArray()) {
            List<Object> list = new ArrayList<>();
            for (JsonNode element : node) {
                list.add(convertJsonNodeToJavaObject(element));
            }
            return list;
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isNumber()) {
            if (node.isLong()) {
                return node.asLong();
            }
            if (node.isInt()) {
                return node.asInt();
            }
            if (node.isDouble()) {
                return node.asDouble();
            }
        }
        if (node.isBoolean()) {
            return node.asBoolean();
        }
        if (node.isNull()) {
            return null;
        }
        return null;
    }

    private Document normalizeDocument(String collectionName, Document document) {
        if ("questions".equals(collectionName)) {
            return normalizeQuestionDocument(document);
        }
        if ("courses".equals(collectionName)) {
            return normalizeCourseDocument(document);
        }
        return document;
    }

    private Document normalizeQuestionDocument(Document document) {
        Object courseId = document.get("courseId");
        if (courseId != null) {
            document.put("courseId", String.valueOf(courseId).trim());
        }

        Object type = document.get("type");
        if (type != null) {
            document.put("type", String.valueOf(type).trim());
        }

        Object difficulty = document.get("difficulty");
        document.put("difficulty", difficulty == null ? "MEDIUM" : normalizeDifficulty(difficulty));

        if (!document.containsKey("answerAnalysis") && document.containsKey("analysis")) {
            document.put("answerAnalysis", document.get("analysis"));
        }
        if (document.get("answerAnalysis") == null) {
            document.put("answerAnalysis", "");
        }
        if (!(document.get("score") instanceof Number)) {
            document.put("score", defaultScoreByType(String.valueOf(document.getOrDefault("type", "SHORT_ANSWER"))));
        }
        if (!(document.get("options") instanceof List<?>)) {
            document.put("options", new ArrayList<>());
        }
        if (!(document.get("tags") instanceof List<?>)) {
            document.put("tags", new ArrayList<>());
        }

        normalizeDateField(document, "createTime");
        normalizeDateField(document, "updateTime");
        normalizeDateField(document, "createdAt");
        normalizeDateField(document, "updatedAt");
        return document;
    }

    private Document normalizeCourseDocument(Document document) {
        if (document.get("status") == null) {
            document.put("status", "ACTIVE");
        }
        if (!(document.get("tags") instanceof List<?>)) {
            document.put("tags", new ArrayList<>());
        }
        normalizeDateField(document, "createdAt");
        return document;
    }

    private void normalizeDateField(Document document, String fieldName) {
        Object rawValue = document.get(fieldName);
        if (!(rawValue instanceof String textValue)) {
            return;
        }

        try {
            document.put(fieldName, Date.from(Instant.parse(textValue)));
        } catch (DateTimeParseException ignored) {
            // Keep the original value.
        }
    }

    private String normalizeDifficulty(Object difficulty) {
        if (difficulty instanceof Number number) {
            return mapDifficulty(number.intValue());
        }

        String value = String.valueOf(difficulty).trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "1" -> "EASY";
            case "3" -> "HARD";
            case "EASY", "MEDIUM", "HARD" -> value;
            default -> "MEDIUM";
        };
    }

    private String mapDifficulty(int difficulty) {
        return switch (difficulty) {
            case 1 -> "EASY";
            case 3 -> "HARD";
            default -> "MEDIUM";
        };
    }

    private int defaultScoreByType(String type) {
        return switch (type) {
            case "MULTIPLE_CHOICE" -> 4;
            case "FILL_BLANK" -> 3;
            case "SHORT_ANSWER" -> 10;
            default -> 2;
        };
    }

    private void normalizeImportedQuestions() {
        try {
            List<Document> questions = mongoTemplate.findAll(Document.class, "questions");
            for (Document question : questions) {
                mongoTemplate.save(normalizeQuestionDocument(question), "questions");
            }
            if (!questions.isEmpty()) {
                System.out.println("已规范化 " + questions.size() + " 条题目数据");
            }
        } catch (Exception e) {
            System.err.println("规范化题目数据失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void synchronizeQuestionCourses() {
        try {
            List<String> questionCourseIds = mongoTemplate.findDistinct(new Query(), "courseId", "questions", String.class);
            if (questionCourseIds == null || questionCourseIds.isEmpty()) {
                return;
            }

            // 收集所有现有的课程名称和ID映射
            Set<String> usedNames = new HashSet<>();
            Set<String> existingIds = new HashSet<>();
            Map<String, String> nameToIdMap = new HashMap<>(); // 名称 -> 课程ID的映射
            
            for (Document course : mongoTemplate.findAll(Document.class, "courses")) {
                Object id = course.get("_id");
                Object name = course.get("name");
                if (id != null) {
                    existingIds.add(String.valueOf(id));
                }
                if (name != null && id != null) {
                    usedNames.add(String.valueOf(name));
                    nameToIdMap.put(String.valueOf(name), String.valueOf(id));
                }
            }

            // 更新已存在的自动生成课程名称
            int updatedCount = updateExistingAutoImportedCourses(existingIds, usedNames, nameToIdMap);

            // 按基础名称分组课程ID
            Map<String, List<String>> nameToCourseIdsMap = new LinkedHashMap<>();
            for (String courseId : questionCourseIds) {
                if (courseId == null || courseId.isBlank()) {
                    continue;
                }
                String baseName = buildCourseName(courseId);
                nameToCourseIdsMap.computeIfAbsent(baseName, k -> new ArrayList<>()).add(courseId);
            }

            List<Document> newCourses = new ArrayList<>();
            for (Map.Entry<String, List<String>> entry : nameToCourseIdsMap.entrySet()) {
                String baseName = entry.getKey();
                List<String> courseIds = entry.getValue();
                
                // 如果这个名称已经存在，跳过
                if (usedNames.contains(baseName)) {
                    // 将该名称下的所有题目courseId更新为已存在的课程ID
                    String existingCourseId = nameToIdMap.get(baseName);
                    if (existingCourseId != null) {
                        updateQuestionsCourseId(courseIds, existingCourseId);
                    }
                    continue;
                }

                // 选择第一个courseId作为主课程ID
                String primaryCourseId = courseIds.get(0);
                usedNames.add(baseName);
                nameToIdMap.put(baseName, primaryCourseId);

                Document course = new Document();
                course.put("_id", primaryCourseId);
                course.put("name", baseName);
                course.put("code", buildCourseCode(primaryCourseId));
                course.put("description", "从历史题库数据自动补齐的课程，用于保证题目与课程关联一致。");
                course.put("status", "ACTIVE");
                course.put("tags", List.of("auto-imported"));
                course.put("createdAt", new Date());
                course.put("_class", "com.quiz.course.entity.Course");
                newCourses.add(course);
                
                // 将其他courseId的题目更新为主课程ID
                if (courseIds.size() > 1) {
                    List<String> otherCourseIds = courseIds.subList(1, courseIds.size());
                    updateQuestionsCourseId(otherCourseIds, primaryCourseId);
                }
            }

            if (!newCourses.isEmpty()) {
                mongoTemplate.insert(newCourses, "courses");
                System.out.println("已自动补齐 " + newCourses.size() + " 个缺失课程");
            }
            
            if (updatedCount > 0) {
                System.out.println("已更新 " + updatedCount + " 个自动生成课程的名称");
            }
        } catch (Exception e) {
            System.err.println("同步题目所属课程失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void updateQuestionsCourseId(List<String> oldCourseIds, String newCourseId) {
        for (String oldCourseId : oldCourseIds) {
            Query query = new Query(Criteria.where("courseId").is(oldCourseId));
            Update update = Update.update("courseId", newCourseId);
            long updated = mongoTemplate.updateMulti(query, update, "questions").getModifiedCount();
            if (updated > 0) {
                System.out.println("已将 " + updated + " 道题目从课程 " + oldCourseId + " 迁移到 " + newCourseId);
            }
        }
    }

    private int updateExistingAutoImportedCourses(Set<String> existingIds, Set<String> usedNames, Map<String, String> nameToIdMap) {
        int updatedCount = 0;
        Query query = new Query(Criteria.where("tags").is("auto-imported"));
        List<Document> autoImportedCourses = mongoTemplate.find(query, Document.class, "courses");
        
        for (Document course : autoImportedCourses) {
            String courseId = String.valueOf(course.get("_id"));
            String currentName = String.valueOf(course.get("name"));
            String expectedName = buildCourseName(courseId);
            
            // 如果名称发生变化，则更新
            if (!currentName.equals(expectedName)) {
                Query updateQuery = new Query(Criteria.where("_id").is(courseId));
                Update update = Update.update("name", expectedName);
                mongoTemplate.updateFirst(updateQuery, update, "courses");
                updatedCount++;
                System.out.println("更新课程名称: " + currentName + " -> " + expectedName);
                
                // 更新映射
                nameToIdMap.remove(currentName);
                nameToIdMap.put(expectedName, courseId);
                usedNames.remove(currentName);
                usedNames.add(expectedName);
            }
        }
        return updatedCount;
    }

    private String buildCourseName(String courseId) {
        String normalized = courseId.trim().replace('-', ' ').replace('_', ' ');
        StringBuilder builder = new StringBuilder();
        for (String part : normalized.split("\\s+")) {
            if (part.isBlank()) {
                continue;
            }
            // 跳过纯数字部分（如 101, 001, 201 等）
            if (part.chars().allMatch(Character::isDigit)) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                builder.append(part.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return builder.isEmpty() ? courseId : builder.toString();
    }

    private String buildCourseCode(String courseId) {
        String normalized = courseId.trim().replaceAll("[^A-Za-z0-9]+", "_").toUpperCase(Locale.ROOT);
        return normalized.length() <= 32 ? normalized : normalized.substring(0, 32);
    }

    private void loadLastImportTimestamps() {
        try {
            collectionLastImportMap.clear();
            List<ImportMetadata> metadataList = mongoTemplate.findAll(ImportMetadata.class, "data_import_metadata");
            if (metadataList == null || metadataList.isEmpty()) {
                System.out.println("未找到历史导入记录，将从头开始导入");
                return;
            }

            for (ImportMetadata metadata : metadataList) {
                if (metadata.getCollectionName() != null && metadata.getLastImported() != null) {
                    collectionLastImportMap.put(metadata.getCollectionName(), metadata.getLastImported());
                }
            }
            System.out.println("已加载 " + metadataList.size() + " 个集合的导入时间戳记录");
        } catch (Exception e) {
            System.err.println("加载上次导入时间戳失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void saveLastImportTimestamp(String collectionName, long timestamp) {
        try {
            if (collectionName == null || collectionName.trim().isEmpty()) {
                System.err.println("集合名称为空，无法保存时间戳");
                return;
            }

            Query query = new Query(Criteria.where("collectionName").is(collectionName));
            ImportMetadata metadata = mongoTemplate.findOne(query, ImportMetadata.class, "data_import_metadata");
            if (metadata == null) {
                metadata = new ImportMetadata(collectionName, timestamp);
            }
            metadata.setLastImported(timestamp);
            metadata.setUpdatedAt(System.currentTimeMillis());

            mongoTemplate.save(metadata, "data_import_metadata");
            collectionLastImportMap.put(collectionName, timestamp);
        } catch (Exception e) {
            System.err.println("保存集合 '" + collectionName + "' 的导入时间戳失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
