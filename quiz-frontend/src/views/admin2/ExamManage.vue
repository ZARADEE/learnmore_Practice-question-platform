<template>
  <div class="page">
    <el-card shadow="never">
      <el-row :gutter="16" align="middle">
        <el-col :span="8">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索试卷名称"
            clearable
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-col>
        <el-col :span="16">
          <el-space>
            <el-button type="primary" @click="handleSearch">搜索</el-button>
            <el-button @click="resetSearch">重置</el-button>
            <el-button type="success" @click="smartDialogVisible = true">智能组卷</el-button>
            <el-button type="primary" @click="handleCreate">手动创建</el-button>
          </el-space>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never">
      <template #header>试卷列表</template>
      <el-table :data="tableData" v-loading="loading" border stripe>
        <el-table-column prop="name" label="试卷名称" min-width="180" />
        <el-table-column prop="courseName" label="题库分类" width="160" />
        <el-table-column prop="totalScore" label="总分" width="90" />
        <el-table-column prop="duration" label="时长(分钟)" width="120" />
        <el-table-column prop="questionCount" label="题目数" width="90" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status)">{{ getStatusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-space>
              <el-button v-if="row.status === 'DRAFT'" type="success" link @click="handlePublish(row)">
                发布
              </el-button>
              <el-button type="info" link @click="handleView(row)">查看</el-button>
              <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
              <el-button type="warning" link @click="handleQualityReport(row)">质检报告</el-button>
              <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑试卷' : '新建试卷'" width="820px">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-form-item label="试卷名称" prop="name">
          <el-input v-model="formData.name" />
        </el-form-item>
        <el-form-item label="题库分类" prop="courseId">
          <el-select v-model="formData.courseId" placeholder="选择题库分类" style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="考试时长" prop="duration">
          <el-input-number v-model="formData.duration" :min="1" :max="180" />
        </el-form-item>
        <el-form-item label="试卷结构">
          <div class="section-panel">
            <div v-for="section in sections" :key="section.type" class="section-row">
              <span class="section-label">{{ section.label }}</span>
              <el-input-number v-model="section.count" :min="0" :max="100" />
              <span class="section-score">每题 {{ section.scorePerQuestion }} 分</span>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="smartDialogVisible" title="智能组卷" width="720px">
      <el-form ref="smartFormRef" :model="smartFormData" :rules="smartFormRules" label-width="110px">
        <el-form-item label="试卷名称" prop="name">
          <el-input v-model="smartFormData.name" />
        </el-form-item>
        <el-form-item label="题库分类" prop="courseId">
          <el-select v-model="smartFormData.courseId" style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题目总数" prop="totalQuestions">
          <el-input-number v-model="smartFormData.totalQuestions" :min="1" :max="200" />
        </el-form-item>
        <el-form-item label="总分" prop="totalScore">
          <el-input-number v-model="smartFormData.totalScore" :min="1" :max="500" />
        </el-form-item>
        <el-form-item label="考试时长" prop="duration">
          <el-input-number v-model="smartFormData.duration" :min="1" :max="180" />
        </el-form-item>
        <el-form-item label="难度滑块">
          <el-slider v-model="smartFormData.difficultyRatio" :step="10" show-stops />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="smartDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="smartSubmitting" @click="handleSmartSubmit">生成</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailDialogVisible" title="试卷详情" width="900px">
      <div v-loading="detailLoading" class="detail-panel">
        <template v-if="detailData">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="试卷名称">{{ detailData.name }}</el-descriptions-item>
            <el-descriptions-item label="题库分类">{{ detailData.courseName }}</el-descriptions-item>
            <el-descriptions-item label="组卷方式">
              {{ detailData.generationMode === 'AUTO' ? '智能组卷' : '手动创建' }}
            </el-descriptions-item>
            <el-descriptions-item label="试卷状态">{{ getStatusLabel(detailData.status) }}</el-descriptions-item>
            <el-descriptions-item label="题目数量">{{ detailData.questionCount }}</el-descriptions-item>
            <el-descriptions-item label="总分 / 时长">{{ detailData.totalScore }} 分 / {{ detailData.duration }} 分钟</el-descriptions-item>
          </el-descriptions>

          <div class="question-list">
            <div v-for="question in detailData.questions" :key="question.questionId" class="question-card">
              <div class="question-header">
                <div class="question-title">
                  <span class="question-order">{{ question.sortOrder }}.</span>
                  <span>{{ question.content }}</span>
                </div>
                <el-space>
                  <el-tag size="small">{{ getQuestionTypeLabel(question.type) }}</el-tag>
                  <el-tag size="small" type="warning">{{ getDifficultyLabel(question.difficulty) }}</el-tag>
                  <el-tag size="small" type="success">{{ question.score }} 分</el-tag>
                </el-space>
              </div>

              <div v-if="question.options.length" class="question-options">
                <div v-for="option in question.options" :key="`${question.questionId}-${option.key}`" class="question-option">
                  <span class="option-key">{{ option.key }}.</span>
                  <span>{{ option.content }}</span>
                </div>
              </div>

              <div class="question-answer">
                <div><strong>正确答案：</strong>{{ formatAnswer(question.answer) }}</div>
                <div><strong>答案解析：</strong>{{ question.answerAnalysis || '暂无解析' }}</div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </el-dialog>

    <el-dialog v-model="qualityReportVisible" title="组卷质检报告" width="50%" top="5vh">
      <div v-loading="qualityReportLoading" class="quality-report-panel">
        <template v-if="qualityReportData">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="试卷名称">{{ qualityReportData.name }}</el-descriptions-item>
            <el-descriptions-item label="题库分类">{{ qualityReportData.courseName }}</el-descriptions-item>
            <el-descriptions-item label="题目数量">{{ qualityReportData.questionCount }}</el-descriptions-item>
            <el-descriptions-item label="总分">{{ qualityReportData.totalScore }} 分</el-descriptions-item>
            <el-descriptions-item label="平均难度" :span="2">
              <el-rate v-model="qualityReportData.averageDifficulty" disabled show-score text-color="#ff9900" />
            </el-descriptions-item>
          </el-descriptions>

          <div class="quality-report-chart">
            <el-divider content-position="left">难度分布</el-divider>
            <div class="difficulty-distribution" v-if="qualityReportData.difficultyDistribution">
              <div class="difficulty-bar-container">
                <div v-if="qualityReportData.difficultyDistribution.easy > 0" class="difficulty-bar easy" :style="{ width: qualityReportData.difficultyDistribution.easy + '%' }">
                  <span class="bar-label">简单 {{ qualityReportData.difficultyDistribution.easy }}%</span>
                </div>
                <div v-if="qualityReportData.difficultyDistribution.medium > 0" class="difficulty-bar medium" :style="{ width: qualityReportData.difficultyDistribution.medium + '%' }">
                  <span class="bar-label">中等 {{ qualityReportData.difficultyDistribution.medium }}%</span>
                </div>
                <div v-if="qualityReportData.difficultyDistribution.hard > 0" class="difficulty-bar hard" :style="{ width: qualityReportData.difficultyDistribution.hard + '%' }">
                  <span class="bar-label">困难 {{ qualityReportData.difficultyDistribution.hard }}%</span>
                </div>
              </div>
              <div class="difficulty-legend">
                <div v-if="qualityReportData.difficultyDistribution.easy > 0" class="legend-item">
                  <div class="legend-color easy"></div>
                  <span class="legend-label">简单</span>
                </div>
                <div v-if="qualityReportData.difficultyDistribution.medium > 0" class="legend-item">
                  <div class="legend-color medium"></div>
                  <span class="legend-label">中等</span>
                </div>
                <div v-if="qualityReportData.difficultyDistribution.hard > 0" class="legend-item">
                  <div class="legend-color hard"></div>
                  <span class="legend-label">困难</span>
                </div>
              </div>
            </div>
          </div>

          <el-divider content-position="left">题目详情</el-divider>
          <el-table :data="qualityReportData.questions" border stripe max-height="400">
            <el-table-column prop="sortOrder" label="序号" width="80" />
            <el-table-column prop="content" label="题目内容" min-width="200" show-overflow-tooltip />
            <el-table-column prop="type" label="题型" width="120">
              <template #default="{ row }">
                {{ getQuestionTypeLabel(row.type) }}
              </template>
            </el-table-column>
            <el-table-column prop="difficulty" label="难度" width="100">
              <template #default="{ row }">
                <el-tag :type="getDifficultyTagType(row.difficulty)" size="small">
                  {{ getDifficultyLabel(row.difficulty) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="score" label="分值" width="80" />
            <el-table-column label="题库分类" width="140">
              <template #default>
                {{ qualityReportData.courseName }}
              </template>
            </el-table-column>
          </el-table>
        </template>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="qualityReportVisible = false">关闭</el-button>
          <el-button type="primary" @click="handleExportReport">导出报告</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  createExam,
  deleteExam,
  generateExam,
  getExamDetail,
  listCourses,
  listExams,
  publishExam,
  updateExam,
  type Course,
  type ExamDetail,
  type ExamItem,
  type SaveExamPayload,
} from '../../api/admin'

interface DifficultyDistribution {
  easy: number
  medium: number
  hard: number
}

interface QualityReportData extends ExamDetail {
  averageDifficulty: number
  difficultyDistribution: DifficultyDistribution
}

const loading = ref(false)
const dialogVisible = ref(false)
const smartDialogVisible = ref(false)
const detailDialogVisible = ref(false)
const qualityReportVisible = ref(false)
const submitting = ref(false)
const smartSubmitting = ref(false)
const detailLoading = ref(false)
const qualityReportLoading = ref(false)
const isEdit = ref(false)
const currentId = ref('')
const formRef = ref<FormInstance>()
const smartFormRef = ref<FormInstance>()
const tableData = ref<ExamItem[]>([])
const detailData = ref<ExamDetail | null>(null)
const qualityReportData = ref<QualityReportData | null>(null)
const courses = ref<Course[]>([])
const searchKeyword = ref('')

const sections = reactive([
  { type: 'SINGLE_CHOICE', label: '单选题', count: 10, scorePerQuestion: 2 },
  { type: 'MULTIPLE_CHOICE', label: '多选题', count: 5, scorePerQuestion: 4 },
  { type: 'TRUE_FALSE', label: '判断题', count: 5, scorePerQuestion: 2 },
  { type: 'FILL_BLANK', label: '填空题', count: 5, scorePerQuestion: 3 },
  { type: 'SHORT_ANSWER', label: '简答题', count: 2, scorePerQuestion: 10 },
])

const formData = reactive<SaveExamPayload>({
  name: '',
  courseId: '',
  duration: 90,
  sections: [],
})

const smartFormData = reactive({
  name: '',
  courseId: '',
  difficultyRatio: 50,
  totalQuestions: 30,
  totalScore: 100,
  duration: 90,
})

const formRules: FormRules<SaveExamPayload> = {
  name: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择题库分类', trigger: 'change' }],
  duration: [{ required: true, message: '请输入考试时长', trigger: 'change' }],
}

const smartFormRules: FormRules<typeof smartFormData> = {
  name: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择题库分类', trigger: 'change' }],
  totalQuestions: [{ required: true, message: '请输入题目总数', trigger: 'change' }],
  totalScore: [{ required: true, message: '请输入总分', trigger: 'change' }],
  duration: [{ required: true, message: '请输入考试时长', trigger: 'change' }],
}

function getStatusLabel(status: string) {
  if (status === 'PUBLISHED') return '已发布'
  if (status === 'COMPLETED') return '已结束'
  return '草稿'
}

function getStatusTag(status: string) {
  if (status === 'PUBLISHED') return 'success'
  if (status === 'COMPLETED') return 'warning'
  return 'info'
}

function getQuestionTypeLabel(type: string) {
  if (type === 'MULTIPLE_CHOICE') return '多选题'
  if (type === 'TRUE_FALSE') return '判断题'
  if (type === 'FILL_BLANK') return '填空题'
  if (type === 'SHORT_ANSWER') return '简答题'
  return '单选题'
}

function getDifficultyLabel(difficulty: string) {
  if (difficulty === 'HARD') return '困难'
  if (difficulty === 'MEDIUM') return '中等'
  return '简单'
}

function formatAnswer(answer?: string) {
  return answer && answer.trim() ? answer : '暂无答案'
}

function buildSections() {
  return sections.filter((section) => section.count > 0).map((section) => ({
    type: section.type as SaveExamPayload['sections'][number]['type'],
    count: section.count,
    scorePerQuestion: section.scorePerQuestion,
  }))
}

function resetSectionCounts() {
  sections[0].count = 10
  sections[1].count = 5
  sections[2].count = 5
  sections[3].count = 5
  sections[4].count = 2
}

async function loadCourses() {
  const res = await listCourses()
  courses.value = res.data
  if (!formData.courseId && courses.value.length > 0) {
    formData.courseId = courses.value[0].id
    smartFormData.courseId = courses.value[0].id
  }
}

async function handleSearch() {
  loading.value = true
  try {
    const res = await listExams(searchKeyword.value)
    tableData.value = res.data
  } finally {
    loading.value = false
  }
}

function resetSearch() {
  searchKeyword.value = ''
  void handleSearch()
}

function resetForm() {
  currentId.value = ''
  resetSectionCounts()
  Object.assign(formData, {
    name: '',
    courseId: courses.value[0]?.id || '',
    duration: 90,
    sections: [],
  })
  formRef.value?.clearValidate()
}

function handleCreate() {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

function handleEdit(row: ExamItem) {
  isEdit.value = true
  currentId.value = row.id
  Object.assign(formData, {
    name: row.name,
    courseId: row.courseId,
    duration: row.duration,
    sections: row.sections,
  })
  sections.forEach((section) => {
    const matched = row.sections.find((item) => item.type === section.type)
    section.count = matched?.count || 0
    section.scorePerQuestion = matched?.scorePerQuestion || section.scorePerQuestion
  })
  dialogVisible.value = true
}

async function handleView(row: ExamItem) {
  detailDialogVisible.value = true
  detailLoading.value = true
  try {
    const res = await getExamDetail(row.id)
    detailData.value = res.data
  } finally {
    detailLoading.value = false
  }
}

async function handlePublish(row: ExamItem) {
  await ElMessageBox.confirm(`确定发布试卷“${row.name}”吗？`, '提示', { type: 'warning' })
  await publishExam(row.id)
  ElMessage.success('发布成功')
  await handleSearch()
}

async function handleDelete(row: ExamItem) {
  await ElMessageBox.confirm(`确定删除试卷“${row.name}”吗？`, '提示', { type: 'warning' })
  await deleteExam(row.id)
  ElMessage.success('删除成功')
  await handleSearch()
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  formData.sections = buildSections()
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateExam(currentId.value, { ...formData })
      ElMessage.success('更新成功')
    } else {
      await createExam({ ...formData })
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    await handleSearch()
  } finally {
    submitting.value = false
  }
}

async function handleSmartSubmit() {
  const valid = await smartFormRef.value?.validate().catch(() => false)
  if (!valid) return

  const smartSections = buildSections()
  if (smartSections.length === 0) {
    ElMessage.warning('请至少保留一种题型结构')
    return
  }

  const selectedCourse = courses.value.find((item) => item.id === smartFormData.courseId)
  if (selectedCourse && selectedCourse.questionCount <= 0) {
    ElMessage.warning('当前题库暂无可用题目，请先补充题目后再组卷')
    return
  }
  if (selectedCourse && selectedCourse.questionCount < smartFormData.totalQuestions) {
    ElMessage.warning(`当前题库仅有 ${selectedCourse.questionCount} 题，请降低题量后再试`)
    return
  }

  smartSubmitting.value = true
  try {
    await generateExam({
      ...smartFormData,
      sections: smartSections,
    })
    ElMessage.success('组卷成功')
    smartDialogVisible.value = false
    await handleSearch()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '组卷失败')
  } finally {
    smartSubmitting.value = false
  }
}

