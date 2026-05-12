from docx import Document
from docx.shared import Pt, Cm
from docx.enum.text import WD_PARAGRAPH_ALIGNMENT
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_CELL_VERTICAL_ALIGNMENT
from docx.oxml.ns import qn


OUTPUT_PATH = r"D:\web\my_pro\learnmore\quiz-frontend\gugugaga\DEVOPS了解.docx"


def style_run(run, east_asia="宋体", latin="Times New Roman", size=11, bold=None):
    run.font.name = latin
    run._element.rPr.rFonts.set(qn("w:eastAsia"), east_asia)
    run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold


def add_paragraph(doc, text="", align=None, first_line_cm=None, before=0, after=6):
    p = doc.add_paragraph()
    if align is not None:
        p.alignment = align
    if first_line_cm is not None:
        p.paragraph_format.first_line_indent = Cm(first_line_cm)
    if before:
        p.paragraph_format.space_before = Pt(before)
    if after is not None:
        p.paragraph_format.space_after = Pt(after)
    if text:
        r = p.add_run(text)
        style_run(r)
    return p


def add_heading(doc, text, level=1):
    p = doc.add_paragraph()
    if level == 1:
        r = p.add_run(text)
        style_run(r, east_asia="微软雅黑", latin="Arial", size=16, bold=True)
        p.paragraph_format.space_before = Pt(12)
        p.paragraph_format.space_after = Pt(6)
    elif level == 2:
        r = p.add_run(text)
        style_run(r, east_asia="微软雅黑", latin="Arial", size=13.5, bold=True)
        p.paragraph_format.space_before = Pt(8)
        p.paragraph_format.space_after = Pt(4)
    else:
        r = p.add_run(text)
        style_run(r, east_asia="微软雅黑", latin="Arial", size=12, bold=True)
        p.paragraph_format.space_before = Pt(6)
        p.paragraph_format.space_after = Pt(2)
    return p


def set_cell(cell, text, bold=False, size=10.5):
    cell.text = ""
    p = cell.paragraphs[0]
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.space_before = Pt(0)
    r = p.add_run(text)
    style_run(r, size=size, bold=bold)
    cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER


