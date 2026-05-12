from pathlib import Path

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt


ROOT = Path(__file__).resolve().parent
REPORT_DIR = ROOT / "结课报告"
PIC_DIR = REPORT_DIR / "picture"
OUT_PATH = REPORT_DIR / "张皓哲_软件项目管理实践报告.docx"


def set_font(run, name="宋体", size=10.5, bold=False):
    run.font.name = name
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    run.font.size = Pt(size)
    run.bold = bold


def style_document(doc: Document):
    for style_name in [
        "Normal",
        "Title",
        "Heading 1",
        "Heading 2",
        "Heading 3",
        "List Bullet",
        "List Number",
    ]:
        style = doc.styles[style_name]
        style.font.name = "宋体"
        style._element.rPr.rFonts.set(qn("w:eastAsia"), "宋体")

    doc.styles["Normal"].font.size = Pt(10.5)
    doc.styles["Title"].font.size = Pt(22)
    doc.styles["Heading 1"].font.size = Pt(16)
    doc.styles["Heading 2"].font.size = Pt(14)
    doc.styles["Heading 3"].font.size = Pt(12)

    section = doc.sections[0]
    section.top_margin = Cm(2.4)
    section.bottom_margin = Cm(2.2)
    section.left_margin = Cm(2.7)
    section.right_margin = Cm(2.3)


def add_page_number(paragraph):
    fld_begin = OxmlElement("w:fldChar")
    fld_begin.set(qn("w:fldCharType"), "begin")

    instr = OxmlElement("w:instrText")
    instr.set(qn("xml:space"), "preserve")
    instr.text = " PAGE "

    fld_end = OxmlElement("w:fldChar")
    fld_end.set(qn("w:fldCharType"), "end")

    run = paragraph.add_run()
    run._r.append(fld_begin)
    run._r.append(instr)
    run._r.append(fld_end)
    set_font(run, size=10)


def add_footer_page_number(doc: Document):
    for section in doc.sections:
        footer = section.footer
        paragraph = footer.paragraphs[0]
        paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
        add_page_number(paragraph)


def heading(doc: Document, text: str, level=1):
    paragraph = doc.add_paragraph()
    paragraph.style = f"Heading {level}"
    run = paragraph.add_run(text)
    set_font(run, bold=True, size={1: 16, 2: 14, 3: 12}.get(level, 10.5))
    return paragraph


def paragraph(doc: Document, text: str, indent=True, center=False):
    p = doc.add_paragraph()
    p.paragraph_format.space_after = Pt(6)
    if indent:
        p.paragraph_format.first_line_indent = Cm(0.74)
    if center:
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = p.add_run(text)
    set_font(run)
    return p


def bullet(doc: Document, text: str):
    p = doc.add_paragraph(style="List Bullet")
    run = p.add_run(text)
    set_font(run)
    return p


def number(doc: Document, text: str):
    p = doc.add_paragraph(style="List Number")
    run = p.add_run(text)
    set_font(run)
    return p


def mono_block(doc: Document, lines):
    for line in lines:
        p = doc.add_paragraph()
        p.paragraph_format.left_indent = Cm(0.74)
        p.paragraph_format.space_after = Pt(0)
        run = p.add_run(line)
        set_font(run, name="Consolas", size=9.5)


def table(doc: Document, headers, rows):
    tbl = doc.add_table(rows=1, cols=len(headers))
    tbl.style = "Table Grid"
    for index, header_text in enumerate(headers):
        cell = tbl.rows[0].cells[index]
        cell.text = str(header_text)

    for row in rows:
        cells = tbl.add_row().cells
        for index, value in enumerate(row):
            cells[index].text = str(value)

    for row_index, row in enumerate(tbl.rows):
        for cell in row.cells:
            for p in cell.paragraphs:
                if row_index == 0:
                    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                for run in p.runs:
                    set_font(run, size=9.5, bold=row_index == 0)
    return tbl


def figure(doc: Document, filename: str, caption: str, width_cm=15.5):
    path = PIC_DIR / filename
    if path.exists():
        doc.add_picture(str(path), width=Cm(width_cm))
        doc.paragraphs[-1].alignment = WD_ALIGN_PARAGRAPH.CENTER
    else:
        paragraph(doc, f"【缺失图片：{filename}】", indent=False, center=True)
    cap = doc.add_paragraph()
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = cap.add_run(caption)
    set_font(run, size=9.5)


def new_page(doc: Document):
    doc.add_page_break()


def cover(doc: Document):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(16)
    r = p.add_run("软件项目管理实践报告")
    set_font(r, name="黑体", size=22, bold=True)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_after = Pt(24)
    r = p.add_run("智能刷题与组卷平台")
    set_font(r, name="黑体", size=20, bold=True)

    info = [
        ("课程名称", "软件项目管理实践"),
        ("项目名称", "智能刷题与组卷平台"),
        ("报告类型", "期末课程报告"),
        ("学生姓名", "张皓哲"),
        ("完成日期", "2026-05-10"),
    ]
    table(doc, ["项目要素", "内容"], info)
    paragraph(
        doc,
        "本报告依据项目源码、设计说明、测试与部署文档、Git 历史以及任务看板截图撰写，重点围绕项目整体架构、需求实现、数据库设计、迭代过程、版本控制和质量保证展开分析。其中第四部分和第五部分重点体现本人在项目中的实际工作内容与过程管理。",
    )
    new_page(doc)


def toc(doc: Document):
    heading(doc, "目录", 1)
    toc_items = [
        "1 项目概述",
        "2 需求分析与技术选型",
        "2.1 需求分析",
        "2.1.1 项目背景与目的",
        "2.1.2 核心功能需求",
        "2.1.3 非功能需求",
        "2.1.4 用户群体",
        "2.2 技术选型",
        "2.2.1 前端技术选型",
        "2.2.2 后端技术选型",
        "2.2.3 数据库与存储选型",
        "2.2.4 辅助工具与插件",
        "2.2.5 技术选型理由",
        "3 系统设计",
        "3.1 开发环境配置",
        "3.2 整体架构",
        "3.3 模块划分",
        "3.4 核心算法设计",
        "3.4.1 顺序刷题算法",
        "3.4.2 随机刷题算法",
        "3.4.3 智能组卷算法",
        "3.4.4 自动阅卷算法",
        "3.5 数据库设计",
        "3.5.1 数据库概述",
        "3.5.2 数据库 E-R 图",
        "3.5.3 数据表详细设计",
        "3.5.4 数据表关联说明",
        "4 个人工作内容",
        "5 敏捷迭代管理实践",
        "6 版本控制与 Git 提交记录",
        "7 接口测试与功能验证",
        "8 项目总结与后续优化",
    ]
    for item in toc_items:
        bullet(doc, item)
    new_page(doc)