async function handleQualityReport(row: ExamItem) {
  qualityReportVisible.value = true
  qualityReportLoading.value = true
  try {
    const res = await getExamDetail(row.id)
    const difficultyMap = { EASY: 1, MEDIUM: 2, HARD: 3 } as const
    const totalDifficulty = res.data.questions.reduce((sum, q) => sum + difficultyMap[q.difficulty], 0)
    const questionCount = res.data.questions.length
    const averageDifficulty = questionCount > 0 ? totalDifficulty / questionCount : 0

    const difficultyCount = { EASY: 0, MEDIUM: 0, HARD: 0 }
    res.data.questions.forEach((q) => {
      difficultyCount[q.difficulty] += 1
    })

    const difficultyDistribution = {
      easy: questionCount > 0 ? Math.round((difficultyCount.EASY / questionCount) * 100) : 0,
      medium: questionCount > 0 ? Math.round((difficultyCount.MEDIUM / questionCount) * 100) : 0,
      hard: questionCount > 0 ? Math.round((difficultyCount.HARD / questionCount) * 100) : 0,
    }

    qualityReportData.value = {
      ...res.data,
      averageDifficulty,
      difficultyDistribution,
    }
  } finally {
    qualityReportLoading.value = false
  }
}

function getDifficultyTagType(difficulty: string) {
  if (difficulty === 'HARD') return 'danger'
  if (difficulty === 'MEDIUM') return 'warning'
  return 'success'
}