def build_document():
    doc = Document()
    section = doc.sections[0]
    section.top_margin = Cm(2.2)
    section.bottom_margin = Cm(2.2)
    section.left_margin = Cm(2.4)
    section.right_margin = Cm(2.4)

    p = doc.add_paragraph()
    p.alignment = WD_PARAGRAPH_ALIGNMENT.CENTER
    r = p.add_run("DEVOPS了解")
    style_run(r, east_asia="微软雅黑", latin="Arial", size=20, bold=True)
    p.paragraph_format.space_after = Pt(8)

    p = doc.add_paragraph()
    p.alignment = WD_PARAGRAPH_ALIGNMENT.CENTER
    r = p.add_run("面向学生的系统化学习文档")
    style_run(r, east_asia="微软雅黑", latin="Arial", size=11)
    p.paragraph_format.space_after = Pt(2)

    p = doc.add_paragraph()
    p.alignment = WD_PARAGRAPH_ALIGNMENT.CENTER
    r = p.add_run("生成日期：2026-04-12")
    style_run(r, size=10.5)
    p.paragraph_format.space_after = Pt(14)

    add_paragraph(
        doc,
        "DevOps 不是单一工具，而是一种把开发（Development）与运维（Operations）通过文化、流程、自动化和度量联结起来的工作方式。它关注的不只是“把代码写出来”，而是如何持续、稳定、安全地把价值交付给用户，并把生产环境中的真实反馈快速带回下一轮改进。",
        first_line_cm=0.74,
    )
    add_paragraph(
        doc,
        "行业里常把 DevOps 画成一个闭环。结合 Atlassian 的 Discover/Plan/Build/Test/Deploy/Operate/Observe/Feedback 思路，本文为了便于学习，把你关心的“编码”从通用模型中单独拆出来讲解，因此正文采用“计划、编码、构建、测试、部署、运维、监控”七个核心阶段来说明它们的作用和关联。",
        first_line_cm=0.74,
    )

    add_heading(doc, "一、DevOps 生命周期详解", level=1)
    add_paragraph(
        doc,
        "DevOps 生命周期不是线性的接力赛，而是一个持续循环的系统。前一阶段的输出会成为后一阶段的输入；后一阶段发现的问题，又会反过来修正前一阶段的决策。真正成熟的团队，不是把某一个阶段做得特别“快”，而是让所有阶段的数据、责任和反馈连成闭环。",
        first_line_cm=0.74,
    )

    summary = doc.add_table(rows=1, cols=4)
    summary.alignment = WD_TABLE_ALIGNMENT.CENTER
    summary.style = "Table Grid"
    headers = ["阶段", "关键活动", "为什么重要", "与其他阶段的关系"]
    for i, h in enumerate(headers):
        set_cell(summary.rows[0].cells[i], h, bold=True)
    rows = [
        (
            "计划",
            "明确业务目标、验收标准、风险、SLO/SLA、发布与回滚思路",
            "决定团队是不是在做正确的事，而不是只把事情做完",
            "为编码、测试、部署、运维和监控预先定义边界与目标",
        ),
        (
            "编码",
            "实现业务逻辑、配置即代码、代码评审、小步提交、分支管理",
            "保证变更可追溯、可审查、可回滚",
            "把计划转成可构建输入，并为测试与部署打下基础",
        ),
        (
            "构建",
            "编译、依赖解析、打包、制品管理、容器镜像、CI 流水线",
            "形成一致、可重复的交付物，减少“我这能跑”问题",
            "构建质量直接影响测试稳定性和部署一致性",
        ),
        (
            "测试",
            "单元、集成、契约、安全、性能与回归测试，设置质量门禁",
            "尽早发现缺陷，降低生产事故概率",
            "测试结果会回流到编码与计划，阻止高风险制品继续前进",
        ),
        (
            "部署",
            "持续交付/持续部署、蓝绿、金丝雀、特性开关、回滚",
            "把价值安全送到用户手里",
            "连接开发环境与生产环境，是质量与速度的平衡点",
        ),
        (
            "运维",
            "容量、配置、备份、故障响应、值班、变更管理、运行优化",
            "保证系统长期稳定、可恢复、成本可控",
            "真实生产行为会反向影响架构、发布策略和开发重点",
        ),
        (
            "监控",
            "指标、日志、链路追踪、告警、用户体验监测、根因分析",
            "让团队看到系统与用户体验的真实状态",
            "监控和用户反馈回到计划阶段，构成持续改进闭环",
        ),
    ]
    for row in rows:
        cells = summary.add_row().cells
        for i, text in enumerate(row):
            set_cell(cells[i], text)

    details = [
        (
            "1. 计划（Plan）",
            "计划阶段的任务不是简单排需求，而是把“为什么做、做成什么样、出了问题怎么办”提前想清楚。团队通常会在这个阶段对齐业务目标、用户故事、验收标准、性能与安全要求、可用性目标、上线窗口以及回滚策略。",
            [
                "• 重要性：如果计划阶段只写功能，不设计验收条件、监控指标和回滚思路，后面就很容易出现“功能做完了，但无法安全上线”的情况。",
                "• 与后续阶段的关系：计划为编码提供边界，为测试提供验收标准，也为部署、运维和监控埋下设计点，例如是否需要特性开关、是否要增加埋点和告警阈值。",
                "• 常见产出：需求拆分、优先级排序、架构决策记录（ADR）、风险清单、Definition of Done、SLO/SLI 草案。",
            ],
        ),
        (
            "2. 编码（Code）",
            "编码阶段是把需求和设计转成可执行变更的过程，但在 DevOps 里，编码不只指业务代码，还包括基础设施即代码（IaC）、流水线配置、监控规则、测试脚本和部署清单。成熟团队强调小步提交、频繁合并、代码评审和统一规范。",
            [
                "• 重要性：编码阶段决定变更是否可读、可审、可追溯。小批量改动比大批量改动更容易测试、定位和回滚。",
                "• 与前后阶段的关系：编码把计划变成具体实现；代码质量会直接影响构建成功率、测试覆盖率和部署风险。",
                "• 典型实践：Git 分支策略、Pull Request、Pair Programming、静态代码检查、提交规范、配置与脚本版本化管理。",
            ],
        ),
        (
            "3. 构建（Build）",
            "构建阶段的核心是把代码和配置转成标准化、可重复的可交付制品，例如二进制包、前端产物、Docker 镜像或 Helm Chart。通常由持续集成（CI）流水线自动完成，包括依赖下载、编译、打包、镜像生成和制品入库。",
            [
                "• 重要性：构建让“源代码”变成“可部署制品”，并保证同一份输入能得到相同输出，从而减少环境差异带来的不确定性。",
                "• 与前后阶段的关系：构建是测试与部署的共同入口。没有稳定的构建，就谈不上可信的测试，也谈不上可靠的部署。",
                "• 典型风险：依赖漂移、构建脚本不一致、构建环境与运行环境不匹配、流水线不可复现。",
            ],
        ),
        (
            "4. 测试（Test）",
            "测试阶段不是“开发写完后再补一轮检查”，而是持续地验证变更是否正确、是否安全、是否满足非功能需求。DevOps 倾向于把测试自动化并前移，包括单元测试、集成测试、接口契约测试、安全扫描、性能测试和回归测试。",
            [
                "• 重要性：测试是质量门禁。越早发现缺陷，修复成本越低；越晚发现，越可能演化成线上事故。",
                "• 与前后阶段的关系：测试验证构建产物，阻止高风险版本进入部署阶段；测试结果也会反馈给编码和计划，例如补充场景、重写模块或修正验收标准。",
                "• 典型实践：CI 中自动跑测试、质量阈值、Mock/Stub、测试数据管理、Shift-left（左移测试）与必要的 Shift-right（线上验证）。",
            ],
        ),
        (
            "5. 部署（Deploy）",
            "部署阶段负责把通过验证的制品发布到目标环境。今天的部署强调自动化、可回滚和渐进式发布，而不是“手工把包传到服务器上”。常见方法包括蓝绿部署、金丝雀发布、滚动更新和特性开关。",
            [
                "• 重要性：部署是业务价值真正抵达用户的关口，也是技术风险最容易变成业务风险的节点。",
                "• 与前后阶段的关系：部署承接测试结果，把已验证制品推向生产；部署后的运行数据又会立刻反馈到运维与监控。",
                "• 典型实践：自动审批流、环境一致性、数据库变更管理、发布说明、回滚脚本、灰度比例控制。",
            ],
        ),
        (
            "6. 运维（Operate）",
            "运维阶段关注系统在真实环境中的持续运行，包括资源配置、容量管理、故障处理、备份恢复、成本优化、日常巡检和值班响应。在 DevOps 中，运维不再是“开发交付后再甩给别人”，而是全生命周期共同责任的一部分。",
            [
                "• 重要性：软件的价值不是“上线那一刻”产生，而是在稳定运行、可持续服务用户的整个期间持续产生。",
                "• 与前后阶段的关系：运维把部署后的系统维持在健康状态；运维中暴露出的脆弱点会推动团队改进架构、补充自动化和调整发布节奏。",
                "• 典型实践：值班制度、Runbook、故障演练、容量规划、备份演练、变更冻结窗口、无责复盘（blameless postmortem）。",
            ],
        ),
        (
            "7. 监控（Monitor / Observe）",
            "监控阶段负责采集并解释系统与用户行为信号，包括指标（Metrics）、日志（Logs）、链路追踪（Traces）、真实用户监测（RUM）、告警和仪表盘。更进一步的“可观测性”强调不仅看到问题，还能理解问题为什么发生。",
            [
                "• 重要性：没有监控，团队就无法知道系统是否变慢、是否报错、是否影响用户；也就无法实现真正的数据驱动改进。",
                "• 与前后阶段的关系：监控结果会直接影响下一轮计划，比如发现登录接口错误率升高，就可能把“修复认证链路”提升为高优先级事项。",
                "• 典型实践：围绕用户旅程设计指标、基于 SLI/SLO 告警、日志关联链路、根因分析、事后复盘把结论沉淀回需求和流程。",
            ],
        ),
    ]
    for title, intro, bullets in details:
        add_heading(doc, title, level=2)
        add_paragraph(doc, intro, first_line_cm=0.74)
        for bullet in bullets:
            add_paragraph(doc, bullet, after=2)

    add_heading(doc, "生命周期如何相互关联", level=2)
    add_paragraph(
        doc,
        "如果只把生命周期看成顺序，会误以为“上一个阶段做完，责任就结束了”。但在 DevOps 中，每个阶段都要为后续阶段负责。例如，计划阶段要考虑可监控性，编码阶段要考虑可测试性和可部署性，部署阶段要考虑回滚与告警，运维阶段要把真实故障模式回灌到编码与架构中。",
        first_line_cm=0.74,
    )
    add_paragraph(
        doc,
        "因此，DevOps 的本质不只是自动化，而是缩短从“发现问题”到“修复问题”再到“验证改进”的整个反馈周期。谁能把这个周期缩短，谁就更容易实现更快的交付速度、更稳定的质量以及更高的业务响应能力。",
        first_line_cm=0.74,
    )

    add_heading(doc, "二、软技能在 DevOps 实践中的作用", level=1)
    add_paragraph(
        doc,
        "很多初学者容易把 DevOps 理解成一套 CI/CD 工具链，但如果没有团队合作、沟通和敏捷方法，自动化只会更快地传播错误。DevOps 之所以被称为“文化、流程、工具”三位一体，是因为它要求跨职能团队围绕同一产品目标工作，并用高频反馈来减少信息损耗。",
        first_line_cm=0.74,
    )
    add_paragraph(
        doc,
        "从软技能角度看，团队合作解决“谁来一起负责”，沟通解决“信息是否被正确理解”，敏捷开发解决“如何以小步快跑、持续反馈的节奏推进”。这三者在每个生命周期阶段都发挥作用。",
        first_line_cm=0.74,
    )

    soft = doc.add_table(rows=1, cols=4)
    soft.alignment = WD_TABLE_ALIGNMENT.CENTER
    soft.style = "Table Grid"
    soft_headers = ["阶段", "协作与沟通的作用", "敏捷实践体现", "示例"]
    for i, h in enumerate(soft_headers):
        set_cell(soft.rows[0].cells[i], h, bold=True)
    soft_rows = [
        (
            "计划",
            "产品、开发、测试、运维、安全一起拆解需求和风险，避免目标不一致。",
            "通过 Backlog Refinement、Sprint Planning、DoR/DoD 明确小步交付范围。",
            "在线刷题平台新增“每日推荐题单”时，同时定义性能目标、埋点、告警阈值和上线窗口。",
        ),
        (
            "编码",
            "开发之间通过代码评审、结对编程和异步文档同步上下文。",
            "采用小批量提交、每日站会暴露阻塞，及时调整任务分工。",
            "前端与后端提前沟通接口字段和错误码，减少联调返工。",
        ),
        (
            "构建",
            "当流水线失败时，团队共享责任，而不是互相甩锅。",
            "把构建问题当作可视化工作项持续改进，减少重复故障。",
            "CI 构建因依赖版本漂移失败后，开发和平台工程师一起修复锁定策略。",
        ),
        (
            "测试",
            "开发、测试、运维共同讨论“什么叫通过”，避免只看功能不看运行性。",
            "测试左移，把验收标准前置到需求和编码阶段。",
            "在编写功能前先约定契约测试，避免上线后接口不兼容。",
        ),
        (
            "部署",
            "发布前需要清晰沟通版本内容、灰度策略、回滚条件和责任人。",
            "通过特性开关和增量发布实现“先小范围验证，再逐步放量”。",
            "团队先放量给 10% 用户，若错误率超阈值立即回滚并在群组同步。",
        ),
        (
            "运维",
            "值班协作、故障指挥、无责复盘决定了团队面对事故时的效率与氛围。",
            "把每次故障都转成下一轮迭代中的可执行改进项。",
            "夜间告警触发后，开发、运维和测试根据 Runbook 分工处置并补齐自动化。",
        ),
        (
            "监控",
            "共享仪表盘和统一指标口径，使团队对“系统是否健康”形成共同语言。",
            "在 Sprint Review 和 Retrospective 中使用真实数据驱动决策。",
            "通过错误率、延迟和用户留存数据判断新功能是否真的创造价值。",
        ),
    ]
    for row in soft_rows:
        cells = soft.add_row().cells
        for i, text in enumerate(row):
            set_cell(cells[i], text)

    add_heading(doc, "一个贯穿全生命周期的小案例", level=2)
    case_items = [
        "• 计划：某学习平台准备上线“错题自动归档与提醒”功能。产品经理提出目标，开发补充技术边界，运维提出消息服务容量风险，测试要求补充验收标准。",
        "• 编码：前后端约定接口契约，开发通过 Pull Request 评审代码，同时把消息队列和告警规则也纳入版本控制。",
        "• 构建：CI 自动打包前端产物和后端镜像。如果流水线失败，团队在协作群中同步原因并快速修复，而不是等到联调时才发现。",
        "• 测试：除功能测试外，还增加重复消息、消息延迟和高并发场景验证，确保系统不仅“能用”，也“扛得住”。",
        "• 部署：先对少量学生用户灰度发布，并设定回滚阈值，例如 5 分钟内失败率超过某值就停止放量。",
        "• 运维：上线首日安排值班，准备 Runbook，明确谁看日志、谁看队列、谁负责业务沟通。",
        "• 监控：团队监控消息成功率、到达延迟、点击率和投诉量，再把这些数据带回下一轮计划，决定是否优化推荐逻辑。",
    ]
    for item in case_items:
        add_paragraph(doc, item, after=2)

    add_heading(doc, "三、DevOps 的未来发展趋势：Agent 与 LLM 的影响", level=1)
    add_paragraph(
        doc,
        "这一部分涉及 2025 年前后的产品动态与研究观察。下面的判断并不是简单复述某一篇材料，而是基于多份官方资料做出的归纳：未来的 DevOps 会从“自动化流水线”进一步演化为“带有上下文理解能力的智能交付系统”。",
        first_line_cm=0.74,
    )

    trend_sections = [
        (
            "1. 从 AI 助手走向 Agent 化交付",
            "传统 AI 更像“副驾驶”，主要做代码补全、问答和局部重构；新一代 Agent 则开始承担更完整的任务单元。GitHub 官方文档显示，Copilot cloud agent 已经能够研究代码仓库、生成实施计划、修复缺陷、提升测试覆盖率，并在 GitHub Actions 支持的临时环境中修改代码、执行测试和创建 Pull Request。这意味着 AI 正在从“帮你写一段代码”发展为“帮你完成一段交付流程”。",
            [
                "• 对生命周期的影响：计划、编码、构建、测试和 PR 提交流程会越来越紧密地被 Agent 串起来。",
                "• 实例：把一个标注清晰的 issue 分配给 Agent，让它完成初步实现、补测试、开 PR，再由工程师审查和合并。",
                "• 启示：未来团队更需要定义清晰任务边界、验证规则和审查标准，而不是把所有细节都手工完成。",
            ],
        ),
        (
            "2. AIOps 与智能化根因分析会进入运维和监控主流程",
            "2025 年 6 月 24 日，AWS 宣布 Amazon CloudWatch investigations 正式可用。官方描述它会使用 AI agent 分析异常、关联信号、提出根因假设并给出修复建议，以缩短 MTTR。Google Cloud 也在 2025 年 8 月 22 日推出了 Gemini Cloud Assist investigations 的根因分析能力，用于在复杂云环境中辅助诊断问题。可以看到，AI 不再只出现在“写代码”阶段，而是开始深入监控、排障和事故响应。",
            [
                "• 对生命周期的影响：监控和运维阶段将从“人盯仪表盘”逐渐转向“AI 协助聚合上下文，人来决策关键动作”。",
                "• 实例：告警触发后，系统自动拉取相关指标、日志、链路和最近部署记录，生成故障假设并推荐 Runbook。",
                "• 启示：可观测性数据质量会变得更重要，因为没有高质量日志、指标和链路，AI 也难以做出可靠判断。",
            ],
        ),
        (
            "3. 会话式 DevOps 与自助式平台工程会加速普及",
            "2025 年 9 月 10 日，Google Cloud 发布 Gemini CLI 新扩展，支持在命令行中直接进行安全分析（/security:analyze）与部署（/deploy）。这说明未来很多 DevOps 操作会从“查文档、写脚本、拼命令”转向“通过自然语言驱动平台能力”。Google Cloud 的 Gemini Cloud Assist 还强调可用自然语言生成架构图与应用模板，并可导出为 Terraform。",
            [
                "• 对生命周期的影响：计划、部署和平台自助交付的门槛会降低，更多团队成员可以直接借助平台完成标准化操作。",
                "• 实例：开发者在终端中请求部署应用、执行安全扫描或生成基础设施模板，而不必从零编写所有脚本。",
                "• 启示：平台工程团队的重要性会上升，因为平台需要把权限、模板、策略和审计能力封装成可被 AI 安全调用的服务。",
            ],
        ),
        (
            "4. Human in the Loop、权限治理与审计能力会成为硬约束",
            "Agent 越能跨越多个阶段执行任务，治理问题就越重要。官方文档已经体现了这种趋势。例如 GitHub 强调 Agent 的工作过程可在提交和日志中透明呈现；Google Cloud Assist investigations 文档则明确写到，调查过程使用的 OAuth 令牌权限受限于发起者本身，而且调查不会修改数据。未来的主流模式不会是“完全无人值守”，而是“AI 负责收集、分析和建议，人负责授权、审核和最终决策”。",
            [
                "• 对生命周期的影响：从编码到运维，分支保护、最小权限、审批流、审计日志、策略即代码会更深地嵌入流水线。",
                "• 实例：AI 可以准备部署计划和回滚建议，但生产发布仍需通过策略检查和人工批准。",
                "• 启示：真正成熟的团队，竞争力不只是会不会用 Agent，而是有没有能力给 Agent 设定边界。",
            ],
        ),
        (
            "5. AI 的价值衡量会从“个人效率”转向“系统效率”",
            "DORA 在 2025 年提出 AI Capabilities Model，并强调一个重要结论：AI 是放大器。接近 90% 的开发者已在日常工作中使用 AI，但真正决定收益的，往往不是“买了哪个工具”，而是组织是否具备清晰的 AI 立场、健康的数据生态、可被 AI 使用的内部知识、强版本控制习惯、小批量工作方式、用户中心视角和高质量内部平台。",
            [
                "• 对生命周期的影响：未来团队会更关注端到端交付时间、变更失败率、恢复时间、用户价值和合规性，而不是单独统计“生成了多少代码”。",
                "• 实例：即使同样使用 LLM，拥有统一平台、可回滚机制和高质量文档的团队，往往比工具更先进但流程混乱的团队取得更好结果。",
                "• 启示：DevOps 的未来不是“AI 取代 DevOps”，而是“AI 放大 DevOps 的基本功”。",
            ],
        ),
    ]
    for title, intro, bullets in trend_sections:
        add_heading(doc, title, level=2)
        add_paragraph(doc, intro, first_line_cm=0.74)
        for bullet in bullets:
            add_paragraph(doc, bullet, after=2)

    add_heading(doc, "四、总结", level=1)
    add_paragraph(
        doc,
        "从学习角度看，可以把 DevOps 理解为“三条线并行”：一条是技术线，掌握 Git、CI/CD、容器、云平台和可观测性；一条是流程线，理解计划、编码、构建、测试、部署、运维、监控如何形成闭环；还有一条是协作线，学会在跨角色团队中清晰沟通、快速反馈和持续改进。",
        first_line_cm=0.74,
    )
    add_paragraph(
        doc,
        "面向未来，Agent 与 LLM 会显著改变 DevOps 的工作方式，但它们真正带来的提升，建立在清晰流程、可靠平台、高质量数据和良好团队协作之上。对于学生来说，最值得培养的能力不是只会使用某个工具，而是具备“系统思维 + 工程实践 + 协作表达”的综合能力。",
        first_line_cm=0.74,
    )

    add_heading(doc, "参考资料（官方资料与研究）", level=1)
    refs = [
        "1. Atlassian DevOps Overview: https://www.atlassian.com/en/devops",
        "2. Atlassian DevOps Principles: https://www.atlassian.com/devops/what-is-devops",
        "3. GitHub Docs, About GitHub Copilot cloud agent: https://docs.github.com/en/copilot/concepts/agents/cloud-agent/about-cloud-agent",
        "4. AWS, CloudWatch investigations GA, 2025-06-24: https://aws.amazon.com/about-aws/whats-new/2025/06/ga-accelerate-troubleshooting-amazon-cloudwatch-investigations/",
        "5. AWS Docs, CloudWatch investigations: https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/Investigations.html",
        "6. Google Cloud Blog, Gemini Cloud Assist investigations, 2025-08-22: https://cloud.google.com/blog/products/management-tools/gemini-cloud-assist-investigations-performs-root-cause-analysis",
        "7. Google Cloud Docs, Cloud Assist investigations: https://cloud.google.com/gemini/docs/cloud-assist/investigations",
        "8. Google Cloud Blog, Gemini CLI extensions, 2025-09-10: https://cloud.google.com/blog/products/ai-machine-learning/automate-app-deployment-and-security-analysis-with-new-gemini-cli-extensions",
        "9. Google Cloud, Gemini Cloud Assist product page: https://cloud.google.com/products/gemini/cloud-assist",
        "10. DORA / Google Cloud, AI Capabilities Model, 2025: https://cloud.google.com/blog/products/ai-machine-learning/introducing-doras-inaugural-ai-capabilities-model/",
    ]
    for ref in refs:
        add_paragraph(doc, ref, after=2)

    return doc


if __name__ == "__main__":
    document = build_document()
    document.save(OUTPUT_PATH)
    print(OUTPUT_PATH)