def section1(doc: Document):
    heading(doc, "1 项目概述", 1)
    paragraph(
        doc,
        "智能刷题与组卷平台是一个面向教学练习与课程考核场景的综合性系统。项目并非单一的刷题页面集合，而是围绕“题库维护—学生练习—考试发布—在线交卷—成绩分析—部署交付”形成完整闭环，既服务学生端的日常训练，也服务教师或管理员端的考试管理与数据复盘。",
    )
    paragraph(
        doc,
        "从仓库结构上看，项目由后端多模块工程 `quiz-platform`、前端工程 `quiz-frontend`、初始化数据目录 `quiz-data`、测试与质量保证目录 `quality-assurance`、反向代理配置目录 `nginx`、交付说明目录 `readme` 以及本次课程报告目录组成。这样的结构体现出较清晰的工程边界：业务实现、数据准备、部署配置、测试验证和文档交付被分别沉淀。",
    )
    paragraph(
        doc,
        "项目最终落地为 Spring Boot 3.2.5 + Vue 3.5.30 + MongoDB + Redis + Nginx + Docker Compose 的前后端分离系统，支持课程管理、题库管理、顺序刷题、随机刷题、错题本、试卷生成、在线考试、自动判分、成绩分析和排行榜等功能。相比只做局部功能演示的课程项目，该系统更强调可运行、可演示、可验收和可交付。",
    )
    table(
        doc,
        ["组成部分", "目录或模块", "作用"],
        [
            ["后端业务", "quiz-platform", "以多模块单体形式实现认证、课程、题库、刷题、考试和分析逻辑"],
            ["前端界面", "quiz-frontend", "实现学生端与管理端的页面交互、状态管理与接口调用"],
            ["初始数据", "quiz-data", "提供课程、题目、用户等 JSON 数据，启动时自动导入"],
            ["质量保证", "quality-assurance", "沉淀黑盒、白盒、压力测试和性能分析报告与脚本"],
            ["部署入口", "docker-compose.yml / nginx / start.bat", "支撑本地启动、容器编排和统一入口代理"],
            ["交付文档", "README.md / readme", "提供部署、使用、运维、性能说明等交付材料"],
        ],
    )


def section2(doc: Document):
    heading(doc, "2 需求分析与技术选型", 1)

    heading(doc, "2.1 需求分析", 2)
    heading(doc, "2.1.1 项目背景与目的", 3)
    paragraph(
        doc,
        "传统教学场景中，题库维护、学生练习、试卷管理与成绩复盘往往分散在不同工具中：练习数据难以沉淀，考试结果难以和题库质量关联，教师也难以从知识点维度快速定位班级薄弱项。该项目的目标是将这些分散流程统一到一个平台中，用同一套用户体系和同一套题库模型支撑平时练习与正式考试。",
    )
    paragraph(
        doc,
        "项目说明文档中给出的定位非常明确：一端是面向学生的刷题平台，另一端是面向管理员或教师的组卷平台。二者共享题库与课程信息，业务链路相互贯通。学生端强调练习反馈与学习节奏，管理端强调题库维护、试卷发布与考试分析，因此系统必须同时兼顾学习体验和教学管理体验。",
    )

    heading(doc, "2.1.2 核心功能需求", 3)
    table(
        doc,
        ["需求主体", "核心功能", "代码中的落地位置"],
        [
            ["学生端", "登录、选课、顺序刷题、随机刷题、错题本、考试中心、成绩中心", "router/index.ts、views/student、PracticeService、ExamService、AnalyticsService"],
            ["管理端", "课程管理、题库管理、用户管理、组卷、试卷发布、考试分析", "views/admin2、CourseController、QuestionAdminController、UserController、ExamController"],
            ["系统层", "自动导入初始数据、统一鉴权、统一异常、统一响应、缓存与排行榜", "DataImportService、SecurityConfig、GlobalExceptionHandler、CacheService、RankingService"],
            ["验收层", "黑盒测试、白盒测试、压力测试脚本、性能分析与部署文档", "quality-assurance、README、QUICK_START、readme 目录"],
        ],
    )
    paragraph(
        doc,
        "从实际代码看，核心需求不是停留在设计文档层面，而是分别形成了清晰的接口组：`/api/auth` 负责认证，`/api/courses` 负责课程，`/api/admin/questions` 负责后台题库，`/api/practice` 负责学生练习，`/api/exams` 负责试卷与考试，`/api/analytics` 负责成绩与排行榜。这样的接口边界与前端页面分区基本一致。",
    )

    heading(doc, "2.1.3 非功能需求", 3)
    table(
        doc,
        ["非功能维度", "项目要求", "实际实现"],
        [
            ["安全性", "需要区分学生与管理员权限，避免越权访问", "Spring Security + JWT + @PreAuthorize + 401/403 统一 JSON 响应"],
            ["稳定性", "避免暴力登录与重复交卷破坏系统状态", "登录接口 8 次 / 300 秒限流，考试提交 30 秒 Redis 锁防重复提交"],
            ["性能", "降低高频读请求对数据库的压力", "刷题题目列表按课程、难度、标签组合缓存 10 分钟，排行榜使用 Redis ZSET"],
            ["可维护性", "业务模块清晰、错误处理统一、文档可读", "Maven 多模块、统一响应体 R、统一异常处理、readme 子文档"],
            ["可部署性", "便于在新环境快速复现并验收", "Docker Compose、Nginx、start.bat、deploy.bat、健康检查与环境变量配置"],
        ],
    )
    paragraph(
        doc,
        "项目还额外体现出一个较有课程特色的非功能需求：演示连续性。`quiz-frontend/src/api/student.ts` 中实现了 `requestWithFallback`，当个别学生端接口在联调阶段不可用时，页面可以回退到演示数据继续完成页面展示与交互。这一设计虽然不是生产系统常见做法，但对课程答辩和阶段验收具有很强的实用性。",
    )

    heading(doc, "2.1.4 用户群体", 3)
    table(
        doc,
        ["用户群体", "主要目标", "典型页面或入口"],
        [
            ["学生", "完成日常练习、参加考试、查看成绩与错题", "首页、刷题页、考试中心、错题本、成绩中心"],
            ["管理员/教师", "维护课程与题库、组织考试、分析教学结果", "课程管理、题库管理、试卷管理、数据分析页"],
            ["项目验收者", "快速启动系统、验证主流程、查看测试与部署资料", "README、QUICK_START、quality-assurance、readme 目录"],
        ],
    )

    heading(doc, "2.2 技术选型", 2)
    heading(doc, "2.2.1 前端技术选型", 3)
    table(
        doc,
        ["技术", "版本", "用途"],
        [
            ["Vue", "3.5.30", "页面组件与组合式开发"],
            ["TypeScript", "5.9.3", "为接口、状态和页面模型提供类型约束"],
            ["Vite", "8.0.1", "本地开发与前端构建"],
            ["Pinia", "2.3.1", "登录态与用户信息管理"],
            ["Vue Router", "4.6.4", "学生端、管理端与考试端路由控制"],
            ["Element Plus", "2.13.6", "表单、表格、卡片、对话框等 UI 组件"],
            ["Axios", "1.13.6", "统一请求封装与 Token 自动刷新"],
        ],
    )
    paragraph(
        doc,
        "前端实际呈现中可以看到两个显著特点：一是系统保留了早期 `views/admin` 页面，同时路由已经切换到第七周迭代后的 `views/admin2` 和 `AdminLayoutV2`；二是学生端页面不只是功能填充，还加入了学习状态、快捷挑战、排行榜、趋势回放等更具交互性的设计，说明后期迭代重心已从“能用”转向“更适合演示与使用”。",
    )

    heading(doc, "2.2.2 后端技术选型", 3)
    table(
        doc,
        ["技术", "版本", "用途"],
        [
            ["Java", "17", "后端主要开发语言"],
            ["Spring Boot", "3.2.5", "整体后端框架与模块聚合基础"],
            ["Spring Security", "6.x", "鉴权、权限拦截与角色控制"],
            ["Spring Data MongoDB", "Spring Boot 3.2.5 体系内", "MongoDB 数据访问"],
            ["JWT (jjwt)", "0.12.5", "Access Token 与 Refresh Token 生成与校验"],
            ["MapStruct", "1.5.5.Final", "对象映射支持"],
            ["Hutool", "5.8.26", "工具类与通用辅助能力"],
            ["SpringDoc", "2.5.0", "Swagger API 文档输出"],
        ],
    )
    paragraph(
        doc,
        "后端并没有采用微服务，而是采用“模块化单体”结构：`quiz-auth`、`quiz-course`、`quiz-question`、`quiz-practice`、`quiz-exam`、`quiz-analytics` 等模块在同一个应用中运行，由 `quiz-app` 统一启动。对于课程项目而言，这种设计在工程组织与部署复杂度之间取得了较好的平衡：既保留了清晰的职责边界，又避免了过早引入服务拆分、注册发现和分布式调用成本。",
    )

    heading(doc, "2.2.3 数据库与存储选型", 3)
    table(
        doc,
        ["技术", "定位", "在项目中的作用"],
        [
            ["MongoDB 7", "主数据库", "存储用户、课程、题目、试卷、成绩、错题本与导入元数据"],
            ["Redis 7", "缓存与状态库", "登录限流、题目缓存、排行榜、考试防重复提交"],
            ["本地 JSON 数据目录", "初始数据源", "在启动时由 DataImportService 导入课程、题目和用户数据"],
            ["Nginx", "统一入口", "反向代理前后端、处理 SPA 回退与静态资源缓存"],
        ],
    )
    paragraph(
        doc,
        "需要特别指出的是，设计说明文档中题目难度最初按 1 至 5 设计，但当前实现通过 `DataImportService` 将导入数据规范化为 `EASY`、`MEDIUM`、`HARD` 三档。说明项目在落地阶段为了减少前后端映射复杂度，对模型做了工程化简化。",
    )

    heading(doc, "2.2.4 辅助工具与插件", 3)
    table(
        doc,
        ["工具", "用途", "体现位置"],
        [
            ["Swagger / SpringDoc", "接口查看与联调", "application.yml 中开放 `/swagger-ui.html`"],
            ["Docker Compose", "统一编排后端、MongoDB、Redis 和 Nginx", "docker-compose.yml"],
            ["PingCode / 看板工具", "需求拆解、负责人分配、燃尽跟踪", "picture 目录中的看板与燃尽图截图"],
            ["k6 + QA 脚本", "压力测试与接口冒烟验证", "quality-assurance/core-api-stress"],
            ["Gitee / Git", "版本管理与贡献统计", "git1.png、git2.png、git仓库统计.png"],
        ],
    )

    heading(doc, "2.2.5 技术选型理由", 3)
    paragraph(
        doc,
        "前端选择 Vue 3 技术栈的原因主要有三点。第一，页面形态以管理后台、卡片式仪表盘和表单交互为主，Vue 3 配合 Element Plus 能快速完成结构稳定的页面；第二，Pinia 与 Vue Router 对角色路由和页面状态管理更直接；第三，Vite 的开发体验较轻，适合课程节奏下的快速联调与迭代。",
    )
    paragraph(
        doc,
        "后端选择 Spring Boot 3.2.5 的原因在于其工程组织能力强、生态成熟，便于在一个学期内同时落地认证、缓存、数据库访问和文档生成。模块化单体方案也更适合当前项目规模：代码可以按领域拆分，但部署与调试仍维持单应用复杂度，不会让基础设施问题盖过业务实现本身。",
    )
    paragraph(
        doc,
        "MongoDB 与 Redis 的组合也具有明显针对性。题目、试卷、错题本与答题记录天然更适合文档型结构；标签、选项、知识点、嵌套答案等字段在 MongoDB 中组织更自然。Redis 则非常适合登录限流、排行榜、题目缓存和重复提交锁这类高频、短期、状态型数据。Docker Compose 与 Nginx 的加入，则让项目从“开发代码”走向“可交付系统”。",
    )


