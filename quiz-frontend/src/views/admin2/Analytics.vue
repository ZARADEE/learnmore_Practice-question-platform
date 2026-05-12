<template>
  <div class="analytics-page">
    <el-card shadow="never" class="hero-card">
      <div class="hero-copy">
        <p class="eyebrow">Week 7 Analytics</p>
        <h2>考试分析驾驶舱</h2>
        <p>
          选择一场考试后，可以直接查看分数分布、风险题、知识点掌握情况。页面中的卡片都支持点击切换焦点，适合教师快速复盘。
        </p>
      </div>

      <div class="hero-actions">
        <el-select v-model="selectedExamId" placeholder="选择考试" style="width: 280px" @change="loadAnalysis">
          <el-option
            v-for="exam in exams"
            :key="exam.id"
            :label="`${exam.name} · ${exam.courseName}`"
            :value="exam.id"
          />
        </el-select>
        <el-button type="primary" :loading="analysisLoading" @click="loadAnalysis">
          刷新分析
        </el-button>
      </div>
    </el-card>

    <div v-loading="pageLoading || analysisLoading" class="analytics-content">
      <el-empty
        v-if="emptyReason"
        :description="emptyReason"
      />

      <template v-else>
        <el-row :gutter="20">
          <el-col :xs="24" :sm="12" :lg="4">
            <el-card shadow="hover" class="metric-card accent-blue">
              <span class="metric-label">参考人数</span>
              <strong>{{ analysis.totalStudents }}</strong>
              <p>已提交 {{ analysis.submittedCount }}</p>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="4">
            <el-card shadow="hover" class="metric-card accent-green">
              <span class="metric-label">已批改</span>
              <strong>{{ analysis.gradedCount }}</strong>
              <p>{{ gradingHealthLabel }}</p>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="4">
            <el-card shadow="hover" class="metric-card accent-orange">
              <span class="metric-label">平均分</span>
              <strong>{{ metricValue(analysis.averageScore) }}</strong>
              <p>最高 {{ metricValue(analysis.highestScore) }}</p>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="4">
            <el-card shadow="hover" class="metric-card accent-rose">
              <span class="metric-label">最低分</span>
              <strong>{{ metricValue(analysis.lowestScore) }}</strong>
              <p>及格率 {{ metricValue(analysis.passRate) }}%</p>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="12" :lg="8">
            <el-card shadow="hover" class="temperature-card">
              <span class="metric-label">班级温度</span>
              <strong>{{ temperatureLabel }}</strong>
              <p>{{ temperatureDescription }}</p>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :xs="24" :lg="9">
            <el-card shadow="never" class="distribution-card">
              <template #header>
                <div class="section-header">
                  <div>
                    <span>分数分布</span>
                    <p>适合快速看这一场考试的整体离散情况。</p>
                  </div>
                  <el-tag type="primary" effect="light">{{ analysis.examName }}</el-tag>
                </div>
              </template>

              <div v-if="distributionEntries.length > 0" class="distribution-list">
                <div
                  v-for="item in distributionEntries"
                  :key="item.label"
                  class="distribution-item"
                >
                  <div class="distribution-top">
                    <strong>{{ item.label }}</strong>
                    <span>{{ item.count }} 人</span>
                  </div>
                  <div class="distribution-track">
                    <span class="distribution-fill" :style="{ width: `${item.width}%` }" />
                  </div>
                </div>
              </div>
            </el-card>
          </el-col>

          <el-col :xs="24" :lg="15">
            <el-card shadow="never" class="focus-card">
              <template #header>
                <div class="section-header">
                  <div>
                    <span>复盘焦点</span>
                    <p>切换下面的模式，查看风险题或知识点热力。</p>
                  </div>
                  <div class="focus-controls">
                    <el-radio-group v-model="focusMode" size="small">
                      <el-radio-button value="questions">风险题</el-radio-button>
                      <el-radio-button value="knowledge">知识点</el-radio-button>
                    </el-radio-group>
                    <el-button size="small" text @click="toggleFocusAutoplay">
                      {{ focusAutoplay ? '停止巡检' : '自动巡检' }}
                    </el-button>
                  </div>
                </div>
              </template>

              <div v-if="focusMode === 'questions'" class="focus-grid">
                <div class="focus-list">
                  <button
                    v-for="question in questionEntries"
                    :key="question.questionId"
                    type="button"
                    class="focus-item"
                    :class="{ active: question.questionId === selectedQuestionId }"
                    @click="selectedQuestionId = question.questionId"
                  >
                    <div class="focus-item-top">
                      <strong>{{ question.content }}</strong>
                      <el-tag size="small" :type="question.correctRate >= 70 ? 'success' : question.correctRate >= 50 ? 'warning' : 'danger'">
                        {{ metricValue(question.correctRate) }}%
                      </el-tag>
                    </div>
                    <div class="focus-item-meta">
                      <span>{{ typeLabel(question.type) }}</span>
                      <span>{{ difficultyLabel(question.difficulty) }}</span>
                      <span>{{ question.discrimination }}</span>
                    </div>
                  </button>
                </div>

                <div v-if="selectedQuestion" class="focus-detail">
                  <span class="detail-label">题目焦点</span>
                  <h3>{{ selectedQuestion.content }}</h3>
                  <p>正确率 {{ metricValue(selectedQuestion.correctRate) }}% · 区分度 {{ selectedQuestion.discrimination }}</p>
                  <div class="detail-grid">
                    <div>
                      <span>答题人数</span>
                      <strong>{{ selectedQuestion.answeredCount }}</strong>
                    </div>
                    <div>
                      <span>答对人数</span>
                      <strong>{{ selectedQuestion.correctCount }}</strong>
                    </div>
                    <div>
                      <span>平均得分</span>
                      <strong>{{ metricValue(selectedQuestion.averageScore) }}</strong>
                    </div>
                    <div>
                      <span>题型难度</span>
                      <strong>{{ typeLabel(selectedQuestion.type) }} / {{ difficultyLabel(selectedQuestion.difficulty) }}</strong>
                    </div>
                  </div>

                  <div class="focus-note">
                    <strong>{{ focusInsightTitle }}</strong>
                    <p>{{ focusInsightText }}</p>
                  </div>
                </div>
              </div>

              <div v-else class="focus-grid">
                <div class="focus-list">
                  <button
                    v-for="point in knowledgeEntries"
                    :key="point.knowledgePoint"
                    type="button"
                    class="focus-item"
                    :class="{ active: point.knowledgePoint === selectedKnowledgePoint }"
                    @click="selectedKnowledgePoint = point.knowledgePoint"
                  >
                    <div class="focus-item-top">
                      <strong>{{ point.knowledgePoint }}</strong>
                      <span>{{ metricValue(point.masteryRate) }}%</span>
                    </div>
                    <div class="distribution-track compact">
                      <span class="distribution-fill teal" :style="{ width: `${clamp(point.masteryRate)}%` }" />
                    </div>
                    <div class="focus-item-meta">
                      <span>{{ point.masteryLevel }}</span>
                      <span>作答 {{ point.attemptedCount }}</span>
                      <span>答对 {{ point.correctCount }}</span>
                    </div>
                  </button>
                </div>

                <div v-if="selectedKnowledge" class="focus-detail">
                  <span class="detail-label">知识点焦点</span>
                  <h3>{{ selectedKnowledge.knowledgePoint }}</h3>
                  <p>{{ selectedKnowledge.masteryLevel }} · 掌握率 {{ metricValue(selectedKnowledge.masteryRate) }}%</p>
                  <div class="detail-grid">
                    <div>
                      <span>关联题量</span>
                      <strong>{{ selectedKnowledge.questionCount }}</strong>
                    </div>
                    <div>
                      <span>作答次数</span>
                      <strong>{{ selectedKnowledge.attemptedCount }}</strong>
                    </div>
                    <div>
                      <span>答对次数</span>
                      <strong>{{ selectedKnowledge.correctCount }}</strong>
                    </div>
                    <div>
                      <span>教学建议</span>
                      <strong>{{ selectedKnowledge.masteryRate >= 85 ? '适合拔高' : selectedKnowledge.masteryRate >= 60 ? '继续巩固' : '建议重点讲解' }}</strong>
                    </div>
                  </div>

                  <div class="focus-note">
                    <strong>{{ focusInsightTitle }}</strong>
                    <p>{{ focusInsightText }}</p>
                  </div>
                </div>
              </div>
            </el-card>
          </el-col>
        </el-row>

        <el-card shadow="never" class="briefing-card">
          <template #header>
            <div class="section-header">
              <div>
                <span>讲评脚本</span>
                <p>基于当前考试表现自动整理的讲评顺序，可直接用于课堂复盘。</p>
              </div>
              <el-tag type="warning" effect="light">Auto Brief</el-tag>
            </div>
          </template>

          <div class="briefing-grid">
            <div
              v-for="(item, index) in briefingSteps"
              :key="`${index}-${item.title}`"
              class="briefing-item"
            >
              <div class="briefing-index">0{{ index + 1 }}</div>
              <div class="briefing-body">
                <strong>{{ item.title }}</strong>
                <p>{{ item.text }}</p>
              </div>
            </div>
          </div>
        </el-card>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getExamAnalysis,
  listExams,
  type ExamAnalysis,
  type ExamItem,
  type KnowledgePointStats,
  type QuestionAnalysis,
} from '../../api/admin'

