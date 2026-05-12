from pathlib import Path

from docx import Document


ROOT = Path(__file__).resolve().parent
TEMPLATE = ROOT / "软件项目管理实践第7周会议记录.docx"
OUTPUTS = [
    ROOT / "week7_meeting_minutes_fixed.docx",
    ROOT / "智能刷题平台第7周会议记录_修正版.docx",
]


def clear_document(document: Document) -> None:
    body = document._element.body
    for child in list(body):
        if child.tag.endswith("sectPr"):
            continue
        body.remove(child)


def add_paragraph(document: Document, text: str = "", style: str | None = None):
    style_names = {item.name for item in document.styles}
    paragraph = document.add_paragraph(style=style if style in style_names else None)
    if text:
        paragraph.add_run(text)
    return paragraph


def add_heading(document: Document, text: str, level: int) -> None:
    style_map = {1: "Heading 1", 2: "Heading 2", 3: "Heading 3", 4: "Heading 4"}
    add_paragraph(document, text, style_map.get(level))


def add_table(document: Document, headers: list[str], rows: list[list[str]]) -> None:
    table = document.add_table(rows=1, cols=len(headers))
    for index, header in enumerate(headers):
        table.rows[0].cells[index].text = header
    for row in rows:
        cells = table.add_row().cells
        for index, value in enumerate(row):
            cells[index].text = value