def section3(doc: Document):
    heading(doc, "3 系统设计", 1)

    heading(doc, "3.1 开发环境配置", 2)
    heading(doc, "3.1.1 硬件配置", 3)
    table(
        doc,
        ["配置项", "建议配置", "说明"],
        [
            ["处理器", "双核及以上", "支持前端构建、后端运行和 MongoDB/Redis 并行服务"],
            ["内存", "8GB 起步，16GB 更佳", "便于同时运行 IDE、Node、JVM、MongoDB 与 Redis"],
            ["磁盘", "20GB 以上可用空间", "用于仓库、依赖、构建产物和数据库文件"],
            ["网络", "本地局域网或校园网", "便于依赖下载、Gitee 同步与多设备演示"],
        ],
    )
    paragraph(
        doc,
        "从当前工程看，项目更偏向教学演示和课程验收场景，对硬件没有极端要求，但如果需要同时进行前端热更新、后端编译、MongoDB 初始化导入和压力测试，16GB 内存会明显更稳定。",
    )

    heading(doc, "3.1.2 软件配置", 3)
    table(
        doc,
        ["软件", "版本或要求", "作用"],
        [
            ["Windows", "Windows 11", "当前测试报告与脚本编写的主环境"],
            ["JDK", "17+", "运行 Spring Boot 3.2.5 后端"],
            ["Maven", "3.8+ / 报告环境为 3.9.10", "管理后端多模块构建"],
            ["Node.js", "18+ / 报告环境为 22.x", "运行前端依赖与 Vite 本地开发服务"],
            ["MongoDB", "7.0+", "主数据库"],
            ["Redis", "7.x", "缓存、限流和排行榜"],
            ["Docker Desktop 或 Docker Engine", "可选但推荐", "快速完成容器化部署与复现"],
        ],
    )

    heading(doc, "3.1.3 环境变量配置", 3)
    table(
        doc,
        ["变量名", "默认值", "作用"],
        [
            ["SERVER_PORT", "8080", "控制后端启动端口"],
            ["SPRING_DATA_MONGODB_URI", "mongodb://localhost:27017/quiz_db", "控制 MongoDB 连接"],
            ["SPRING_DATA_REDIS_HOST", "localhost", "控制 Redis 主机地址"],
            ["SPRING_DATA_REDIS_PORT", "6379", "控制 Redis 端口"],
            ["JWT_SECRET", "内置默认值", "JWT 签名密钥，生产环境需替换"],
            ["JWT_ACCESS_TOKEN_EXPIRATION", "7200000", "Access Token 过期时间"],
            ["JWT_REFRESH_TOKEN_EXPIRATION", "604800000", "Refresh Token 过期时间"],
            ["QUIZ_DATA_PATH", "../quiz-data", "启动时导入课程、题目与用户数据的目录"],
        ],
    )
    paragraph(
        doc,
        "值得注意的是，`QUIZ_DATA_PATH` 并不仅仅是一个路径配置。应用启动后，`DataImportService` 会扫描该目录、读取 JSON 文件、比较上次导入时间戳，并对题目难度、答案解析、课程关联等字段进行归一化处理；如果题目中出现课程缺失，还会自动补齐课程数据。这让演示环境可以通过仓库内置数据快速恢复到可用状态。",
    )

    heading(doc, "3.2 整体架构", 2)
    table(
        doc,
        ["层次", "组成", "职责"],
        [
            ["表示层", "Vue 3 学生端、管理端、考试端页面", "承载登录、刷题、考试、管理和分析等交互逻辑"],
            ["入口层", "Nginx", "统一前端静态资源访问、代理 `/api` 请求并处理单页应用路由回退"],
            ["业务层", "Spring Boot 多模块单体", "实现认证、题库、课程、刷题、考试、分析与缓存联动"],
            ["数据层", "MongoDB + Redis + quiz-data", "保存持久数据、缓存热点数据、维护状态型数据与初始化数据源"],
        ],
    )
    paragraph(
        doc,
        "浏览器请求进入系统后，静态页面由 Nginx 直接返回，接口请求转发给 Spring Boot 后端，再由后端访问 MongoDB 和 Redis。对于学生端的若干展示型页面，当前前端又增加了一层演示兜底：当接口暂不可用时，`student.ts` 会回退到本地演示数据继续渲染页面，这保证了答辩展示时的可连续性。",
    )
    paragraph(
        doc,
        "项目部署层面，`docker-compose.yml` 将 `nginx + quiz-backend + mongo + redis` 四个核心容器统一编排，后端容器挂载 `quiz-data` 目录为只读卷，并通过健康检查、自动重启和 JVM 参数设置控制运行状态。这说明项目已经超出单机代码作业范畴，具备了基本的环境治理意识。",
    )

    heading(doc, "3.3 模块划分", 2)
    table(
        doc,
        ["后端模块", "职责", "关键实现点"],
        [
            ["quiz-auth", "认证与授权", "JWT 生成与校验、Refresh Token、登录限流、角色注解保护"],
            ["quiz-user", "用户管理", "管理员侧用户创建、状态修改、角色过滤与数量统计"],
            ["quiz-course", "课程管理", "课程增删改查、关键词检索、计数接口"],
            ["quiz-question", "题库管理", "后台题目 CRUD、批量导入、题型与难度过滤"],
            ["quiz-practice", "刷题模块", "顺序刷题、随机刷题、错题本、进度跟踪、练习积分"],
            ["quiz-exam", "组卷与考试", "手动组卷、自动组卷、学生考试列表、交卷、自动判分"],
            ["quiz-analytics", "成绩分析", "成绩列表、试卷回顾、个人报告、考试分析、排行榜"],
            ["quiz-app", "启动聚合", "统一启动、管理员与学生默认账号初始化、数据目录导入"],
        ],
    )
    table(
        doc,
        ["前端分区", "主要页面", "说明"],
        [
            ["认证区", "Login、Register", "负责登录、注册与首次鉴权进入"],
            ["学生区", "Dashboard、PracticeView、ExamCenter、ExamView、WrongBook、MyScores、ExamReview", "承载练习、考试、成绩回顾主链路"],
            ["管理区", "Dashboard、QuestionManage、CourseManage、ExamManage、UserManage、Analytics", "承载教学管理与数据复盘"],
            ["布局区", "DefaultLayout、ExamLayout、AdminLayoutV2", "分别对应学生常规页、考试专用页与新版管理后台"],
        ],
    )
    paragraph(
        doc,
        "前端模块划分还有一个很值得分析的细节：仓库中仍保留 `views/admin` 与 `views/admin2` 两套管理页实现，而实际路由已指向 `admin2`。这说明第七周迭代阶段对管理端进行了升级替换，老页面没有立即删除，而是以较低风险方式完成结构迁移。这种保守迭代策略对课程项目而言是合理的。",
    )

    heading(doc, "3.4 核心算法设计", 2)
    paragraph(
        doc,
        "在本项目中，算法并不是孤立存在的数学模块，而是直接嵌入到刷题、组卷、考试和判分的业务流程中。`刷题平台说明文档` 给出了较完整的理想设计思路，而当前代码则在课程项目周期和实现复杂度限制下，选择了更偏工程实用的落地方式。因此，本节既需要说明算法设计原理，也需要指出其与当前实现之间的对应关系。",
    )

    heading(doc, "3.4.1 顺序刷题算法", 3)
    paragraph(
        doc,
        "说明文档中的顺序刷题算法设计思路为：先根据 `studentId` 和 `courseId` 查询刷题进度，再按难度和题目顺序获取题目列表，跳过已完成题目，返回当前位置的下一题；当某一难度级别的题目完成后再自动推进到下一难度，直到全部刷完。该思路本质上强调的是“循序渐进”和“按学习路径推进”。",
    )
    paragraph(
        doc,
        "当前代码实现位于 `quiz-platform/quiz-practice/src/main/java/com/quiz/practice/service/PracticeService.java`。实际落地时，系统先通过 `loadQuestions(courseId, null, null)` 读取课程题目列表，再通过 `PracticeProgressRecord.sequentialIndex` 获取当前顺序位置。每次取题时将当前题 ID 和记为 `currentQuestionId`，提交后顺序索引加一，并同步更新 `currentQuestionSubmitted` 与 `currentQuestionCorrect` 等状态字段。这种实现将说明文档中的“顺序推进”思想转化成了基于进度记录的状态机模型。",
    )
    number(doc, "输入：用户 ID、课程 ID。")
    number(doc, "取题阶段：读取课程题目列表，根据 `sequentialIndex` 返回当前应练习题目。")
    number(doc, "状态记录：将题目 ID、刷题模式和是否已提交写入 `practice_progress`。")
    number(doc, "提交阶段：校验当前题是否匹配，答题后累加尝试数、正确数或错误数，并推进顺序索引。")
    number(doc, "输出：返回题目内容、答案解析和最新练习进度。")

    heading(doc, "3.4.2 随机刷题算法", 3)
    paragraph(
        doc,
        "说明文档中的随机刷题算法采用 MongoDB 聚合管道思路：按课程、标签、难度和已完成题目过滤候选集，再通过 `$sample` 随机抽取一题；如果结果为空，则放宽条件允许已做过题目重新进入候选池。该设计强调的是“抽样练习”和“在有限题库中维持随机性”。",
    )
    paragraph(
        doc,
        "当前实现没有直接使用聚合管道，而是先加载课程题目列表，再在 Java 内存中进行筛选。具体做法是：`loadQuestions` 会依据课程 ID、难度和标签完成过滤，并按创建时间排序；`getRandomQuestion` 再优先筛选未完成题目，如果未完成题目为空，则退回到完整候选集；最后取候选列表中的第一个元素作为当前题。这说明当前系统实现的是一种“伪随机/受控随机”策略，优先保证主流程稳定与结果可复现，而不是追求完全的数据库级随机抽样。",
    )
    number(doc, "输入：用户 ID、课程 ID、可选难度、可选标签集合。")
    number(doc, "候选集过滤：按课程、难度、标签筛选题目列表。")
    number(doc, "优先级处理：优先取未完成题目，若没有未完成题目则允许重复抽题。")
    number(doc, "当前题激活：记录当前题 ID 和模式为 `RANDOM`。")
    number(doc, "输出：返回题目与最新进度，供学生继续作答。")
    paragraph(
        doc,
        "这一实现与说明文档的差异也反映了课程项目中的典型取舍：文档方案更接近理想算法设计，代码方案则优先降低复杂度、提高调试可控性，并配合 Redis 缓存减少重复过滤带来的性能损耗。",
    )

    heading(doc, "3.4.3 智能组卷算法", 3)
    paragraph(
        doc,
        "说明文档中给出的智能组卷算法是“贪心 + 回溯”的设计：系统首先按题型分区建立候选题池，再按知识点覆盖率、难度分布、使用频率和正确率等条件择题；若某一分区或约束不满足，就通过回溯替换继续搜索，直到满足覆盖率、难度偏差和无重复等质量指标。该方案已经具备较完整的自动组卷思想。",
    )
    paragraph(
        doc,
        "当前代码中的自动组卷实现位于 `quiz-platform/quiz-exam/src/main/java/com/quiz/exam/service/ExamService.java`。实际实现采用了更工程化的分步分配算法：先利用 `countByCourseIdGroupedByType` 统计每种题型的可用题量，再基于前端传入的 section 权重、题目总数和每类题型的可用数量计算分配结果；对于每个 section，再调用 `getRandomQuestionsByTypeAndCourse` 从题库中随机抽取题目生成 `paper_questions`。这说明当前实现更接近“按权重规划 section 数量 + 按题型随机抽题”的自动组卷方案，而不是完整的多约束回溯搜索器。",
    )
    number(doc, "输入：课程 ID、总题数、分区配置（题型、题数、每题分值）。")
    number(doc, "资源评估：统计每种题型的可用题量，判断题库是否满足组卷规模。")
    number(doc, "分区分配：根据 section 权重与总题量，计算每类题型应分配的题数。")
    number(doc, "候选抽题：针对每个 section 随机抽取足够数量的题目。")
    number(doc, "结果持久化：保存 `exams` 与 `paper_questions`，形成试卷与题目关联。")
    paragraph(
        doc,
        "尽管当前实现没有完全实现说明文档中的难度分布、知识点覆盖率和回溯修复，但第五周迭代已经通过看板任务明确引入了“组卷质量评估报告”的思路。这说明项目在管理和设计层面为更高级的组卷算法预留了方向，而当前版本则先完成了可运行、可发布的自动组卷主链路。",
    )

    heading(doc, "3.4.4 自动阅卷算法", 3)
    paragraph(
        doc,
        "说明文档中的自动阅卷算法按照题型给出清晰规则：单选题和判断题完全匹配得满分；多选题完全匹配满分、少选且无错选得半分；填空题去空格匹配；简答题按关键词匹配评分并标记待复核；编程题则保留为后续可接入沙箱判题的扩展接口。",
    )
    paragraph(
        doc,
        "当前代码在 `ExamService` 的 `judgeQuestion`、`judgeMultipleChoice` 与 `judgeShortAnswer` 中完成了这套规则的工程化落地。单选、判断、多选和填空题都按照标准答案与学生答案比对；简答题会先提取标准答案中的关键词，若答案中使用 `|` 分隔则按显式关键词集合处理，否则从句子中提取关键词，再根据命中比例计算得分。这个实现与说明文档高度一致，是项目中设计与代码吻合度最高的算法部分之一。",
    )
    table(
        doc,
        ["题型", "说明文档规则", "当前代码实现"],
        [
            ["SINGLE_CHOICE / TRUE_FALSE", "完全匹配满分，否则 0 分", "标准答案与学生答案归一化后完全比较"],
            ["MULTIPLE_CHOICE", "全对满分，少选无错选半分，其余 0 分", "通过集合比较判断全对、子集或错误情况"],
            ["FILL_BLANK", "去空格匹配，支持 `|` 分隔多个正确答案", "拆分标准答案集合并对学生答案去空格归一化"],
            ["SHORT_ANSWER", "关键词匹配评分并待复核", "提取关键词并按命中比例折算分数，记入主观题得分"],
            ["CODING", "预留接口", "当前版本尚未真正实现判题流程"],
        ],
    )
    paragraph(
        doc,
        "这一算法设计的工程价值在于，它既满足了课程项目中“自动出分”的核心诉求，又控制了实现复杂度，没有在短周期内引入高成本的 NLP 语义评分或代码沙箱判题。因此它是一种符合课程边界、且可继续扩展的算法构建方式。",
    )

    heading(doc, "3.5 数据库设计", 2)
    heading(doc, "3.5.1 数据库概述", 3)
    paragraph(
        doc,
        "数据库采用 MongoDB 文档模型。系统运行时实际使用的核心集合包括 `users`、`courses`、`questions`、`exams`、`paper_questions`、`exam_results`、`practice_progress`、`practice_wrong_book`、`score_records` 和 `data_import_metadata`。其中 `questions` 集合由 `QuestionRecord` 驱动，是刷题、考试与后台管理的共同题源。",
    )
    paragraph(
        doc,
        "需要注意的是，仓库中还存在一个较早期的 `com.quiz.question.entity.Question` 实体，集合名为 `question`；但当前学生端、考试端和管理端的主流程都已经围绕 `question.admin.entity.QuestionRecord` 和 `questions` 集合展开。也就是说，项目在演进过程中保留了历史建模，但实际主路径已经统一到新的后台题库模型。",
    )

    heading(doc, "3.5.2 数据库 E-R 图", 3)
    paragraph(
        doc,
        "结合实体定义和实际集合关系，可以将本项目的主要数据库关系概括为如下文字图：",
    )
    mono_block(
        doc,
        [
            "users (1) ---- (N) practice_progress      by userId",
            "users (1) ---- (N) practice_wrong_book    by userId",
            "users (1) ---- (N) exam_results           by studentId",
            "courses (1) ---- (N) questions            by courseId",
            "courses (1) ---- (N) exams                by courseId",
            "exams (1) ---- (N) paper_questions        by paperId",
            "questions (1) ---- (N) paper_questions    by questionId",
            "exams (1) ---- (N) exam_results           by examId",
            "questions (1) ---- (N) practice_wrong_book by questionId",
            "exam_results (1) ---- (N) questionResults (embedded inside documents)",
        ],
    )
    paragraph(
        doc,
        "其中 `paper_questions` 起到试卷与题目之间的关联表作用；`questionResults` 则不是独立集合，而是嵌套在 `exam_results` 文档中的答题结果数组。这样的设计减少了联表成本，更符合 MongoDB 的文档式使用方式。",
    )

    heading(doc, "3.5.3 数据表详细设计", 3)
    table(
        doc,
        ["集合", "关键字段", "说明"],
        [
            ["users", "username、password、role、courses、status", "存储账号、角色、选课关系和启用状态，username/email 带唯一索引"],
            ["courses", "name、code、description、status", "承载课程信息，是题库与考试的上层边界"],
            ["questions", "courseId、type、difficulty、content、options、answer、tags", "项目实际题库核心集合，支持后台管理、刷题和考试复用"],
            ["practice_progress", "userId、courseId、sequentialIndex、completedQuestionIds、currentQuestionId", "记录学生在某门课程下的刷题进度、当前题状态和统计值"],
            ["practice_wrong_book", "userId、courseId、questionId、studentAnswer、wrongCount", "存储错题本数据，按用户和题目唯一约束"],
            ["exams", "name、courseId、sections、status、generationMode", "存储试卷元信息与组卷结果摘要"],
            ["paper_questions", "paperId、questionId、score、sortOrder", "维护试卷和题目之间的展开关系"],
            ["exam_results", "examId、studentId、score、status、questionResults", "记录考试结果、自动判分结果与每题作答详情"],
            ["score_records", "userId、submittedAt", "保留较早期的成绩记录结构，当前主要作为兼容与历史数据读取集合"],
            ["data_import_metadata", "collectionName、lastImported", "记录各数据目录最后一次导入时间戳，避免重复全量导入"],
        ],
    )

    heading(doc, "3.5.4 数据表关联说明", 3)
    number(doc, "用户与练习进度是一对多关系，但由于同一用户在同一课程下只保留一条进度文档，因此 `practice_progress` 对 `userId + courseId` 使用唯一约束。")
    number(doc, "用户与错题本是一对多关系，同一题在同一用户、同一课程下只保留一条错题记录，因此 `practice_wrong_book` 对 `userId + courseId + questionId` 使用唯一约束。")
    number(doc, "课程与题目、课程与试卷均是一对多关系，课程是题库组织和考试归属的共同边界。")
    number(doc, "试卷与题目通过 `paper_questions` 关联，避免在 `exams` 文档中直接持有过大的题目明细。")
    number(doc, "考试结果与试卷、学生分别建立归属关系，`exam_results(examId, studentId)` 唯一索引用于从数据库层面防止重复交卷。")
    paragraph(
        doc,
        "在源码分析中还可以发现一个值得记录的问题：`init-mongo.js` 为 `practice_progress` 创建的索引字段是 `studentId + courseId`，而当前实体 `PracticeProgressRecord` 实际使用的是 `userId + courseId`。这类设计与实现之间的小偏差不会阻断系统运行，但属于后续必须统一的数据库治理项。",
    )


