#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
DOCX 转 MD 批量转换工具
用于将 gugugaga 目录下的所有 .docx 文件转换为 .md 格式
"""

import os
import re
from pathlib import Path
from docx import Document


def extract_text_from_docx(docx_path):
    """从 DOCX 文件中提取文本并转换为 Markdown 格式"""
    try:
        doc = Document(docx_path)
        markdown_lines = []
        
        # 遍历文档中的所有段落
        for para in doc.paragraphs:
            text = para.text.strip()
            if text:
                # 根据样式判断是否为标题
                if para.style.name.startswith('Heading'):
                    level = min(int(para.style.name[-1]) if para.style.name[-1].isdigit() else 1, 6)
                    markdown_lines.append('#' * level + ' ' + text)
                else:
                    markdown_lines.append(text)
        
        # 处理表格
        for table in doc.tables:
            markdown_lines.append('')  # 空行分隔
            if table.rows:
                # 添加表头
                header_cells = [cell.text.strip() for cell in table.rows[0].cells]
                markdown_lines.append('| ' + ' | '.join(header_cells) + ' |')
                markdown_lines.append('| ' + ' | '.join(['---'] * len(header_cells)) + ' |')
                
                # 添加数据行
                for row in table.rows[1:]:
                    row_cells = [cell.text.strip() for cell in row.cells]
                    markdown_lines.append('| ' + ' | '.join(row_cells) + ' |')
            
            markdown_lines.append('')  # 空行分隔
        
        return '\n'.join(markdown_lines)
    
    except Exception as e:
        print(f"  ✗ 读取文件失败：{e}")
        return None


def convert_docx_to_md(docx_path, md_path=None):
    """
    转换单个 DOCX 文件为 MD 格式
    
    Args:
        docx_path: DOCX 文件路径
        md_path: MD 输出路径（如果为 None，则使用相同文件名）
    
    Returns:
        bool: 是否转换成功
    """
    if md_path is None:
        md_path = str(Path(docx_path).with_suffix('.md'))
    
    print(f"正在转换：{Path(docx_path).name} -> {Path(md_path).name}")
    
    try:
        # 提取文本
        markdown_content = extract_text_from_docx(docx_path)
        
        if markdown_content is None:
            return False
        
        # 写入 MD 文件
        with open(md_path, 'w', encoding='utf-8') as f:
            f.write(markdown_content)
        
        print(f"  ✓ 转换成功")
        return True
    
    except Exception as e:
        print(f"  ✗ 转换失败：{e}")
        return False


def batch_convert(source_dir, target_dir=None):
    """
    批量转换目录下的所有 DOCX 文件
    
    Args:
        source_dir: 源目录
        target_dir: 目标目录（如果为 None，则使用源目录）
    
    Returns:
        tuple: (总文件数，成功数，失败数)
    """
    if target_dir is None:
        target_dir = source_dir
    
    # 确保目标目录存在
    Path(target_dir).mkdir(parents=True, exist_ok=True)
    
    # 查找所有 .docx 文件
    docx_files = list(Path(source_dir).glob('*.docx'))
    
    if not docx_files:
        print("未找到 .docx 文件")
        return (0, 0, 0)
    
    print("=" * 50)
    print(f"找到 {len(docx_files)} 个 DOCX 文件:")
    for i, f in enumerate(docx_files, 1):
        print(f"{i}. {f.name}")
    print()
    
    success_count = 0
    fail_count = 0
    
    # 逐个转换
    for docx_file in docx_files:
        md_file = Path(target_dir) / (docx_file.stem + '.md')
        if convert_docx_to_md(str(docx_file), str(md_file)):
            success_count += 1
        else:
            fail_count += 1
    
    return (len(docx_files), success_count, fail_count)


def main():
    """主函数 - 转换 gugugaga 目录下的文档"""
    # gugugaga 目录路径
    source_dir = r"D:\web\my_pro\learnmore\quiz-frontend\gugugaga"
    target_dir = source_dir  # 输出到同一目录
    
    print("=" * 50)
    print("DOCX 转 MD 批量转换工具")
    print("=" * 50)
    print(f"源目录：{source_dir}")
    print(f"目标目录：{target_dir}")
    print()
    
    # 检查源目录是否存在
    if not Path(source_dir).exists():
        print("错误：源目录不存在！")
        return
    
    # 批量转换
    total, success, fail = batch_convert(source_dir, target_dir)
    
    print()
    print("=" * 50)
    print("转换完成!")
    print(f"总计：{total} 个文件")
    print(f"成功：{success} 个文件")
    print(f"失败：{fail} 个文件")
    print("=" * 50)


if __name__ == '__main__':
    main()
