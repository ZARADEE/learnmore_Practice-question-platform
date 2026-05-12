<template>
  <div class="exam-page" v-loading="loading">
    <!-- 调试信息 -->
    <div v-if="false" style="padding: 20px; background: #fff; margin: 20px;">
      <p>Exam: {{ exam ? 'loaded' : 'null' }}</p>
      <p>Questions: {{ exam?.questions?.length || 0 }}</p>
      <p>Current Index: {{ currentIndex }}</p>
      <p>Current Question: {{ currentQuestion ? 'exists' : 'null' }}</p>
      <p>Loading: {{ loading }}</p>
    </div>

    <template v-if="exam">
      <template v-if="exam.questions && exam.questions.length > 0 && currentQuestion">
        <el-card shadow="never" class="hero-card">
          <div>
            <p class="eyebrow">Online Exam</p>
            <h2>{{ exam.name }}</h2>
            <p>{{ exam.courseName }} · {{ exam.questionCount }} 题 · 总分 {{ exam.totalScore }} 分</p>
          </div>
          <div class="hero-actions">
            <div class="timer-container">
              <CountdownTimer
                :duration="exam.duration"
                :on-time-up="handleTimeUp"
                ref="countdownTimerRef"
              />
            </div>
          </div>
        </el-card>

        <el-row :gutter="20">
          <el-col :xs="24" :lg="17">
            <el-card shadow="never" class="question-card">
              <div class="question-header">
                <div>
                  <div class="question-meta">
                    <el-tag>{{ currentIndex + 1 }} / {{ exam.questions.length }}</el-tag>
                    <el-tag effect="plain">{{ typeLabel(currentQuestion.type) }}</el-tag>
                    <el-tag effect="plain" :type="difficultyTag(currentQuestion.difficulty)">
                      {{ difficultyLabel(currentQuestion.difficulty) }}
                    </el-tag>
                    <el-tag type="success" effect="plain">{{ currentQuestion.score }} 分</el-tag>
                  </div>
                  <h3>{{ currentQuestion.content }}</h3>
                </div>
                <el-button plain @click="toggleMarkCurrent">
                  {{ markedMap[currentQuestion.questionId] ? '取消标记' : '标记此题' }}
                </el-button>
              </div>

              <el-radio-group v-if="isSingleChoice" v-model="singleAnswerModel" class="answer-list">
                <el-radio
                  v-for="option in currentQuestion.options"
                  :key="`${currentQuestion.questionId}-${option.key}`"
                  :value="option.key"
                  border
                >
                  {{ option.key }}. {{ option.content }}
                </el-radio>
              </el-radio-group>

              <el-checkbox-group v-else-if="currentQuestion.type === 'MULTIPLE_CHOICE'" v-model="multiAnswerModel" class="answer-list">
                <el-checkbox
                  v-for="option in currentQuestion.options"
                  :key="`${currentQuestion.questionId}-${option.key}`"
                  :value="option.key"
                  border
                >
                  {{ option.key }}. {{ option.content }}
                </el-checkbox>
              </el-checkbox-group>

              <el-input
                v-else
                v-model="textAnswerModel"
                type="textarea"
                :rows="currentQuestion.type === 'SHORT_ANSWER' ? 7 : 4"
                :placeholder="currentQuestion.type === 'FILL_BLANK' ? '请输入填空答案' : '请输入你的作答内容'"
              />

              <div class="footer-actions">
                <el-button @click="clearCurrentAnswer">清空本题答案</el-button>
                <el-space>
                  <el-button :disabled="currentIndex === 0" @click="goQuestion(currentIndex - 1)">上一题</el-button>
                  <el-button type="primary" :disabled="currentIndex === exam.questions.length - 1" @click="goQuestion(currentIndex + 1)">
                    下一题
                  </el-button>
                </el-space>
              </div>
            </el-card>
          </el-col>

          <el-col :xs="24" :lg="7">
            <el-card shadow="never" class="side-card">
              <template #header>答题进度</template>
              <div class="progress-list">
                <div class="progress-item">
                  <span>已作答</span>
                  <strong>{{ answeredCount }}</strong>
                </div>
                <div class="progress-item">
                  <span>未作答</span>
                  <strong>{{ unansweredCount }}</strong>
                </div>
                <div class="progress-item">
                  <span>已标记</span>
                  <strong>{{ markedCount }}</strong>
                </div>
              </div>
              <el-progress :percentage="completionRate" status="success" />
            </el-card>

            <el-card shadow="never" class="side-card">
              <template #header>答题卡</template>
              <div class="sheet-grid">
                <button
                  v-for="(question, index) in exam.questions"
                  :key="question.questionId"
                  type="button"
                  class="sheet-item"
                  :class="sheetClass(question.questionId, index)"
                  @click="goQuestion(index)"
                >
                  {{ index + 1 }}
                </button>
              </div>
            </el-card>

            <el-card shadow="never" class="submit-card">
              <div class="submit-buttons">
                <el-button
                  size="default"
                  @click="confirmExitExam"
                  class="exit-btn"
                >
                  退出考试
                </el-button>
                <el-button
                  type="danger"
                  size="default"
                  :loading="submitting"
                  @click="submitExam(false)"
                  class="submit-btn"
                >
                  交卷
                </el-button>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </template>
      <el-empty v-else description="该考试暂无题目，请联系管理员">
        <el-button type="primary" @click="router.push('/exams')">返回考试列表</el-button>
      </el-empty>
    </template>
    <el-empty v-else-if="!loading" description="考试加载失败">
      <el-button type="primary" @click="router.push('/exams')">返回考试列表</el-button>
    </el-empty>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { loadStudentExamDetail, submitStudentExam, type StudentExamDetail } from '../../api/student'