def section4(doc: Document):
    heading(doc, "4 个人工作内容", 1)

    heading(doc, "4.1 项目统筹与管理工作", 2)
    paragraph(
        doc,
        "在本项目中，本人承担了较强的组织与统筹职责。具体做法并不是简单记录“要做什么”，而是将需求进一步拆分为可验收的用户故事、任务和缺陷条目，再通过看板明确负责人、优先级和迭代阶段，使项目推进从一开始就具备可追踪性。",
    )
    paragraph(
        doc,
        "从个人责任截图可以看到，本人负责的事项覆盖了题目批量导入、答题后解析展示、组卷质量评估报告、考试整体分析、知识点薄弱分析、Redis 热点缓存、Nginx 反向代理与 HTTPS 等多个方向。这说明个人工作内容并非集中在单个页面，而是横跨产品梳理、前后端联调、工程化收口和交付材料准备。",
    )
    figure(doc, "负责人为张皓哲的刷题平台工作项1.png", "图 4-1 个人负责工作项汇总", 16.0)
    figure(doc, "负责人为张皓哲的刷题平台总需求.png", "图 4-2 个人负责需求视图", 16.0)

    heading(doc, "4.2 核心技术开发工作", 2)
    paragraph(
        doc,
        "结合 Git 历史，个人的核心技术开发工作主要集中在四个方面。第一，完成管理端题库管理与相关页面搭建，对应 `5fd6ed5`，为后续课程、试卷和学生刷题主链路提供了后台维护入口。第二，围绕刷题与考试流程进行联调重构，对应 `8bf687f`、`9333ba8`、`0056e44` 等提交，强化了题目详情回显、考试提交流程和练习进度校验逻辑。第三，围绕学生端体验优化页面结构和响应式布局，对应 `e62d7f0`、`3d89988`。第四，在第七周迭代中进一步补齐排行榜、评分增强、前端状态反馈和 QA 材料，对应 `45d9676`、`fa3f42a`、`6f1f24c`。",
    )
    table(
        doc,
        ["个人提交", "主要内容", "对应成果"],
        [
            ["5fd6ed5", "实现管理员题库管理", "形成后台题目 CRUD 能力与管理端入口"],
            ["8bf687f / 6340dae", "修正组卷功能与题目检索", "增强题目获取、试卷详情显示与第二次迭代材料"],
            ["9333ba8", "重构考试与成绩链路", "完善学生考试、成绩回顾和后端提交逻辑"],
            ["e62d7f0 / 3d89988", "优化学生端与布局样式", "增强学生首页、课程管理、响应式展示和用户体验"],
            ["0056e44", "增强练习进度与当前题校验", "避免错位提交，补齐刷题状态机闭环"],
            ["45d9676 / fa3f42a", "加入排行榜 API、评分增强、黑盒测试报告与状态展示", "补齐第七周功能、分析和 QA 资产"],
        ],
    )
    paragraph(
        doc,
        "如果从实际代码触达范围来看，个人工作同时覆盖 `quiz-frontend/src/views/student/*`、`quiz-frontend/src/views/admin2/*`、`quiz-platform/quiz-practice`、`quiz-platform/quiz-exam`、`quiz-platform/quiz-analytics`、`quiz-platform/quiz-common` 以及部署与 README 相关文件。这类跨层改动说明个人承担的不是单点编码，而是端到端的实现与收口。",
    )

    heading(doc, "4.3 版本控制与代码管理", 2)
    paragraph(
        doc,
        "在版本控制上，本人存在 `nick701065295` 与 `ZARADEE` 两个提交身份。根据仓库统计，这两个身份对应的提交都属于本人，应在个人贡献统计中合并计算。二者合计形成了本项目中最高频的提交记录之一，也覆盖了从前端页面、后端逻辑到 QA 资产与部署文档的多个层面。",
    )
    paragraph(
        doc,
        "个人提交策略总体遵循“小步快跑、按功能分段”的原则：先做功能骨架，再做联调修正，最后补齐交付文档与测试材料。这样做的好处是，当考试提交流程、成绩分析或刷题进度出现回归时，可以较快定位到引入改动的时间段，而不需要在超大提交中反复追踪。",
    )
    figure(doc, "git仓库统计.png", "图 4-3 仓库贡献者统计截图", 15.5)

    heading(doc, "4.4 测试与优化及交付工作", 2)
    paragraph(
        doc,
        "第七周阶段，本人不仅继续补功能，还参与了测试与交付的成体系收口。对应提交 `fa3f42a`，项目新增并整理了黑盒测试报告、白盒测试报告、压力测试报告、性能分析报告与核心 API 冒烟脚本目录；同时对学生仪表盘、练习页和分析页补充了更适合答辩展示的状态反馈。对应提交 `6f1f24c`，又进一步修正了 Docker、Nginx、一键启动和 README 相关内容，使系统可以更稳定地完成部署与验收。",
    )
    paragraph(
        doc,
        "在性能与稳定性方面，本人参与完善的内容包括：练习题目列表 Redis 缓存、练习与考试排行榜、登录限流、重复交卷锁、快速启动文档、部署说明和运维说明。这些内容并不直接增加页面数量，却显著提升了系统的工程完整度，也是课程项目从“功能演示”走向“可交付系统”的关键一步。",
    )

    heading(doc, "4.5 个人核心工作成果", 2)
    number(doc, "完成了管理端题库管理、学生端刷题与成绩相关页面的多轮实现与联调，打通了从后台维护到学生使用的核心链路。")
    number(doc, "在练习进度、考试提交和成绩分析等关键环节中加入状态校验与结构重构，提升了主链路的一致性和可维护性。")
    number(doc, "推动排行榜、学习状态反馈、黑盒测试报告和质量保证目录落地，强化了第七周迭代的展示效果与验收支撑。")
    number(doc, "补齐了 Docker、Nginx、一键启动和说明文档，使项目更适合在新环境中快速复现。")
    number(doc, "通过看板拆解和 Git 小步提交，将个人工作从功能开发扩展到了需求管理、交付组织和质量控制。")