function handleExportReport() {
  if (!qualityReportData.value) return

  // 创建Word文档内容
  const data = qualityReportData.value
  const avgDiff = data.averageDifficulty ?? 0
  const difficultyDist = data.difficultyDistribution ?? { easy: 0, medium: 0, hard: 0 }
  
  let content = `
    <html lang="zh-CN">
    <head>
      <meta charset="utf-8">
      <title>组卷质检报告</title>
      <style>
        body { font-family: 'Microsoft YaHei', sans-serif; margin: 20px; }
        h1 { text-align: center; color: #333; }
        h2 { color: #666; border-bottom: 2px solid #eee; padding-bottom: 10px; margin-top: 30px; }
        table { width: 100%; border-collapse: collapse; margin: 20px 0; }
        th, td { border: 1px solid #ddd; padding: 12px; text-align: left; }
        th { background-color: #f5f5f5; font-weight: bold; }
        .info-table { width: 50%; margin: 20px auto; }

      </style>
    </head>
    <body>
      <h1>组卷质检报告</h1>

      <h2>基本信息</h2>
      <table class="info-table">
        <tr><th>试卷名称</th><td>${data.name}</td></tr>
        <tr><th>题库分类</th><td>${data.courseName}</td></tr>
        <tr><th>题目数量</th><td>${data.questionCount}题</td></tr>
        <tr><th>总分</th><td>${data.totalScore}分</td></tr>
        <tr><th>平均难度</th><td>${avgDiff.toFixed(2)}星</td></tr>
      </table>

      <h2>难度分布</h2>
      <div style="width: 100%; background-color: #f0f2f5; border-radius: 4px; overflow: hidden; margin: 20px 0;">
        ${difficultyDist.easy > 0 ? 
          `<div class="difficulty-bar easy" style="width: ${difficultyDist.easy}%;">简单 ${difficultyDist.easy}%</div>` : ''}
        ${difficultyDist.medium > 0 ? 
          `<div class="difficulty-bar medium" style="width: ${difficultyDist.medium}%;">中等 ${difficultyDist.medium}%</div>` : ''}
        ${difficultyDist.hard > 0 ? 
          `<div class="difficulty-bar hard" style="width: ${difficultyDist.hard}%;">困难 ${difficultyDist.hard}%</div>` : ''}
      </div>

      <h2>题目详情</h2>
      <table>
        <tr>
          <th>序号</th>
          <th>题目内容</th>
          <th>题型</th>
          <th>难度</th>
          <th>分值</th>
          <th>题库分类</th>
        </tr>
        ${qualityReportData.value.questions.map((q) => `
          <tr>
            <td>${q.sortOrder}</td>
            <td>${q.content}</td>
            <td>${getQuestionTypeLabel(q.type)}</td>
            <td>${getDifficultyLabel(q.difficulty)}</td>
            <td>${q.score}分</td>
            <td>${data.courseName}</td>
          </tr>
        `).join('')}
      </table>

      <p style="text-align: center; color: #999; margin-top: 40px;">报告生成时间：${new Date().toLocaleString()}</p>
    </body>
    </html>
  `

  // 创建Blob对象
  const blob = new Blob(['﻿', content], { type: 'application/ms-word' })

  // 创建下载链接
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `${qualityReportData.value.name}_质检报告.doc`

  // 触发下载
  document.body.appendChild(link)
  link.click()

  // 清理
  document.body.removeChild(link)
  URL.revokeObjectURL(url)

  ElMessage.success('报告导出成功')
}