def build_document() -> Document:
    document = Document(TEMPLATE)
    clear_document(document)

    add_heading(document, "第7周会议记录", 1)
    add_paragraph(document, "项目名称：智能刷题与组卷平台", "Block Text")
    add_paragraph(document, "会议时间：2026 年 4 月 24 日（周五）", "Block Text")
    add_paragraph(document, "会议地点：项目组协作会议", "Block Text")
    add_paragraph(document, "记 录 人：张皓哲", "Block Text")
    add_paragraph(document, "参会人员：张皓哲、张胜寒、张伟、刘子靖、赵恒正", "Block Text")

    add_heading(document, "一、会议主题", 2)
    add_paragraph(
        document,
        "本次会议围绕“智能刷题与组卷平台”第 7 周迭代开展。结合《刷题平台说明文档》中既定的模块化单体架构与 8 周增量迭代计划，会议重点是盘点 2026 年 4 月 19 日至 2026 年 4 月 23 日期间前端、后端、数据库与测试工作的实际落地情况，梳理联调与构建阶段暴露的问题，并部署第 8 周的收口任务。",
        "First Paragraph",
    )
    add_paragraph(document, "核心议题包括：", "Body Text")
    for item in [
        "对照说明文档，确认学生端、管理端、练习、考试、成绩分析等模块的当前完成度；",
        "回顾本周新增功能是否形成“管理员组卷 / 学生考试 / 成绩回顾 / 刷题进度”主链路；",
        "整理测试与 Bug 反馈结果，重点聚焦前端构建失败和演示数据回退问题；",
        "明确第 8 周的修复、联调、验收与文档补齐安排。",
    ]:
        add_paragraph(document, item, "Compact")

    add_heading(document, "二、第 7 周开发进展盘点", 2)
    add_paragraph(
        document,
        "根据当前仓库结构、代码内容、最近一周提交记录与构建验证结果，项目当前已形成 quiz-platform（Spring Boot 多模块后端）、quiz-frontend（Vue3 + TypeScript 前端）和 quiz-data（题库、课程、用户初始化数据）三部分协同结构。说明文档中规划的 Auth、User、Course、Question、Practice、Exam、Analytics 等模块均已在仓库中落地，本周整体开发重点已从“基础页面与接口接入”进一步推进到“在线考试闭环成形、成绩链路补齐、联调收口”。",
        "First Paragraph",
    )

    add_heading(document, "1. 前端开发（张皓哲）—— 学生端与管理端界面推进明显", 3)
    add_paragraph(document, "张皓哲（组长 / 前端负责人）：", "First Paragraph")
    for item in [
        "学生端新增在线考试中心页面，支持查看已发布试卷、进入考试、查看提交状态并跳转成绩中心；",
        "学生端新增考试答题页，已实现倒计时、答题卡、题目标记、单选/多选/填空/简答题适配及交卷流程；",
        "学生端首页、默认布局、刷题相关界面完成一轮响应式优化，导航中已整合在线考试、错题本、我的成绩等入口；",
        "管理端试卷管理页新增“组卷质检报告”弹窗与导出能力，可展示试卷题量、总分、平均难度和难度分布；",
        "课程管理页、学生首页与练习页的文案、异常提示和信息展示继续优化，前端整体可演示性明显提升。",
    ]:
        add_paragraph(document, item, "Compact")

    add_heading(document, "2. 后端与数据库（张胜寒、张伟）—— 在线考试与数据层能力补齐", 3)
    add_paragraph(document, "张胜寒、张伟（后端 / 数据库）：", "First Paragraph")
    for item in [
        "考试模块完成学生可参加试卷列表、考试详情、交卷提交与结果落库逻辑，在线考试主流程已具备真实接口支撑；",
        "自动阅卷已支持单选、多选、判断、填空题自动判分，简答题先标记为待批改并进入成绩中心；",
        "成绩分析模块已兼容新旧成绩记录结构，支持个人成绩列表展示与试卷回顾数据合并；",
        "刷题模块增强当前题目状态跟踪、重复提交保护、顺序/随机模式校验、每日刷题计数刷新与错题本更新；",
        "课程管理模块将删除逻辑调整为软删除，并增加活动课程过滤，降低误删风险，便于数据库层面追踪课程状态；",
        "后端在本地执行 `mvn -DskipTests compile` 已通过，说明当前多模块后端结构可正常编译。",
    ]:
        add_paragraph(document, item, "Compact")

    add_heading(document, "3. 测试与 Bug 反馈（刘子靖、赵恒正）—— 联调验证持续推进", 3)
    add_paragraph(document, "刘子靖、赵恒正（测试 / Bug 反馈）：", "First Paragraph")
    for item in [
        "围绕在线考试、成绩查看、刷题进度、组卷质检报告与课程管理等流程持续开展功能联调与缺陷反馈；",
        "构建验证结果显示：后端编译通过，但前端 `npm run build` 当前仍因 `ExamManage.vue` 的 TypeScript 类型问题失败；",
        "学生端接口层仍保留 demo fallback 兜底逻辑，接口异常时会回退到演示数据，说明真实接口收口仍需继续推进；",
        "仓库中暂未见独立的自动化测试目录，本周测试工作仍以手工验证、构建检查和回归复测为主。",
    ]:
        add_paragraph(document, item, "Compact")

    add_heading(document, "三、第 7 周完成度汇总", 2)
    add_table(
        document,
        ["工作项", "优先级", "状态", "备注"],
        [
            ["学生端在线考试中心", "P0", "已完成", "试卷列表、状态展示和入口可用"],
            ["学生端考试答题与交卷", "P0", "已完成", "倒计时、答题卡、交卷流程已接入"],
            ["自动判分与成绩结果落库", "P0", "已完成", "客观题自动判分，简答题待批改"],
            ["成绩中心与试卷回顾", "P0", "已完成", "新旧成绩记录兼容展示"],
            ["刷题进度状态跟踪", "P0", "已完成", "增加当前题目校验与重复提交保护"],
            ["错题本与学习数据聚合", "P1", "已完成", "首页可聚合展示累计学习数据"],
            ["课程软删除", "P0", "已完成", "deleted / deletedAt 已接入"],
            ["管理端组卷质检报告", "P1", "基本完成", "界面与导出已做，类型收口待完成"],
            ["学生端 / 管理端响应式优化", "P1", "已完成", "布局移动端适配增强"],
            ["后端编译校验", "P0", "已完成", "Maven compile 通过"],
            ["前端生产构建校验", "P0", "未完成", "vue-tsc 在 ExamManage.vue 报错"],
            ["自动化测试建设", "P1", "未开始", "当前仍以手工测试为主"],
            ["学生端真实接口完全收口", "P1", "进行中", "仍保留 demo fallback 兜底"],
        ],
    )

    add_heading(document, "四、问题回顾与 Bug 反馈", 2)
    add_table(
        document,
        ["#", "问题描述", "原因分析", "处理结果"],
        [
            [
                "1",
                "管理端组卷质检报告功能已出界面，但前端构建失败",
                "质检报告页面在 `ExamDetail` 类型对象上直接附加 `averageDifficulty`、`difficultyDistribution` 等派生字段，同时存在可空值与未使用变量问题",
                "已定位为第 8 周优先修复项，需完成类型定义与构建收口",
            ],
            [
                "2",
                "学生端部分接口在失败时会回退到演示数据，可能掩盖真实接口问题",
                "`student.ts` 中仍保留 `requestWithFallback` 和本地 demo 题库、成绩、试卷数据，用于未完全联调场景兜底",
                "决定保留演示兜底用于本周联调，但阶段验收前必须收敛到真实接口",
            ],
            [
                "3",
                "自动化测试能力不足，质量验证仍依赖手工回归",
                "仓库当前未建立独立 `src/test` 测试目录，缺少针对考试、成绩和练习主链路的自动化校验",
                "已纳入第 8 周测试补齐事项，先完善核心链路用例与构建检查",
            ],
            [
                "4",
                "管理端质检报告导出方式仍偏临时方案",
                "当前通过前端 Blob 导出 HTML 兼容 `.doc` 文件，虽可用但规范性、兼容性和可维护性一般",
                "列为体验优化项，第 8 周视时间决定是否升级为更规范的导出方案",
            ],
        ],
    )

    add_heading(document, "五、经验教训与改进建议", 2)
    add_heading(document, "5.1 新功能开发必须同步完成类型定义与构建校验", 3)
    add_paragraph(
        document,
        "本周管理端质检报告功能在界面层面已经基本成形，但由于类型定义未同步更新，导致生产构建失败。该问题说明前端新增功能不能只停留在“页面能看”，必须同时完成接口类型、可空分支和本地构建校验。",
        "First Paragraph",
    )
    add_paragraph(
        document,
        "改进措施：后续所有前端功能在合并前必须至少完成一次 `vue-tsc` 或 `npm run build` 本地校验，确保“功能可见”与“工程可交付”同步达成。",
        "Block Text",
    )

    add_heading(document, "5.2 Demo 兜底逻辑适合过渡，不适合长期并存", 3)
    add_paragraph(
        document,
        "学生端当前保留演示数据回退机制，有助于在接口未完全联通时保证页面可展示，但也可能掩盖真实接口异常、字段不一致和边界问题。阶段验收前若不收敛，会影响团队对真实完成度的判断。",
        "First Paragraph",
    )
    add_paragraph(
        document,
        "改进措施：第 8 周要逐项确认学生端页面的真实接口覆盖率，对仍依赖 demo 数据的场景单独标记并安排清理。",
        "Block Text",
    )

    add_heading(document, "5.3 测试工作需要从“手工联调”逐步升级到“构建 + 回归 + 自动化”组合", 3)
    add_paragraph(
        document,
        "当前测试工作主要依赖手工联调与构建验证，能够支撑快速推进，但在功能面逐渐扩大的情况下，单纯手工验证已难以稳定覆盖在线考试、成绩回顾、刷题进度和管理端组卷等交叉流程。",
        "First Paragraph",
    )
    add_paragraph(
        document,
        "改进措施：第 8 周优先补齐核心链路的测试用例、构建检查和回归清单，逐步建立可复用的质量保障机制。",
        "Block Text",
    )

    add_heading(document, "六、第 8 周任务部署", 2)
    add_paragraph(
        document,
        "结合说明文档中的第 8 周“优化 + 交付收口”目标，以及当前代码仓库的真实开发状态，团队一致决定下周不以新增大功能为首要目标，而是优先完成前端构建修复、真实接口收口、联调回归、文档补齐与阶段演示准备。",
        "First Paragraph",
    )

    add_heading(document, "6.1 第 8 周核心目标", 3)
    for item in [
        "修复管理端质检报告页面类型问题，确保前端构建通过；",
        "完成在线考试、成绩中心、刷题进度、课程管理的全链路回归验证；",
        "收敛学生端 demo fallback 逻辑，明确真实接口覆盖范围；",
        "补齐测试用例、开发文档与会议材料，为阶段验收和最终展示做准备。",
    ]:
        add_paragraph(document, item, "Compact")

    add_heading(document, "6.2 成员任务分配", 3)
    add_table(
        document,
        ["成员", "角色", "任务项"],
        [
            ["张皓哲", "组长 / 前端", "继续负责前端界面收口，修复管理端质检报告类型问题，完善学生端考试、成绩、刷题页面细节与响应式表现，并统筹会议材料和演示页面准备"],
            ["张胜寒", "后端 / 数据库", "继续负责考试结果、成绩分析与数据库字段一致性检查，支撑成绩中心、试卷回顾和数据结构稳定性优化"],
            ["张伟", "后端 / 数据库", "继续负责刷题进度、课程管理、异常返回与接口联调稳定性处理，配合前端完成真实接口收口"],
            ["刘子靖", "测试 / Bug 反馈", "设计学生端在线考试、成绩中心、刷题流程回归用例，跟踪缺陷关闭情况并组织复测"],
            ["赵恒正", "测试 / Bug 反馈", "负责管理端试卷质检、课程管理及前端构建问题复测，整理缺陷台账和阶段验收结果"],
        ],
    )

    add_heading(document, "6.3 第 8 周日程排期", 3)
    add_table(
        document,
        ["日期", "阶段", "核心工作"],
        [
            ["2026/04/25 - 2026/04/26", "构建修复", "前端类型收口、管理端质检报告修复、接口字段对齐"],
            ["2026/04/27 - 2026/04/28", "联调回归", "在线考试、成绩中心、刷题与课程管理全链路联调"],
            ["2026/04/29", "缺陷收敛", "集中处理测试反馈问题，完成二次回归验证"],
            ["2026/04/30", "文档与验收准备", "完善说明文档、会议材料和阶段演示脚本，确认验收展示链路"],
        ],
    )

    add_heading(document, "6.4 阶段演示场景", 3)
    add_table(
        document,
        ["场景", "演示内容"],
        [
            ["场景 1", "管理员生成试卷 → 查看试卷详情 → 打开组卷质检报告 → 导出报告"],
            ["场景 2", "学生登录 → 进入在线考试中心 → 参加考试 → 倒计时交卷"],
            ["场景 3", "学生交卷后进入成绩中心 → 查看成绩记录 → 打开试卷回顾"],
            ["场景 4", "学生进入刷题页 → 作答后更新进度 → 错题自动写入错题本"],
            ["场景 5", "课程管理执行删除操作 → 软删除生效 → 前端列表仅展示有效课程"],
        ],
    )

    add_heading(document, "七、会议决策汇总", 2)
    for item in [
        "第 7 周确认项目已完成在线考试、成绩中心、刷题进度和课程软删除等关键代码落地，学生端功能从“可演示”进入“可联调”阶段。",
        "管理端组卷质检报告功能保留并继续优化，但必须先修复 `ExamManage.vue` 类型问题，前端构建通过后方可进入阶段验收。",
        "第 8 周不以新增大功能为首要目标，优先处理 build 通过、demo fallback 收敛、回归测试和文档补齐。",
        "张皓哲继续统筹项目与前端收口；张胜寒、张伟负责后端稳定性和数据一致性；刘子靖、赵恒正负责测试回归与 Bug 闭环。",
        "阶段验收前必须至少完成一次完整的“管理员组卷 → 学生参加考试 → 成绩回顾 → 刷题复盘”的端到端演示。",
    ]:
        add_paragraph(document, item, "Compact")

    add_heading(document, "八、下次会议安排", 2)
    add_paragraph(document, "会议时间：2026 年 4 月 30 日（周四）", "Block Text")
    add_paragraph(document, "会议地点：项目组协作会议", "Block Text")
    add_paragraph(document, "核心议题：", "First Paragraph")
    for item in [
        "确认管理端质检报告类型问题修复结果与前端构建通过情况；",
        "演示学生端在线考试、成绩回顾、刷题与错题本全链路；",
        "演示课程软删除、试卷管理和组卷质检的收口结果；",
        "汇总测试回归与剩余缺陷，决定是否进入阶段验收与文档交付。",
    ]:
        add_paragraph(document, item, "Compact")

    return document


def main() -> None:
    document = build_document()
    for output in OUTPUTS:
        document.save(output)
        print(output.name)


if __name__ == "__main__":
    main()