def section5(doc: Document):
    heading(doc, "5 敏捷迭代管理实践", 1)
    paragraph(
        doc,
        "本项目实际对外展示并用于报告分析的迭代主要有两次：第五周第一次迭代与第七周第二次迭代。与一般按周均匀推进的计划不同，这两个迭代分别承担了“功能能力补齐”和“系统分析与工程收口”两种不同目标，因此更能体现课程项目在中后期的敏捷节奏。",
    )

    heading(doc, "5.1 第五周第一次迭代：需求分析、组卷与刷题闭环完善", 2)
    paragraph(
        doc,
        "第五周迭代的时间区间为 2026 年 4 月 7 日至 4 月 21 日。根据看板概览，迭代总故事点为 62/62，总工作项为 27/27，全部工作项均已完成。该阶段的核心目标，是在已有随机刷题与顺序刷题基础上，加入基于题目标签与难度标签的组卷逻辑，并进一步形成组卷质量评估能力。",
    )
    paragraph(
        doc,
        "对于本人而言，这一轮迭代承担了多个关键衔接任务：题目批量导入、富文本编辑器集成、答题后显示解析、组卷结果配置界面开发、组卷质量评估报告、一次完整冒烟联调以及对学生端尚未完善功能的降级处理等。也就是说，本人既参与功能实现，又承担联调和演示稳定性处理，属于典型的中枢型工作角色。",
    )
    figure(doc, "第五周工作项总览.png", "图 5-1 第五周迭代工作项总览", 16.5)
    figure(doc, "第五周燃尽图.png", "图 5-2 第五周迭代燃尽图", 16.5)
    figure(doc, "第五周第一次迭代看板1.png", "图 5-3 第五周第一次迭代看板（部分）", 16.5)
    figure(doc, "第五周第一次迭代看板2.png", "图 5-4 第五周第一次迭代看板（补充）", 16.5)

    heading(doc, "5.2 第七周第二次迭代：考试评分、分析能力与工程化收口", 2)
    paragraph(
        doc,
        "第七周第二次迭代的时间区间为 2026 年 4 月 21 日至 5 月 10 日。看板概览显示，该阶段共跟踪 38 个工作项，故事点仍为 62/62，工作量比第五周明显扩大，但目标从“多做功能”转向“补全闭环”。具体来说，这一轮重点落在客观题自动评分、主观题辅助评分、多维成绩分析报告、Redis 缓存与排行榜、部署与性能优化、README 与 QA 文档收口等方面。",
    )
    paragraph(
        doc,
        "本人在这一轮中负责或深度参与的事项包括：考试整体分析、知识点薄弱分析（ECharts）、通过 Redis 缓存热点数据、会话与状态管理、Nginx 反向代理与 HTTPS 配置、容器化部署支撑、黑盒测试报告与学生仪表盘学习状态展示等。这些事项共同推动了项目从“已能跑通”向“可展示、可复现、可说明”升级。",
    )
    figure(doc, "第七周第二次迭代总数据看板.png", "图 5-5 第七周第二次迭代总数据看板", 16.5)
    figure(doc, "第七周第二次迭代工作项燃尽图.png", "图 5-6 第七周第二次迭代工作项燃尽图", 16.5)
    figure(doc, "第七周第二次迭代看板1.png", "图 5-7 第七周第二次迭代看板（部分）", 16.5)
    figure(doc, "第七周第二次迭代看板2.png", "图 5-8 第七周第二次迭代看板（补充）", 16.5)
    figure(doc, "第七周第二次迭代看板3.png", "图 5-9 第七周第二次迭代看板（补充二）", 16.5)

    heading(doc, "5.3 两次迭代的节奏对比与复盘", 2)
    table(
        doc,
        ["维度", "第五周第一次迭代", "第七周第二次迭代"],
        [
            ["时间区间", "2026-04-07 至 2026-04-21", "2026-04-21 至 2026-05-10"],
            ["工作项数量", "27", "38"],
            ["故事点", "62/62", "62/62"],
            ["核心目标", "完善刷题能力并加入智能组卷与质量评估", "完善考试评分、成绩分析、缓存优化和部署交付"],
            ["个人角色特点", "功能打通与联调支撑", "系统收口与工程化交付支撑"],
        ],
    )
    paragraph(
        doc,
        "从节奏上看，第五周的特征是“功能成形”，第七周的特征是“闭环收尾”。前者更关注题库、刷题与组卷能否组合成一条主线；后者更关注评分、分析、缓存、部署、文档与测试能否共同构成可验收系统。因此，两次迭代虽然故事点相同，但工作性质并不相同：第五周偏业务扩展，第七周偏工程整合。",
    )
    figure(doc, "第七周燃尽图.png", "图 5-10 第七周总体燃尽图", 16.5)

    heading(doc, "5.4 任务看板管理与需求跟踪", 2)
    paragraph(
        doc,
        "敏捷管理是否有效，不在于看板截图是否存在，而在于需求是否能够从“总需求—工作项—负责人—迭代—提交—交付文档”形成连续映射。结合截图可以发现，本人的工作条目都不是孤立存在，而是能够沿着父工作项或需求类型追溯到更高层目标，例如“知识点薄弱分析”会继续拆分为页面设计与实现条目，“Redis 缓存热点数据”会继续拆分为识别热点数据、接入 Spring Cache 与会话状态重构等子任务。",
    )
    paragraph(
        doc,
        "这种拆分方式有两个直接价值。第一，团队成员能明确当前任务属于“新功能”“体验优化”还是“技术需求”；第二，迭代结束后可以直接将看板、Git 提交和报告内容关联起来，减少课程答辩中“做了什么但无法证明”的问题。对于本人而言，任务追踪不仅服务于管理，也服务于最终的交付呈现。",
    )
    figure(doc, "负责人为张皓哲的刷题平台总需求2.png", "图 5-11 个人负责需求的追踪视图", 16.0)
    figure(doc, "第七周第二次迭代负责人张皓哲工作项.png", "图 5-12 第七周第二次迭代个人工作项", 16.0)