onMounted(async () => {
  await loadCourses()
  await handleSearch()
})
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.section-panel {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.section-row {
  display: grid;
  grid-template-columns: 80px 120px 1fr;
  align-items: center;
  gap: 12px;
}

.section-score {
  color: #909399;
}

.detail-panel {
  min-height: 160px;
}

.question-list {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.question-card {
  border: 1px solid #ebeef5;
  border-radius: 12px;
  padding: 16px;
  background: #fafcff;
}

.question-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.question-title {
  display: flex;
  gap: 8px;
  line-height: 1.7;
  color: #303133;
}

.question-order {
  font-weight: 600;
}

.question-options {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.question-option {
  display: flex;
  gap: 8px;
  color: #606266;
}

.option-key {
  font-weight: 600;
}

.question-answer {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: #475467;
  line-height: 1.7;
}

.quality-report-panel {
  min-height: 200px;
}

.quality-report-chart {
  margin-top: 20px;
}

.difficulty-distribution {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-top: 16px;
}

.difficulty-bar-container {
  display: flex;
  height: 32px;
  border-radius: 4px;
  overflow: hidden;
  background-color: #f0f2f5;
}

.difficulty-bar {
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 500;
  transition: width 0.3s ease;
  min-width: 40px;
}

.difficulty-bar.easy {
  background-color: #67C23A;
}

.difficulty-bar.medium {
  background-color: #E6A23C;
}

.difficulty-bar.hard {
  background-color: #F56C6C;
}

.bar-label {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  padding: 0 4px;
}

.difficulty-legend {
  display: flex;
  justify-content: center;
  gap: 24px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.legend-color {
  width: 16px;
  height: 16px;
  border-radius: 4px;
}

.legend-color.easy {
  background-color: #67C23A;
}

.legend-color.medium {
  background-color: #E6A23C;
}

.legend-color.hard {
  background-color: #F56C6C;
}

.legend-label {
  font-size: 14px;
  color: #606266;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