import CountdownTimer from '../../components/CountdownTimer.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const submitting = ref(false)
const exam = ref<StudentExamDetail | null>(null)
const currentIndex = ref(0)
const countdownTimerRef = ref<InstanceType<typeof CountdownTimer> | null>(null)

const answers = reactive<Record<string, string>>({})
const markedMap = reactive<Record<string, boolean>>({})

const currentQuestion = computed(() => {
  if (!exam.value || !exam.value.questions || exam.value.questions.length === 0) {
    return null
  }
  const question = exam.value.questions[currentIndex.value]
  return question ?? null
})

const isSingleChoice = computed(() =>
  currentQuestion.value ? ['SINGLE_CHOICE', 'TRUE_FALSE'].includes(currentQuestion.value.type) : false,
)

const answeredCount = computed(() =>
  Object.values(answers).filter((value) => value && value.trim().length > 0).length,
)
const unansweredCount = computed(() => Math.max(0, (exam.value?.questions.length || 0) - answeredCount.value))
const markedCount = computed(() => Object.values(markedMap).filter(Boolean).length)
const completionRate = computed(() =>
  exam.value?.questions.length ? Math.round((answeredCount.value / exam.value.questions.length) * 100) : 0,
)

const singleAnswerModel = computed({
  get: () => (currentQuestion.value ? answers[currentQuestion.value.questionId] || '' : ''),
  set: (value: string) => {
    if (currentQuestion.value) {
      answers[currentQuestion.value.questionId] = value
    }
  },
})

const multiAnswerModel = computed({
  get: () => {
    if (!currentQuestion.value) return []
    const raw = answers[currentQuestion.value.questionId] || ''
    return raw ? raw.split(',').filter(Boolean) : []
  },
  set: (value: string[]) => {
    if (currentQuestion.value) {
      answers[currentQuestion.value.questionId] = [...value].sort().join(',')
    }
  },
})

const textAnswerModel = computed({
  get: () => (currentQuestion.value ? answers[currentQuestion.value.questionId] || '' : ''),
  set: (value: string) => {
    if (currentQuestion.value) {
      answers[currentQuestion.value.questionId] = value
    }
  },
})