def section6(doc: Document):
    heading(doc, "6 版本控制与 Git 提交记录", 1)

    heading(doc, "6.1 分支管理规范与整体管控", 2)
    paragraph(
        doc,
        "从仓库历史看，项目以 `master` 为主干进行推进，期间存在从远端同步并合并主干的记录，但没有采用复杂的长期分支体系。对于课程项目规模而言，这种做法可以接受：重点不在于模拟大型企业式的分支矩阵，而在于保证关键功能演进具有清晰、可追溯的提交链路。",
    )
    paragraph(
        doc,
        "更重要的是，团队整体提交习惯倾向于按功能阶段拆分，而不是把多类改动混入一次提交中。例如题库管理、组卷算法、考试页面、自动判分、排行榜、Docker 部署和 QA 报告都分别形成了较容易辨认的提交阶段，这为项目回溯、答辩展示和问题定位提供了基础。",
    )

    heading(doc, "6.2 核心 Git 提交记录", 2)
    table(
        doc,
        ["提交号", "作者", "内容概括", "代表意义"],
        [
            ["5fd6ed5", "nick701065295", "实现管理员题库管理", "后台题库维护能力正式落地"],
            ["3797a34", "yan18", "组卷算法更新", "智能组卷主逻辑推进"],
            ["8bf687f", "nick701065295", "修正组卷后端与前端显示", "试卷详情与组卷结果可视化补齐"],
            ["cb41301", "听风丶唤风", "学生开始考试流程与倒计时界面", "在线考试页面链路打通"],
            ["d953c5e", "yan18", "简答题按关键词自动判分", "主观题辅助评分能力形成"],
            ["45d9676", "ZARADEE", "排行榜 API 与评分增强", "第七周分析与激励机制增强"],
            ["fa3f42a", "ZARADEE", "黑盒测试报告与学生仪表盘状态展示", "质量保证材料与演示反馈同步补齐"],
            ["70ea2ff", "yan18", "docker 部署", "容器化交付能力落地"],
        ],
    )
    paragraph(
        doc,
        "除提交内容本身外，仓库统计也给出了一个很直观的信号：提交活动并非集中在单一时间点，而是围绕 4 月上旬到 5 月上旬持续推进。说明项目在第五周和第七周两个关键阶段都保持了活跃开发，而不是仅在最终提交前做集中补档。",
    )
    figure(doc, "git1.png", "图 6-1 Git 提交历史截图", 16.0)
    figure(doc, "git2.png", "图 6-2 Git 提交历史补充截图", 16.0)
    paragraph(
        doc,
        "根据仓库统计截图，`nick701065295` 提交 17 次，`ZARADEE` 提交 4 次。这两个身份在本报告中视为同一成员的个人贡献。此处之所以单独说明，并不是为了重复统计，而是为了避免在课程评分时低估个人在版本控制中的实际工作量。",
    )

    heading(doc, "6.3 代码备份与版本回滚管控", 2)
    paragraph(
        doc,
        "项目没有采用额外的代码备份系统，而是主要依赖 Git 历史进行回滚与恢复。由于关键功能都以相对独立的提交形式出现，因此当考试分析、练习进度或排行榜功能出现回归时，可以优先利用提交历史缩小定位范围。这种做法对于课程项目已经足够有效。",
    )
    paragraph(
        doc,
        "此外，项目还通过 README、部署脚本和数据导入目录配合，形成了另一层“环境级回滚”能力：即便本地数据库被清空，只要保留仓库与 `quiz-data` 目录，也可以重新启动后端并恢复一套可演示的数据环境。这种设计降低了阶段验收中的环境脆弱性。",
    )