type FocusMode = 'questions' | 'knowledge'

const pageLoading = ref(false)
const analysisLoading = ref(false)
const emptyReason = ref('')
const exams = ref<ExamItem[]>([])
const selectedExamId = ref('')
const focusMode = ref<FocusMode>('questions')
const selectedQuestionId = ref('')
const selectedKnowledgePoint = ref('')
const focusAutoplay = ref(false)
let focusTimer: ReturnType<typeof window.setInterval> | null = null

const emptyAnalysis = (): ExamAnalysis => ({
  examId: '',
  examName: '',
  courseName: '',
  totalStudents: 0,
  submittedCount: 0,
  gradedCount: 0,
  averageScore: 0,
  highestScore: 0,
  lowestScore: 0,
  passRate: 0,
  scoreDistribution: {},
  questionAnalyses: [],
  knowledgePointStats: {},
})

const analysis = ref<ExamAnalysis>(emptyAnalysis())

const questionEntries = computed(() =>
  [...analysis.value.questionAnalyses].sort((a, b) => a.correctRate - b.correctRate),
)

const knowledgeEntries = computed(() =>
  Object.values(analysis.value.knowledgePointStats).sort((a, b) => a.masteryRate - b.masteryRate),
)

const selectedQuestion = computed<QuestionAnalysis | null>(() => {
  return questionEntries.value.find((item) => item.questionId === selectedQuestionId.value) || questionEntries.value[0] || null
})