function typeLabel(type: string) {
  if (type === 'MULTIPLE_CHOICE') return '多选题'
  if (type === 'TRUE_FALSE') return '判断题'
  if (type === 'FILL_BLANK') return '填空题'
  if (type === 'SHORT_ANSWER') return '简答题'
  return '单选题'
}

function difficultyLabel(difficulty: string) {
  if (difficulty === 'HARD') return '困难'
  if (difficulty === 'MEDIUM') return '中等'
  return '简单'
}

function difficultyTag(difficulty: string) {
  if (difficulty === 'HARD') return 'danger'
  if (difficulty === 'MEDIUM') return 'warning'
  return 'success'
}

function goQuestion(index: number) {
  if (!exam.value) return
  currentIndex.value = Math.min(Math.max(index, 0), exam.value.questions.length - 1)
}

function clearCurrentAnswer() {
  if (!currentQuestion.value) return
  answers[currentQuestion.value.questionId] = ''
}

function toggleMarkCurrent() {
  if (!currentQuestion.value) return
  markedMap[currentQuestion.value.questionId] = !markedMap[currentQuestion.value.questionId]
}

function sheetClass(questionId: string, index: number) {
  return {
    current: index === currentIndex.value,
    answered: Boolean(answers[questionId]?.trim()),
    marked: Boolean(markedMap[questionId]),
  }
}

function handleTimeUp() {
  ElMessage.warning('考试时间已到，自动交卷')
  submitExam(true)
}

function confirmExitExam() {
  ElMessageBox.confirm(
    '确定要退出考试吗？退出后不会保存您的作答记录。',
    '退出考试确认',
    {
      confirmButtonText: '确定退出',
      cancelButtonText: '继续考试',
      type: 'warning',
      confirmButtonClass: 'exit-exam-btn',
      cancelButtonClass: 'continue-exam-btn',
    }
  ).then(() => {
    ElMessage.info('已退出考试')
    router.push('/exams')
  }).catch(() => {
    ElMessage.info('请继续完成考试')
  })
}

async function loadExam() {
  const examId = String(route.params.examId || '')
  console.log('=== 开始加载考试 ===')
  console.log('Exam ID:', examId)

  if (!examId) {
    console.error('考试ID为空')
    ElMessage.error('考试ID无效')
    router.replace('/exams')
    return
  }

  loading.value = true
  try {
    console.log('调用 API: loadStudentExamDetail')
    exam.value = await loadStudentExamDetail(examId)
    console.log('API 返回成功')
    console.log('考试数据:', exam.value)
    console.log('题目数量:', exam.value?.questions?.length)

    if (!exam.value.questions || exam.value.questions.length === 0) {
      console.warn('考试没有题目')
      ElMessage.warning('该考试暂无题目')
    } else {
      currentIndex.value = 0
      console.log('设置当前题目索引为 0')
      console.log('第一道题目:', exam.value.questions[0])
    }
  } catch (error: any) {
    console.error('=== 加载考试失败 ===')
    console.error('错误对象:', error)
    console.error('错误响应:', error.response)
    console.error('错误消息:', error.message)

    const errorMsg = error.response?.data?.message || error.message || '加载考试失败'
    ElMessage.error(errorMsg)
    router.replace('/exams')
  } finally {
    loading.value = false
    console.log('=== 加载状态结束 ===')
  }
}