def section7(doc: Document):
    heading(doc, "7 接口测试与功能验证", 1)

    heading(doc, "7.1 测试规划与用例设计", 2)
    table(
        doc,
        ["测试类型", "材料位置", "主要验证内容"],
        [
            ["黑盒测试", "quality-assurance/reports/黑盒测试报告.md", "登录、刷题、组卷、考试、分析等主链路输入输出结果"],
            ["白盒测试", "quality-assurance/reports/白盒测试报告.md", "鉴权、缓存、索引、判分、导入逻辑与已识别风险"],
            ["压力测试", "quality-assurance/reports/压力测试报告.md + k6_core_api_load.js", "登录、课程、刷题、成绩报告等高频接口的压力模型"],
            ["性能分析", "quality-assurance/reports/性能分析报告.md", "缓存收益、查询瓶颈、日志级别与索引一致性问题"],
            ["接口冒烟", "quality-assurance/core-api-stress/qa_smoke_and_seed.js", "快速验证管理员与学生主链路是否可运行"],
        ],
    )
    paragraph(
        doc,
        "从测试规划可以看出，项目并没有只停留在“页面能点开”的层面，而是至少构造了四类质量材料：黑盒从业务视角验证结果是否正确，白盒从源码结构定位边界风险，压力测试从接口层面给出压测脚本与指标，性能分析则从缓存、索引、内存聚合和部署参数等角度给出优化建议。这对课程项目而言已经比较完整。",
    )
    paragraph(
        doc,
        "黑盒报告中列出的测试点覆盖了 BB-01 到 BB-20，包含登录鉴权、未登录访问、越权访问、刷题进度、重复提交同题、试卷发布、学生交卷和无结果分析等关键场景。由此可见，测试并非围绕单一路径，而是覆盖了正常场景、异常场景和边界场景。",
    )

    heading(doc, "7.2 功能验证与回归测试", 2)
    paragraph(
        doc,
        "结合源码与报告，当前系统已经能够完成三条完整业务闭环。第一条是“学生练习闭环”：登录—选课—取题—作答—查看解析—沉淀错题—刷新进度。第二条是“考试闭环”：管理员建卷与发布—学生查看可参加考试—在线答题—交卷—自动判分—成绩入库。第三条是“分析闭环”：学生查看个人成绩与趋势—管理员查看考试整体分析、知识点掌握和排行榜。",
    )
    paragraph(
        doc,
        "回归测试层面，项目已经沉淀出明显的工程痕迹。例如 `PracticeService` 使用 `currentQuestionId/currentQuestionMode/currentQuestionSubmitted` 限制错位提交；`ExamService` 使用 Redis 锁与 `exam_results(examId, studentId)` 唯一约束双重避免重复交卷；`AnalyticsService` 能同时返回成绩列表、试卷回顾、学生报告与排行榜。这些能力都使项目具备了持续回归的基础。",
    )
    paragraph(
        doc,
        "同时，测试文档也客观揭示了项目边界。当前机器环境缺少 `k6` 和 Docker，因此压力测试报告更多是基于脚本交付与指标设计，而不是完整实测数据；`AnalyticsService` 中部分分析计算仍在 Java 内存中完成；`QuestionAdminService.listQuestions()` 一类列表查询仍存在 `findAll().stream().filter(...)` 的优化空间。将这些事实写入报告，比笼统宣称“测试全部通过”更符合真实工程情况。",
    )
    table(
        doc,
        ["验证链路", "当前结论", "备注"],
        [
            ["认证与鉴权", "已形成 JWT + 角色控制闭环", "支持登录、刷新 Token、401/403 统一响应和限流"],
            ["刷题主链路", "可运行且状态控制较完整", "支持顺序/随机模式、错题本、进度统计和练习排行榜"],
            ["考试主链路", "可运行且具备防重复提交机制", "支持试卷发布、学生交卷、客观题即时判分"],
            ["成绩分析链路", "可运行，且覆盖学生与管理员双视角", "包括成绩列表、回顾、知识点分析和排行榜"],
            ["压力与性能验证", "脚本与分析已交付，实测环境尚待补齐", "当前应补充 k6 和更稳定的容器环境"],
        ],
    )


