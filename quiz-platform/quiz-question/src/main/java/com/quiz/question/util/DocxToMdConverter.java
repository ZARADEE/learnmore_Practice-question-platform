package com.quiz.question.util;

import lombok.extern.slf4j.Slf4j;
import org.docx4j.Docx4J;
import org.docx4j.convert.out.common.AbstractExporter;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;

/**
 * DOCX 转 Markdown 转换器
 * 支持将 .docx 文件转换为 .md 格式
 */
@Slf4j
@Component
public class DocxToMdConverter {

    /**
     * 将单个 DOCX 文件转换为 MD 文件
     *
     * @param inputPath  输入的 docx 文件路径
     * @param outputPath 输出的 md 文件路径
     * @return 是否转换成功
     */
    public boolean convert(String inputPath, String outputPath) {
        try {
            log.info("开始转换文件：{} -> {}", inputPath, outputPath);
            
            // 加载 DOCX 文件
            WordprocessingMLPackage wordPackage = WordprocessingMLPackage.load(new File(inputPath));
            
            // 提取文档内容并转换为 Markdown
            StringBuilder markdown = new StringBuilder();
            
            // 使用 docx4j 的 JAXB 上下文来获取文档主体
            var document = wordPackage.getMainDocumentPart().getJaxbElement();
            var content = document.getBody();
            
            // 遍历文档元素
            for (var element : content.getContent()) {
                String text = extractText(element);
                if (text != null && !text.trim().isEmpty()) {
                    markdown.append(text).append("\n\n");
                }
            }
            
            // 写入 MD 文件
            Files.writeString(Paths.get(outputPath), markdown.toString());
            
            log.info("文件转换成功：{}", outputPath);
            return true;
            
        } catch (Exception e) {
            log.error("转换文件失败：{}", inputPath, e);
            return false;
        }
    }

    /**
     * 批量转换目录下的所有 DOCX 文件
     *
     * @param sourceDir 源目录
     * @param targetDir 目标目录
     * @return 转换成功的文件数量
     */
    public int batchConvert(String sourceDir, String targetDir) {
        int successCount = 0;
        
        try {
            Path sourcePath = Paths.get(sourceDir);
            Path targetPath = Paths.get(targetDir);
            
            // 确保目标目录存在
            if (!Files.exists(targetPath)) {
                Files.createDirectories(targetPath);
            }
            
            // 查找所有 .docx 文件
            try (var stream = Files.list(sourcePath)) {
                var docxFiles = stream
                    .filter(path -> path.toString().toLowerCase().endsWith(".docx"))
                    .toList();
                
                log.info("找到 {} 个 DOCX 文件", docxFiles.size());
                
                for (Path docxFile : docxFiles) {
                    String fileName = docxFile.getFileName().toString();
                    String mdFileName = fileName.substring(0, fileName.length() - 5) + ".md";
                    Path mdFilePath = targetPath.resolve(mdFileName);
                    
                    if (convert(docxFile.toString(), mdFilePath.toString())) {
                        successCount++;
                    }
                }
            }
            
        } catch (IOException e) {
            log.error("批量转换失败", e);
        }
        
        log.info("批量转换完成，成功 {} 个文件", successCount);
        return successCount;
    }

    /**
     * 从 JAXB 元素中提取文本
     */
    private String extractText(Object element) {
        if (element instanceof org.docx4j.wml.P) {
            // 段落
            return extractParagraphText((org.docx4j.wml.P) element);
        } else if (element instanceof org.docx4j.wml.Tbl) {
            // 表格
            return extractTableText((org.docx4j.wml.Tbl) element);
        }
        return null;
    }

    /**
     * 提取段落文本
     */
    private String extractParagraphText(org.docx4j.wml.P paragraph) {
        StringBuilder text = new StringBuilder();
        
        for (var run : paragraph.getContent()) {
            if (run instanceof org.docx4j.wml.R) {
                var r = (org.docx4j.wml.R) run;
                for (var rContent : r.getContent()) {
                    if (rContent instanceof org.docx4j.wml.Text) {
                        text.append(((org.docx4j.wml.Text) rContent).getValue());
                    }
                }
            }
        }
        
        return text.toString().trim();
    }