const selectedKnowledge = computed<KnowledgePointStats | null>(() => {
  return knowledgeEntries.value.find((item) => item.knowledgePoint === selectedKnowledgePoint.value) || knowledgeEntries.value[0] || null
})

const distributionEntries = computed(() => {
  const order = ['90-100', '80-89', '70-79', '60-69', '0-59']
  const items = order.map((label) => ({
    label,
    count: analysis.value.scoreDistribution[label] || 0,
  }))
  const max = Math.max(1, ...items.map((item) => item.count))
  return items.map((item) => ({
    ...item,
    width: Math.max(10, Math.round((item.count / max) * 100)),
  }))
})

const gradingHealthLabel = computed(() => {
  if (analysis.value.totalStudents === 0) return '等待提交'
  const ratio = analysis.value.gradedCount / analysis.value.totalStudents
  if (ratio >= 0.9) return '批改已就绪'
  if (ratio >= 0.6) return '正在推进'
  return '仍需跟进'
})

const temperatureLabel = computed(() => {
  if (analysis.value.gradedCount === 0) return '等待批改样本'
  if (analysis.value.passRate >= 85) return '掌握稳定'
  if (analysis.value.passRate >= 60) return '有波动但可控'
  return '需要重点干预'
})

const temperatureDescription = computed(() => {
  if (analysis.value.gradedCount === 0) {
    return '当前还没有可用的已批改结果，完成交卷后这里会形成班级整体画像。'
  }
  if (analysis.value.passRate >= 85) {
    return '大部分学生已经跨过及格线，可以把精力转向高区分度题和拔高题。'
  }
  if (analysis.value.passRate >= 60) {
    return '分层明显，建议结合风险题和薄弱知识点做定向讲解。'
  }
  return '低分段学生较多，建议优先回看基础题与错误率最高的知识点。'
})
const focusInsightTitle = computed(() => {
  if (focusMode.value === 'questions') {
    if (!selectedQuestion.value) return '等待题目样本'
    return selectedQuestion.value.correctRate < 50 ? '优先修复这道风险题' : '这道题适合做分层讲评'
  }
  if (!selectedKnowledge.value) return '等待知识点样本'
  return selectedKnowledge.value.masteryRate < 60 ? '建议安排一次重点回讲' : '可以保持巩固并观察是否需要拔高'
})

