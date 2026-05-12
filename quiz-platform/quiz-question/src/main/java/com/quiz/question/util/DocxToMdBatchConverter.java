package com.quiz.question.util;

import lombok.extern.slf4j.Slf4j;
import org.docx4j.convert.out.common.AbstractExporter;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * DOCX 转 MD 批量转换工具
 * 用于将指定目录下的所有 .docx 文件转换为 .md 格式
 */
@Slf4j
public class DocxToMdBatchConverter {

    /**
     * 主方法 - 批量转换 gugugaga 目录下的文档
     */
    public static void main(String[] args) {
        // gugugaga 目录路径
        String sourceDir = "D:\\web\\my_pro\\learnmore\\quiz-frontend\\gugugaga";
        String targetDir = sourceDir; // 输出到同一目录
        
        System.out.println("========================================");
        System.out.println("DOCX 转 MD 批量转换工具");
        System.out.println("========================================");
        System.out.println("源目录：" + sourceDir);
        System.out.println("目标目录：" + targetDir);
        System.out.println();
        
        try {
            // 检查源目录是否存在
            Path sourcePath = Paths.get(sourceDir);
            if (!Files.exists(sourcePath)) {
                System.err.println("错误：源目录不存在！");
                return;
            }
            
            // 查找所有 .docx 文件
            List<Path> docxFiles;
            try (var stream = Files.list(sourcePath)) {
                docxFiles = stream
                    .filter(path -> path.toString().toLowerCase().endsWith(".docx"))
                    .toList();
            }
            
            if (docxFiles.isEmpty()) {
                System.out.println("未找到 .docx 文件");
                return;
            }
            
            System.out.println("找到 " + docxFiles.size() + " 个 DOCX 文件:");
            for (int i = 0; i < docxFiles.size(); i++) {
                System.out.println((i + 1) + ". " + docxFiles.get(i).getFileName());
            }
            System.out.println();
            
            // 创建转换器
            DocxToMdConverter converter = new DocxToMdConverter();
            int successCount = 0;
            
            // 逐个转换
            for (Path docxFile : docxFiles) {
                String fileName = docxFile.getFileName().toString();
                String mdFileName = fileName.substring(0, fileName.length() - 5) + ".md";
                Path mdFilePath = Paths.get(targetDir, mdFileName);
                
                System.out.println("正在转换：" + fileName + " -> " + mdFileName);
                
                if (converter.convert(docxFile.toString(), mdFilePath.toString())) {
                    successCount++;
                    System.out.println("  ✓ 转换成功");
                } else {
                    System.out.println("  ✗ 转换失败");
                }
            }
            
            System.out.println();
            System.out.println("========================================");
            System.out.println("转换完成!");
            System.out.println("总计：" + docxFiles.size() + " 个文件");
            System.out.println("成功：" + successCount + " 个文件");
            System.out.println("失败：" + (docxFiles.size() - successCount) + " 个文件");
            System.out.println("========================================");
            
        } catch (Exception e) {
            System.err.println("转换过程中发生错误:");
            e.printStackTrace();
        }
    }
}