    /**
     * 提取表格文本（简化版本）
     */
    private String extractTableText(org.docx4j.wml.Tbl table) {
        StringBuilder text = new StringBuilder();
        text.append("| 表格内容 |\n");
        text.append("|----------|\n");
        
        for (var row : table.getContent()) {
            if (row instanceof org.docx4j.wml.Tr) {
                text.append("| ");
                for (var cell : ((org.docx4j.wml.Tr) row).getContent()) {
                    if (cell instanceof org.docx4j.wml.Tc) {
                        var tc = (org.docx4j.wml.Tc) cell;
                        for (var tcContent : tc.getContent()) {
                            if (tcContent instanceof org.docx4j.wml.P) {
                                text.append(extractParagraphText((org.docx4j.wml.P) tcContent));
                                text.append(" | ");
                            }
                        }
                    }
                }
                text.append("\n");
            }
        }
        
        return text.toString();
    }

    /**
     * 简单的 HTML 转 Markdown 方法
     * 注意：这是一个简化版本，复杂的 HTML 可能需要更完善的转换逻辑
     */
    private String htmlToMarkdown(String html) {
        String markdown = html;
        
        // 移除 HTML 头部和尾部
        markdown = markdown.replaceAll("(?s)<head>.*?</head>", "");
        markdown = markdown.replaceAll("(?s)<body>", "");
        markdown = markdown.replaceAll("</body>", "");
        
        // 处理标题
        markdown = markdown.replaceAll("<h1[^>]*>(.*?)</h1>", "# $1\n");
        markdown = markdown.replaceAll("<h2[^>]*>(.*?)</h2>", "## $1\n");
        markdown = markdown.replaceAll("<h3[^>]*>(.*?)</h3>", "### $1\n");
        markdown = markdown.replaceAll("<h4[^>]*>(.*?)</h4>", "#### $1\n");
        markdown = markdown.replaceAll("<h5[^>]*>(.*?)</h5>", "##### $1\n");
        markdown = markdown.replaceAll("<h6[^>]*>(.*?)</h6>", "###### $1\n");
        
        // 处理段落
        markdown = markdown.replaceAll("<p[^>]*>(.*?)</p>", "$1\n\n");
        
        // 处理换行
        markdown = markdown.replaceAll("<br\\s*/?>", "\n");
        
        // 处理粗体
        markdown = markdown.replaceAll("<strong[^>]*>(.*?)</strong>", "**$1**");
        markdown = markdown.replaceAll("<b[^>]*>(.*?)</b>", "**$1**");
        
        // 处理斜体
        markdown = markdown.replaceAll("<em[^>]*>(.*?)</em>", "*$1*");
        markdown = markdown.replaceAll("<i[^>]*>(.*?)</i>", "*$1*");
        
        // 处理列表
        markdown = markdown.replaceAll("<ul[^>]*>", "");
        markdown = markdown.replaceAll("</ul>", "");
        markdown = markdown.replaceAll("<li[^>]*>(.*?)</li>", "- $1\n");
        
        markdown = markdown.replaceAll("<ol[^>]*>", "");
        markdown = markdown.replaceAll("</ol>", "");
        markdown = markdown.replaceAll("<li[^>]*>(.*?)</li>", "1. $1\n");
        
        // 处理表格
        markdown = markdown.replaceAll("<table[^>]*>", "");
        markdown = markdown.replaceAll("</table>", "\n");
        markdown = markdown.replaceAll("<tr[^>]*>", "| ");
        markdown = markdown.replaceAll("</tr>", "|\n");
        markdown = markdown.replaceAll("<td[^>]*>(.*?)</td>", " $1 |");
        markdown = markdown.replaceAll("<th[^>]*>(.*?)</th>", " **$1** |");
        
        // 移除剩余的 HTML 标签
        markdown = markdown.replaceAll("<[^>]+>", "");
        
        // 解码 HTML 实体
        markdown = decodeHtmlEntities(markdown);
        
        // 清理多余的空行
        markdown = markdown.replaceAll("\n{3,}", "\n\n");
        
        return markdown.trim();
    }

    /**
     * 解码常见的 HTML 实体
     */
    private String decodeHtmlEntities(String text) {
        return text
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&copy;", "©")
            .replace("&reg;", "®")
            .replace("&trade;", "™")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
            .replace("&lsquo;", "'")
            .replace("&rsquo;", "'")
            .replace("&ldquo;", "\"")
            .replace("&rdquo;", "\"");
    }

    /**
     * 从 HTML 中提取纯文本内容（备用方法）
     */
    public static String extractTextFromHtml(String html) {
        return html.replaceAll("<[^>]+>", "").trim();
    }
}