const focusInsightText = computed(() => {
  if (focusMode.value === 'questions') {
    if (!selectedQuestion.value) return '当前还没有可用的题目分析数据。'
    return selectedQuestion.value.correctRate < 50
      ? '低正确率题通常会拖低整体通过率，建议先讲典型误区，再结合相近题做一次短测。'
      : '如果正确率已经回到 50% 以上，可以把它作为课堂讨论题，观察不同层次学生的作答路径。'
  }
  if (!selectedKnowledge.value) return '当前还没有可用的知识点分析数据。'
  return selectedKnowledge.value.masteryRate < 60
    ? '掌握率偏低时，适合回到基础例题和高频错因，用更短的题链重新建立稳定性。'
    : '知识点已进入可控区间，可以把讲解重心转向跨知识点综合题或时间分配。'
})

const briefingSteps = computed(() => {
  const weakQuestion = questionEntries.value[0]
  const weakKnowledge = knowledgeEntries.value[0]
  const intro =
    analysis.value.gradedCount === 0
      ? '当前考试还没有形成有效样本，建议先完成交卷与批改，再进入正式讲评。'
      : `先用平均分 ${metricValue(analysis.value.averageScore)}、及格率 ${metricValue(analysis.value.passRate)}% 说明本场整体表现。`

  return [
    {
      title: '先讲整体温度',
      text: intro,
    },
    {
      title: '再讲风险题',
      text: weakQuestion
        ? `优先讲解“${weakQuestion.content}”，当前正确率 ${metricValue(weakQuestion.correctRate)}%，最能代表本场错误集中点。`
        : '暂无风险题数据，可跳过这一段。',
    },
    {
      title: '转到知识点补救',
      text: weakKnowledge
        ? `建议围绕“${weakKnowledge.knowledgePoint}”安排回讲，该知识点掌握率为 ${metricValue(weakKnowledge.masteryRate)}%。`
        : '暂无知识点数据，可直接进入自由答疑。',
    },
    {
      title: '最后给出下一轮动作',
      text: analysis.value.passRate >= 85
        ? '整体表现较稳，下一轮可提升题目区分度，增加综合题与限时训练。'
        : '下一轮建议先补基础，再用一轮短测验证讲评是否真正转化为答题能力。',
    },
  ]
})

function metricValue(value?: number) {
  return Math.round((value || 0) * 100) / 100
}

function clamp(value?: number) {
  return Math.max(0, Math.min(100, Math.round(value || 0)))
}

function typeLabel(type: string) {
  if (type === 'MULTIPLE_CHOICE') return '多选题'
  if (type === 'TRUE_FALSE') return '判断题'
  if (type === 'FILL_BLANK') return '填空题'
  if (type === 'SHORT_ANSWER') return '简答题'
  return '单选题'
}

function difficultyLabel(level: number) {
  if (level >= 3) return '困难'
  if (level === 2) return '中等'
  return '简单'
}

function stopFocusAutoplay() {
  if (focusTimer != null) {
    window.clearInterval(focusTimer)
    focusTimer = null
  }
  focusAutoplay.value = false
}

function startFocusAutoplay() {
  stopFocusAutoplay()
  const source = focusMode.value === 'questions' ? questionEntries.value : knowledgeEntries.value
  if (source.length < 2) return

  focusAutoplay.value = true
  focusTimer = window.setInterval(() => {
    if (focusMode.value === 'questions') {
      const currentIndex = questionEntries.value.findIndex((item) => item.questionId === selectedQuestionId.value)
      const next = questionEntries.value[(currentIndex + 1 + questionEntries.value.length) % questionEntries.value.length]
      selectedQuestionId.value = next?.questionId || ''
      return
    }

    const currentIndex = knowledgeEntries.value.findIndex((item) => item.knowledgePoint === selectedKnowledgePoint.value)
    const next = knowledgeEntries.value[(currentIndex + 1 + knowledgeEntries.value.length) % knowledgeEntries.value.length]
    selectedKnowledgePoint.value = next?.knowledgePoint || ''
  }, 1800)
}