async function submitExam(autoSubmit: boolean) {
  if (!exam.value || submitting.value) return

  if (!autoSubmit) {
    const confirmed = await ElMessageBox.confirm(
      `当前还有 ${unansweredCount.value} 题未作答，确认现在交卷吗？`,
      '交卷确认',
      { type: 'warning' },
    ).catch(() => false)

    if (!confirmed) {
      return
    }
  }

  submitting.value = true
  try {
    countdownTimerRef.value?.stopTimer()
    const result = await submitStudentExam({
      examId: exam.value.id,
      answers: Object.fromEntries(Object.entries(answers).filter(([, value]) => value && value.trim())),
    })

    if (result.status === 'GRADED') {
      ElMessage.success(`交卷成功，当前得分 ${result.totalScore} / ${result.fullScore}`)
    } else {
      ElMessage.warning('交卷成功，客观题已判分，主观题待批改')
    }
    router.replace('/my-scores')
  } catch (error) {
    if (!autoSubmit) {
      ElMessage.error(error instanceof Error ? error.message : '交卷失败')
    }
    countdownTimerRef.value?.startTimer()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  console.log('=== ExamView 组件挂载 ===')
  loadExam()
})

onBeforeUnmount(() => {
  console.log('=== ExamView 组件卸载 ===')
  countdownTimerRef.value?.stopTimer()
})
</script>

<style scoped>
.exam-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 20px;
  min-height: 100vh;
  background: #f5f7fa;
}

.hero-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  border: none;
  background:
    radial-gradient(circle at top right, rgba(64, 158, 255, 0.16), transparent 38%),
    linear-gradient(135deg, #f5f9ff 0%, #ffffff 55%, #eef4ff 100%);
}

.hero-card h2 {
  margin: 0 0 10px;
  color: #1f2a44;
}

.hero-card p {
  margin: 0;
  color: #667085;
}

.eyebrow {
  margin: 0 0 8px;
  color: #3f6dd8;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.hero-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  flex: 1;
}

.timer-container {
  display: flex;
  justify-content: center;
  align-items: center;
}

.question-card,
.side-card {
  border: none;
}

.submit-card {
  border: none;
}

.submit-buttons {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.submit-btn,
.exit-btn {
  flex: 1;
  max-width: 150px;
  font-weight: 600;
}

.question-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 24px;
}

.question-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.question-header h3 {
  margin: 0;
  font-size: 24px;
  line-height: 1.7;
  color: #1f2a44;
}

.answer-list {
  display: grid;
  gap: 12px;
}

.footer-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 24px;
}

.progress-list {
  display: grid;
  gap: 12px;
  margin-bottom: 16px;
}

.progress-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px solid #eef2f7;
}

.progress-item:last-child {
  border-bottom: none;
}

.progress-item span {
  color: #667085;
}

.progress-item strong {
  color: #1f2a44;
  font-size: 18px;
}

.sheet-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
}

.sheet-item {
  height: 42px;
  border: 1px solid #d0d5dd;
  border-radius: 12px;
  background: #fff;
  color: #475467;
  cursor: pointer;
  transition: 0.2s ease;
}

@media (max-width: 900px) {
  .hero-card,
  .hero-actions,
  .question-header,
  .footer-actions {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>

<style>
/* 答题卡状态样式 - 全局样式因为类名是动态绑定的 */
.sheet-item.is-current {
  border-color: #175cd3;
  background: #175cd3;
  color: #fff;
}

.sheet-item.is-answered {
  border-color: #12b76a;
  background: #ecfdf3;
  color: #027a48;
}

.sheet-item.is-marked {
  box-shadow: inset 0 0 0 2px rgba(245, 158, 11, 0.28);
}

/* 退出考试确认弹窗按钮样式 - 全局样式 */
.el-message-box__btns .exit-exam-btn {
  background-color: #909399 !important;
  border-color: #909399 !important;
  color: #ffffff !important;
}

.el-message-box__btns .exit-exam-btn:hover {
  background-color: #a6a9ad !important;
  border-color: #a6a9ad !important;
  color: #ffffff !important;
}

.el-message-box__btns .continue-exam-btn {
  background-color: #409eff !important;
  border-color: #409eff !important;
  color: #fff !important;
}

.el-message-box__btns .continue-exam-btn:hover {
  background-color: #66b1ff !important;
  border-color: #66b1ff !important;
}
</style>