def section8(doc: Document):
    heading(doc, "8 项目总结与后续优化", 1)

    heading(doc, "8.1 项目总结", 2)
    paragraph(
        doc,
        "从项目结果看，智能刷题与组卷平台已经完成了从题库维护、学生刷题、在线考试到成绩分析和部署交付的完整闭环。系统结构清晰、模块职责明确，既能够服务课程演示，也具备一定的工程化落地能力。相比只实现局部页面的课程作业，该项目更注重“真实可运行”和“真实可说明”的完整度。",
    )
    paragraph(
        doc,
        "从代码实现看，项目最有价值的部分并不是单个页面，而是多个层面的串联：后端通过模块化单体组织业务，前端通过学生端与管理端分角色呈现，数据层通过 MongoDB 与 Redis 分别承担持久化和状态型数据，部署层通过 Docker Compose 与 Nginx 提供复现基础，质量层通过 QA 目录与多类报告补齐验收支撑。这种串联能力正是软件项目管理实践课程最需要体现的内容。",
    )

    heading(doc, "8.1.1 个人收获与成长", 3)
    number(doc, "对需求拆解、负责人分配、工作项跟踪和燃尽复盘有了更系统的理解，认识到软件管理不是表格维护，而是围绕可验收结果组织开发。")
    number(doc, "在前后端联调中更加重视状态一致性与边界控制，例如刷题当前题校验、重复交卷防护和评分数据结构统一。")
    number(doc, "对部署与交付的理解明显加深，不再只关注代码能否运行，也开始关注 README、脚本、配置、缓存和健康检查。")
    number(doc, "通过阅读并整理测试与性能报告，逐渐形成了用事实陈述项目优点和风险的习惯，而不是只强调已完成内容。")

    heading(doc, "8.2 后续优化方向", 2)
    number(doc, "统一 `practice_progress` 的脚本索引字段与实体字段，将 `studentId` 与 `userId` 的差异彻底消除。")
    number(doc, "将后台题库列表、试卷列表等查询从内存过滤下推到 Repository 层，降低题量增长后的扫描成本。")
    number(doc, "对 `AnalyticsService` 的大规模分析逻辑增加缓存、异步任务或预聚合机制，减少 Java 内存聚合压力。")
    number(doc, "进一步梳理 `score_records` 与 `exam_results` 之间的兼容关系，减少早期模型遗留造成的双轨读取复杂度。")
    number(doc, "逐步减少学生端对演示兜底数据的依赖，最终让所有学生页面都完全以真实接口为准。")


def build_report():
    doc = Document()
    style_document(doc)
    add_footer_page_number(doc)

    cover(doc)
    toc(doc)
    section1(doc)
    section2(doc)
    section3(doc)
    section4(doc)
    section5(doc)
    section6(doc)
    section7(doc)
    section8(doc)

    try:
        doc.save(OUT_PATH)
        return OUT_PATH
    except PermissionError:
        fallback = REPORT_DIR / "张皓哲_软件项目管理实践报告_更新版.docx"
        doc.save(fallback)
        return fallback


if __name__ == "__main__":
    path = build_report()
    print(path)
