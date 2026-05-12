from pathlib import Path

from docx import Document
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.text.paragraph import Paragraph
from docx.shared import Pt


DOC_PATH = Path(r"D:\web\my_pro\learnmore\结课报告\张皓哲_软件项目管理实践报告_更新版.docx")


def set_font(run, name="宋体", size=10.5, bold=False):
    run.font.name = name
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    run.font.size = Pt(size)
    run.bold = bold


def insert_after(paragraph, text="", style=None):
    new_p = OxmlElement("w:p")
    paragraph._p.addnext(new_p)
    new_para = Paragraph(new_p, paragraph._parent)
    if style:
        new_para.style = style
    if text:
        run = new_para.add_run(text)
        set_font(run)
    return new_para


def remove_range(paragraphs):
    for p in paragraphs:
        p._element.getparent().remove(p._element)


def find_text(paragraphs, target):
    for idx, p in enumerate(paragraphs):
        if p.text.strip() == target:
            return idx
    raise ValueError(f"Paragraph not found: {target}")


def rewrite():
    doc = Document(str(DOC_PATH))
    paragraphs = doc.paragraphs

    start = find_text(paragraphs, "4.2 核心技术开发工作")
    end = find_text(paragraphs, "4.3 版本控制与代码管理")

    remove_range(paragraphs[start + 1:end])

    anchor = paragraphs[start]
    current = anchor

    current = insert_after(
        current,
        "前端侧在第1到第8周持续推进，我主要围绕“基础架构—业务页面—考试链路—分析收口”四个阶段展开。结合《刷题平台说明文档》对前端架构、关键页面流程和 RBAC 的要求，工作的重点不是简单堆叠页面，而是把学生端、管理端和考试端按统一路由、统一状态和统一接口约定串起来。",
    )

    current = insert_after(current, "4.2.1 第1-2周：前端骨架与鉴权", style="Heading 3")
    current = insert_after(
        current,
        "第1至第2周，我先完成了 Vue 3 / Vite / TypeScript / Pinia / Vue Router / Element Plus 的前端基线搭建，并把登录注册、请求封装、Token 自动刷新、路由守卫和默认布局补齐，使项目具备了最基础的前后端联调入口。对应的变动主要集中在 `src/stores/auth.ts`、`src/utils/request.ts`、`src/router/index.ts`、`src/layouts/DefaultLayout.vue`、`src/layouts/AdminLayout.vue`、`src/layouts/ExamLayout.vue` 等文件，同时也为后续学生端与管理端页面奠定了统一规范。",
    )
    current = insert_after(
        current,
        "这一阶段的作用并不只是“把项目跑起来”，而是把前端的角色分层、页面守卫和接口请求模型先稳定下来。后续无论是学生端刷题、考试页面，还是管理端题库与分析页面，基本都沿着这一套前端骨架持续扩展。",
    )

    current = insert_after(current, "4.2.2 第3-4周：管理端与刷题主流程", style="Heading 3")
    current = insert_after(
        current,
        "第3周开始，前端重心转向管理端页面和题库维护入口，逐步补齐课程管理、题库管理、用户管理和试卷管理页面，使后端的课程、题目、用户接口真正落到可操作的管理界面上。结合仓库变动，`9790ce5` 这一阶段把管理端骨架进一步固定下来，而 `5fd6ed5` 则完成了管理员题库管理与相关页面联动，为题库维护、题目导入和组卷基础提供了入口。",
    )
    current = insert_after(
        current,
        "第4周开始，学生端的刷题主页面逐步成形，包括刷题页、错题本和进度展示。`e62d7f0` 与 `0056e44` 两次提交分别围绕学生端练习结果提交规范化、课程查询逻辑优化以及当前题状态跟踪做了联调，保证了“取题—作答—解析—继续下一题”的主流程不会出现错位提交或状态漂移。",
    )

    current = insert_after(current, "4.2.3 第5-6周：考试链路与成绩回顾", style="Heading 3")
    current = insert_after(
        current,
        "第5周到第6周，我继续把考试链路、成绩中心和回顾页面补完整。`9333ba8` 对考试与成绩模块进行了重构，前端侧对应完成了考试中心、考试页面、答题导航、倒计时、交卷确认、成绩列表和试卷回顾等页面；`QuizFrontend/src/views/student/ExamView.vue` 通过专用布局与倒计时组件，将考试界面与普通学习界面分离，保证了全屏作答、题号导航和交卷流程的完整性。",
    )
    current = insert_after(
        current,
        "这一阶段的关键不是单纯新增页面，而是把“可参加考试—在线答题—提交试卷—查看成绩—回看试卷”串成闭环。`MyScores.vue`、`ExamReview.vue` 以及相关 API 封装共同把成绩记录、答题结果和回顾展示连接起来，使学生端不再只是练习页面，而是真正具备考试后复盘能力。",
    )

    current = insert_after(current, "4.2.4 第7-8周：分析、排行榜与交付收口", style="Heading 3")
    current = insert_after(
        current,
        "第7至第8周，我重点做的是前端体验收口和交付稳定性：学生首页补入学习状态、快捷挑战、排行榜和趋势回放，管理端分析页补入更清晰的指标与讲评视图，同时对响应式布局、页面间跳转、Docker 与一键启动说明做了最后一轮修正。`45d9676`、`fa3f42a`、`6f1f24c` 这些提交把排行榜 API、评分增强、黑盒测试报告、学生仪表板状态反馈以及部署文档收口同步推进，使前端部分真正具备了从演示到验收的完整闭环。",
    )
    current = insert_after(
        current,
        "如果结合工作树和变动代码来看，前端的实际推进并不只是页面数量增长，而是从一开始就围绕统一的接口契约、统一的角色路由和统一的页面交互模型逐步成型：登录态由 `auth` store 统一维护，请求由 Axios 拦截器统一加 Token，学生端与管理端由不同 layout 隔离，考试页由专用布局承载，学生首页与分析页则通过状态卡、趋势图和排行榜增强学习反馈。这些实现与《刷题平台说明文档》中对前端架构、关键页面交互流程和权限控制的设计要求基本一致。",
    )

    try:
        doc.save(str(DOC_PATH))
        print(DOC_PATH)
    except PermissionError:
        fallback = DOC_PATH.with_name("张皓哲_软件项目管理实践报告_更新版2.docx")
        doc.save(str(fallback))
        print(fallback)


if __name__ == "__main__":
    rewrite()