function toggleFocusAutoplay() {
  if (focusAutoplay.value) {
    stopFocusAutoplay()
    return
  }
  startFocusAutoplay()
}

async function loadExamOptions() {
  const response = await listExams()
  exams.value = response.data
  if (!selectedExamId.value && exams.value.length > 0) {
    selectedExamId.value = (exams.value.find((item) => item.status !== 'DRAFT') || exams.value[0]).id
  }
}

async function loadAnalysis() {
  if (!selectedExamId.value) {
    emptyReason.value = '请先选择一场考试'
    return
  }

  analysisLoading.value = true
  emptyReason.value = ''
  try {
    const response = await getExamAnalysis(selectedExamId.value)
    analysis.value = response.data
  } catch (error) {
    analysis.value = emptyAnalysis()
    emptyReason.value = error instanceof Error ? error.message : '当前考试还没有可用的分析数据'
  } finally {
    analysisLoading.value = false
  }
}

watch(questionEntries, (value) => {
  selectedQuestionId.value = value[0]?.questionId || ''
}, { immediate: true })

watch(knowledgeEntries, (value) => {
  selectedKnowledgePoint.value = value[0]?.knowledgePoint || ''
}, { immediate: true })

watch(focusMode, () => {
  if (focusAutoplay.value) {
    startFocusAutoplay()
  }
})

watch(
  () => [questionEntries.value.length, knowledgeEntries.value.length, focusMode.value] as const,
  ([questionLength, knowledgeLength, mode]) => {
    const currentLength = mode === 'questions' ? questionLength : knowledgeLength
    if (focusAutoplay.value && currentLength < 2) {
      stopFocusAutoplay()
    }
  },
)

onMounted(async () => {
  pageLoading.value = true
  try {
    await loadExamOptions()
    if (selectedExamId.value) {
      await loadAnalysis()
    } else {
      emptyReason.value = '当前还没有可分析的考试'
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载考试分析页失败')
    emptyReason.value = '考试列表加载失败，请稍后重试'
  } finally {
    pageLoading.value = false
  }
})

onUnmounted(() => {
  stopFocusAutoplay()
})
</script>

<style scoped>
.analytics-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-card {
  border: none;
  background:
    radial-gradient(circle at top right, rgba(15, 98, 254, 0.18), transparent 36%),
    radial-gradient(circle at bottom left, rgba(0, 168, 150, 0.14), transparent 32%),
    linear-gradient(135deg, #f4f8ff 0%, #ffffff 55%, #eefaf5 100%);
}

.hero-card :deep(.el-card__body) {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(320px, 1fr);
  gap: 24px;
  align-items: end;
}

.eyebrow {
  margin: 0 0 10px;
  color: #175cd3;
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.hero-copy h2 {
  margin: 0 0 10px;
  color: #17324d;
  font-size: 30px;
}

.hero-copy p:last-child {
  margin: 0;
  color: #607087;
  line-height: 1.75;
}

.hero-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  flex-wrap: wrap;
}

.analytics-content {
  min-height: 240px;
}

.metric-card,
.temperature-card,
.distribution-card,
.focus-card {
  border: none;
}

.metric-card :deep(.el-card__body),
.temperature-card :deep(.el-card__body) {
  min-height: 136px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.metric-label {
  color: #6b7489;
  font-size: 13px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.metric-card strong,
.temperature-card strong {
  color: #17324d;
  font-size: 34px;
  line-height: 1;
}

.metric-card p,
.temperature-card p {
  margin: 0;
  color: #617087;
  line-height: 1.7;
}

.accent-blue {
  background: linear-gradient(180deg, rgba(23, 92, 211, 0.08), #fff 60%);
}

.accent-green {
  background: linear-gradient(180deg, rgba(12, 166, 120, 0.08), #fff 60%);
}

.accent-orange {
  background: linear-gradient(180deg, rgba(242, 153, 74, 0.1), #fff 60%);
}

.accent-rose {
  background: linear-gradient(180deg, rgba(208, 77, 107, 0.1), #fff 60%);
}

.temperature-card {
  background:
    radial-gradient(circle at right top, rgba(23, 92, 211, 0.14), transparent 28%),
    linear-gradient(135deg, #ffffff 0%, #f7fbff 52%, #effbf7 100%);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.section-header span {
  color: #17324d;
  font-weight: 700;
}

.section-header p {
  margin: 4px 0 0;
  color: #66778f;
  font-size: 13px;
}

.focus-controls {
  display: flex;
  align-items: center;
  gap: 10px;
}

.distribution-list {
  display: grid;
  gap: 18px;
}

.distribution-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.distribution-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.distribution-top strong {
  color: #17324d;
}

.distribution-top span {
  color: #66778f;
}

.distribution-track {
  height: 12px;
  overflow: hidden;
  border-radius: 999px;
  background: #edf2f7;
}

.distribution-track.compact {
  height: 10px;
}

.distribution-fill {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #175cd3 0%, #56a3ff 100%);
}

.distribution-fill.teal {
  background: linear-gradient(90deg, #10b981 0%, #0ea5e9 100%);
}

.focus-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(280px, 0.9fr);
  gap: 18px;
}

.focus-list {
  display: grid;
  gap: 12px;
}

.focus-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px 16px;
  border: 1px solid #dbe5f2;
  border-radius: 16px;
  background: #fff;
  cursor: pointer;
  transition: 0.2s ease;
  text-align: left;
}

.focus-item:hover,
.focus-item.active {
  border-color: rgba(23, 92, 211, 0.36);
  transform: translateY(-2px);
  box-shadow: 0 14px 28px rgba(23, 92, 211, 0.1);
}

.focus-item-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.focus-item-top strong {
  color: #17324d;
  line-height: 1.65;
}

.focus-item-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  color: #66778f;
  font-size: 13px;
}

.focus-detail {
  padding: 20px;
  border-radius: 20px;
  background:
    radial-gradient(circle at top right, rgba(23, 92, 211, 0.12), transparent 34%),
    #f8fbff;
}

.detail-label {
  color: #526b84;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.focus-detail h3 {
  margin: 12px 0 8px;
  color: #17324d;
  font-size: 24px;
  line-height: 1.45;
}

.focus-detail p {
  margin: 0 0 18px;
  color: #63748a;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.detail-grid div {
  padding: 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.92);
}

.detail-grid span {
  display: block;
  margin-bottom: 6px;
  color: #66778f;
  font-size: 13px;
}

.detail-grid strong {
  color: #17324d;
  line-height: 1.55;
}

.focus-note {
  margin-top: 18px;
  padding: 18px;
  border-radius: 18px;
  background:
    linear-gradient(135deg, rgba(23, 92, 211, 0.08), rgba(12, 166, 120, 0.08)),
    #fff;
}

.focus-note strong {
  display: block;
  margin-bottom: 10px;
  color: #17324d;
}

.focus-note p {
  margin: 0;
  color: #63748a;
  line-height: 1.75;
}

.briefing-card {
  margin-top: 20px;
  border: none;
  background:
    radial-gradient(circle at top right, rgba(245, 158, 11, 0.12), transparent 32%),
    linear-gradient(135deg, #fffaf3 0%, #ffffff 58%, #f8fbff 100%);
}

.briefing-grid {
  display: grid;
  gap: 14px;
}

.briefing-item {
  display: grid;
  grid-template-columns: 68px minmax(0, 1fr);
  gap: 14px;
  align-items: start;
  padding: 16px 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: inset 0 0 0 1px rgba(23, 92, 211, 0.08);
}

.briefing-index {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 54px;
  border-radius: 16px;
  background: linear-gradient(135deg, #175cd3, #56a3ff);
  color: #fff;
  font-size: 18px;
  font-weight: 700;
}

.briefing-body strong {
  display: block;
  color: #17324d;
  font-size: 18px;
}

.briefing-body p {
  margin: 8px 0 0;
  color: #63748a;
  line-height: 1.75;
}

@media (max-width: 1200px) {
  .hero-card :deep(.el-card__body),
  .focus-grid {
    grid-template-columns: 1fr;
  }

  .hero-actions {
    justify-content: flex-start;
  }
}

@media (max-width: 768px) {
  .section-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .focus-controls {
    width: 100%;
    justify-content: space-between;
    flex-wrap: wrap;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
