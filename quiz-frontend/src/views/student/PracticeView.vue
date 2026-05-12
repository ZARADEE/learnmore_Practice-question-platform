<template>
  <div class="practice-page">
    <el-alert
      v-if="dataSource === 'demo'"
      type="warning"
      show-icon
      :closable="false"
      title="当前刷题页使用的是演示数据，你仍然可以完整体验本页交互与节奏反馈。"
    />

    <el-card shadow="never" class="control-card">
      <div class="control-grid">
        <el-form label-position="top">
          <el-form-item label="选择题库">
            <el-select v-model="form.courseId" placeholder="请选择题库" style="width: 100%" @change="handleCourseChange">
              <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
            </el-select>
          </el-form-item>
        </el-form>

        <el-form label-position="top">
          <el-form-item label="刷题模式">
            <el-radio-group v-model="form.mode" @change="handleModeChange">
              <el-radio-button value="SEQUENTIAL">顺序刷题</el-radio-button>
              <el-radio-button value="RANDOM">随机刷题</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </el-form>

        <el-form v-if="form.mode === 'RANDOM'" label-position="top">
          <el-form-item label="随机难度">
            <el-select v-model="form.difficulty" clearable placeholder="不限难度" style="width: 100%">
              <el-option label="简单" value="EASY" />
              <el-option label="中等" value="MEDIUM" />
              <el-option label="困难" value="HARD" />
            </el-select>
          </el-form-item>
        </el-form>

        <div class="action-wrap">
          <el-button type="primary" :loading="loadingQuestion" :disabled="submitting" @click="loadQuestion">
            {{ question ? '下一题' : '开始刷题' }}
          </el-button>
        </div>
      </div>
    </el-card>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="17">
        <el-card shadow="never" class="question-card" v-loading="loadingQuestion">
          <template v-if="question">
            <div class="practice-stage">
              <div class="stage-copy">
                <span class="stage-label">当前练习剧本</span>
                <strong>{{ stageTitle }}</strong>
                <p>{{ stageHint }}</p>
              </div>
              <div class="stage-metrics">
                <div>
                  <span>今日目标</span>
                  <strong>{{ targetProgressText }}</strong>
                </div>
                <div>
                  <span>推荐动作</span>
                  <strong>{{ nextActionText }}</strong>
                </div>
              </div>
            </div>

            <div class="question-head">
              <div>
                <el-tag>{{ typeLabel(question.type) }}</el-tag>
                <el-tag class="head-tag" :type="difficultyTag(question.difficulty)" effect="plain">
                  {{ difficultyLabel(question.difficulty) }}
                </el-tag>
              </div>
              <span>{{ question.score }} 分</span>
            </div>

            <h2>{{ question.content }}</h2>

            <el-radio-group
              v-if="isSingleChoice"
              v-model="singleAnswer"
              class="answer-list"
              :disabled="Boolean(result)"
            >
              <el-radio
                v-for="option in question.options"
                :key="option.key"
                :value="option.key"
                border
              >
                {{ option.key }}. {{ option.content }}
              </el-radio>
            </el-radio-group>

            <el-checkbox-group
              v-else-if="question.type === 'MULTIPLE_CHOICE'"
              v-model="multipleAnswer"
              class="answer-list"
              :disabled="Boolean(result)"
            >
              <el-checkbox
                v-for="option in question.options"
                :key="option.key"
                :value="option.key"
                border
              >
                {{ option.key }}. {{ option.content }}
              </el-checkbox>
            </el-checkbox-group>

            <div v-else class="text-answer">
              <el-input
                v-model="textAnswer"
                type="textarea"
                :rows="question.type === 'SHORT_ANSWER' ? 6 : 3"
                :disabled="Boolean(result)"
                :placeholder="question.type === 'FILL_BLANK' ? '请输入答案' : '请输入你的作答内容'"
              />
            </div>

            <div class="footer-actions">
              <el-button :disabled="Boolean(result) || submitting" @click="resetAnswer">清空答案</el-button>
              <el-button type="primary" :loading="submitting" :disabled="Boolean(result)" @click="handleSubmit">
                提交答案
              </el-button>
            </div>

            <el-result
              v-if="result"
              :icon="result.isCorrect ? 'success' : 'warning'"
              :title="result.isCorrect ? '回答正确' : '回答有误'"
              :sub-title="`正确答案：${result.correctAnswer}`"
            >
              <template #extra>
                <div class="analysis-card">
                  <strong>答案解析</strong>
                  <p>{{ result.answerAnalysis || '暂无解析' }}</p>
                </div>
                <el-button type="primary" @click="loadQuestion">继续下一题</el-button>
              </template>
            </el-result>
          </template>

          <el-empty v-else description="请选择题库后开始刷题" />
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="7">
        <el-card shadow="never" class="side-card">
          <template #header>学习进度</template>
          <div class="stat-list">
            <div class="stat-item">
              <span>今日刷题</span>
              <strong>{{ progress.todayCount }}</strong>
            </div>
            <div class="stat-item">
              <span>累计答题</span>
              <strong>{{ progress.totalAttempted }}</strong>
            </div>
            <div class="stat-item">
              <span>累计正确</span>
              <strong>{{ progress.totalCorrect }}</strong>
            </div>
            <div class="stat-item">
              <span>当前连对</span>
              <strong>{{ progress.streakCount }}</strong>
            </div>
          </div>
          <el-progress :percentage="Math.round(progress.accuracyRate * 100)" status="success" />
        </el-card>

        <el-card shadow="never" class="side-card momentum-card" :class="momentumClass">
          <template #header>节奏反馈</template>
          <div class="momentum-top">
            <div>
              <span class="momentum-label">当前状态</span>
              <strong>{{ momentumLabel }}</strong>
            </div>
            <div class="momentum-ring" :style="{ '--percent': `${Math.round(progress.accuracyRate * 100)}` }">
              <span>{{ Math.round(progress.accuracyRate * 100) }}%</span>
            </div>
          </div>
          <p class="momentum-hint">{{ momentumHint }}</p>
          <div class="momentum-meta">
            <span>历史最佳连对 {{ progress.bestStreak }}</span>
            <span>已完成 {{ progress.completedCount }} 题</span>
          </div>
        </el-card>

        <el-card shadow="never" class="side-card focus-card">
          <template #header>今日目标</template>
          <div class="goal-top">
            <div>
              <span class="goal-label">完成进度</span>
              <strong>{{ targetProgressText }}</strong>
            </div>
            <el-tag :type="goalReached ? 'success' : 'warning'" effect="light">
              {{ goalReached ? '已达成' : '进行中' }}
            </el-tag>
          </div>
          <el-progress :percentage="goalPercent" :status="goalReached ? 'success' : undefined" />
          <p class="goal-hint">{{ goalHint }}</p>
          <div class="goal-actions">
            <button
              v-for="preset in targetPresets"
              :key="preset.id"
              type="button"
              class="goal-chip"
              :class="{ active: preset.id === activeTargetId }"
              @click="setActiveTarget(preset.id)"
            >
              {{ preset.label }}
            </button>
          </div>
        </el-card>

        <el-card v-if="celebrationBanner" shadow="never" class="side-card celebration-card">
          <template #header>状态播报</template>
          <strong>{{ celebrationBanner.title }}</strong>
          <p>{{ celebrationBanner.text }}</p>
        </el-card>

        <el-card shadow="never" class="side-card">
          <template #header>操作提示</template>
          <ul class="tips">
            <li>顺序刷题会按题目顺序推进，便于章节式复习。</li>
            <li>随机刷题会优先抽取未做过题目，适合日常巩固。</li>
            <li>答错的题会自动沉淀到错题本，方便回顾。</li>
            <li>快捷键：<code>Enter</code> 提交/下一题，<code>N</code> 抽下一题，<code>Esc</code> 清空当前答案。</li>
          </ul>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  loadPracticeProgress,
  loadPracticeQuestion,
  loadStudentCourses,
  submitPracticeAnswer,
  type PracticeMode,
  type PracticeProgress,
  type PracticeQuestion,
  type StudentCourse,
  type StudentDataSource,
  type SubmitPracticeResult,
} from '../../api/student'

const route = useRoute()

const courses = ref<StudentCourse[]>([])
const dataSource = ref<StudentDataSource>('api')
const loadingQuestion = ref(false)
const submitting = ref(false)
const question = ref<PracticeQuestion | null>(null)
const result = ref<SubmitPracticeResult | null>(null)

const progress = ref<PracticeProgress>({
  totalAttempted: 0,
  totalCorrect: 0,
  accuracyRate: 0,
  streakCount: 0,
  bestStreak: 0,
  totalWrong: 0,
  todayCount: 0,
  completedCount: 0,
})

type TargetPreset = {
  id: string
  label: string
  count: number
}

const form = reactive({
  courseId: '',
  mode: ((route.query.mode as PracticeMode) || 'SEQUENTIAL') as PracticeMode,
  difficulty: typeof route.query.difficulty === 'string' ? route.query.difficulty : '',
})

const singleAnswer = ref('')
const multipleAnswer = ref<string[]>([])
const textAnswer = ref('')
const activeTargetId = ref<'light' | 'focus' | 'sprint'>('focus')
const lastCelebrationSeed = ref(0)

const targetPresets: TargetPreset[] = [
  { id: 'light', label: '轻量 5 题', count: 5 },
  { id: 'focus', label: '专注 10 题', count: 10 },
  { id: 'sprint', label: '冲刺 20 题', count: 20 },
]

const isSingleChoice = computed(() =>
  question.value ? ['SINGLE_CHOICE', 'TRUE_FALSE'].includes(question.value.type) : false,
)

const activeTarget = computed(
  () => targetPresets.find((item) => item.id === activeTargetId.value) || targetPresets[1],
)

const momentumLabel = computed(() => {
  if (progress.value.streakCount >= 5) return '火力全开'
  if (progress.value.accuracyRate >= 0.8) return '状态在线'
  if (progress.value.totalAttempted === 0) return '准备起步'
  return '继续热身'
})

const momentumHint = computed(() => {
  if (progress.value.streakCount >= 5) return '连续答对表现很好，可以趁状态继续冲一轮更高难度题。'
  if (progress.value.accuracyRate >= 0.8) return '正确率已经很稳，适合保持节奏并逐步扩大覆盖面。'
  if (progress.value.totalAttempted === 0) return '开始答题后，这里会根据你的作答状态实时调整反馈。'
  return '先把正确率拉回到 80% 以上，再去追求更长的连对记录。'
})

const momentumClass = computed(() => {
  if (progress.value.streakCount >= 5) return 'is-hot'
  if (progress.value.accuracyRate >= 0.8) return 'is-steady'
  return 'is-warmup'
})

const goalPercent = computed(() => {
  const percent = Math.round((progress.value.todayCount / activeTarget.value.count) * 100)
  return Math.max(0, Math.min(100, percent))
})

const goalReached = computed(() => progress.value.todayCount >= activeTarget.value.count)

const targetProgressText = computed(() => `${Math.min(progress.value.todayCount, activeTarget.value.count)}/${activeTarget.value.count}`)

const stageTitle = computed(() => {
  if (result.value?.isCorrect && progress.value.streakCount >= 5) return '连对高压区'
  if (form.mode === 'RANDOM' && form.difficulty === 'HARD') return '高难试探段'
  if (form.mode === 'RANDOM') return '随机检索段'
  return '顺序推进段'
})

const stageHint = computed(() => {
  if (result.value?.isCorrect && progress.value.streakCount >= 5) {
    return '你正处在连续答对阶段，适合继续保持节奏，不要频繁切模式。'
  }
  if (form.mode === 'RANDOM' && form.difficulty === 'HARD') {
    return '当前是高难度抽题，建议更重视解析和知识点回看。'
  }
  if (form.mode === 'RANDOM') {
    return '随机模式适合摸底，做完后回到错题本补薄弱点。'
  }
  return '顺序模式更适合章节复习，建议持续完成今天的目标题量。'
})

const goalHint = computed(() => {
  if (goalReached.value) {
    return '今天的目标已经完成，可以切到随机模式做一轮巩固，或者进入错题本回看。'
  }
  if (progress.value.todayCount === 0) {
    return '先完成第一题，系统会根据你的状态继续调整建议。'
  }
  return `距离今日目标还差 ${Math.max(activeTarget.value.count - progress.value.todayCount, 0)} 题。`
})

const nextActionText = computed(() => {
  if (goalReached.value && progress.value.accuracyRate >= 0.8) return '切随机模式拔高'
  if (progress.value.streakCount >= 3) return '继续顺推'
  if (progress.value.accuracyRate < 0.6 && progress.value.totalAttempted >= 3) return '回看解析'
  return '保持当前节奏'
})

const celebrationBanner = computed(() => {
  if (result.value?.isCorrect && progress.value.streakCount > 0 && progress.value.streakCount % 3 === 0) {
    return {
      title: `连续答对 ${progress.value.streakCount} 题`,
      text: '这一段状态不错，建议不要立刻切换课程，趁热继续完成同一轮练习。',
    }
  }
  if (goalReached.value && lastCelebrationSeed.value > 0) {
    return {
      title: '今日目标已达成',
      text: '可以转去随机抽查或错题本，完成从“完成量”到“稳定率”的切换。',
    }
  }
  return null
})

function setActiveTarget(targetId: string) {
  if (targetId === 'light' || targetId === 'focus' || targetId === 'sprint') {
    activeTargetId.value = targetId
  }
}

function typeLabel(type: string) {
  if (type === 'SINGLE_CHOICE') return '单选题'
  if (type === 'MULTIPLE_CHOICE') return '多选题'
  if (type === 'TRUE_FALSE') return '判断题'
  if (type === 'FILL_BLANK') return '填空题'
  return '简答题'
}

function difficultyLabel(difficulty: string) {
  if (difficulty === 'EASY') return '简单'
  if (difficulty === 'HARD') return '困难'
  return '中等'
}

function difficultyTag(difficulty: string) {
  if (difficulty === 'EASY') return 'success'
  if (difficulty === 'HARD') return 'danger'
  return 'warning'
}

function buildAnswer() {
  if (!question.value) return ''

  if (question.value.type === 'MULTIPLE_CHOICE') {
    return [...multipleAnswer.value].sort().join(',')
  }

  if (isSingleChoice.value) {
    return singleAnswer.value
  }

  return textAnswer.value.trim()
}

function resetAnswer() {
  singleAnswer.value = ''
  multipleAnswer.value = []
  textAnswer.value = ''
}

async function refreshProgress() {
  if (!form.courseId) return
  const response = await loadPracticeProgress(form.courseId)
  progress.value = response.data
  dataSource.value = response.source
}

async function loadQuestion() {
  if (!form.courseId) {
    ElMessage.warning('请先选择题库')
    return
  }

  loadingQuestion.value = true
  try {
    result.value = null
    resetAnswer()
    const response = await loadPracticeQuestion({
      courseId: form.courseId,
      mode: form.mode,
      difficulty: form.mode === 'RANDOM' ? form.difficulty || undefined : undefined,
    })
    question.value = response.data
    dataSource.value = response.source
    await refreshProgress()
  } finally {
    loadingQuestion.value = false
  }
}

async function handleSubmit() {
  if (submitting.value || result.value) {
    return
  }

  if (!question.value) {
    ElMessage.warning('请先获取题目')
    return
  }

  const answer = buildAnswer()
  if (!answer) {
    ElMessage.warning('请先完成作答')
    return
  }

  submitting.value = true
  try {
    const currentCourse = courses.value.find((item) => item.id === form.courseId)
    const response = await submitPracticeAnswer(
      {
        courseId: form.courseId,
        courseName: currentCourse?.name,
        questionId: question.value.id,
        answer,
        mode: form.mode,
      },
      question.value,
    )

    result.value = response.data
    progress.value = response.data.progress
    dataSource.value = response.source
    lastCelebrationSeed.value = Date.now()
  } finally {
    submitting.value = false
  }
}

async function handleCourseChange() {
  question.value = null
  result.value = null
  resetAnswer()
  await refreshProgress()
}

function handleModeChange() {
  question.value = null
  result.value = null
  resetAnswer()
}

function onGlobalKeydown(event: KeyboardEvent) {
  const target = event.target as HTMLElement | null
  const tagName = target?.tagName?.toLowerCase()
  if (tagName === 'input' || tagName === 'textarea' || target?.isContentEditable) {
    return
  }

  if (event.key === 'Enter') {
    event.preventDefault()
    if (result.value) {
      void loadQuestion()
      return
    }
    if (question.value && !submitting.value) {
      void handleSubmit()
    }
    return
  }

  if (event.key.toLowerCase() === 'n') {
    event.preventDefault()
    if (!loadingQuestion.value && !submitting.value) {
      void loadQuestion()
    }
    return
  }

  if (event.key === 'Escape' && !result.value && !submitting.value) {
    resetAnswer()
  }
}

onMounted(async () => {
  const courseResult = await loadStudentCourses()
  courses.value = courseResult.data
  dataSource.value = courseResult.source

  if (typeof route.query.courseId === 'string') {
    form.courseId = route.query.courseId
  } else if (courses.value.length > 0) {
    form.courseId = courses.value[0].id
  }

  await refreshProgress()
  window.addEventListener('keydown', onGlobalKeydown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', onGlobalKeydown)
})
</script>

<style scoped>
.practice-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.control-card {
  border: none;
}

.control-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  align-items: end;
}

.action-wrap {
  display: flex;
  justify-content: flex-end;
  align-items: center;
}

.question-card {
  min-height: 560px;
}

.practice-stage {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(220px, 1fr);
  gap: 16px;
  margin-bottom: 22px;
  padding: 18px 20px;
  border-radius: 18px;
  background:
    radial-gradient(circle at top right, rgba(23, 92, 211, 0.12), transparent 34%),
    linear-gradient(135deg, #f8fbff 0%, #ffffff 60%, #eef6ff 100%);
}

.stage-label {
  display: block;
  margin-bottom: 8px;
  color: #64748b;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.stage-copy strong {
  display: block;
  color: #1f2a44;
  font-size: 24px;
}

.stage-copy p {
  margin: 10px 0 0;
  color: #607087;
  line-height: 1.7;
}

.stage-metrics {
  display: grid;
  gap: 12px;
}

.stage-metrics div {
  padding: 14px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: inset 0 0 0 1px rgba(23, 92, 211, 0.08);
}

.stage-metrics span {
  display: block;
  margin-bottom: 8px;
  color: #667085;
  font-size: 13px;
}

.stage-metrics strong {
  color: #1f2a44;
  font-size: 20px;
}

.question-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.head-tag {
  margin-left: 8px;
}

.question-card h2 {
  margin: 0 0 24px;
  font-size: 24px;
  line-height: 1.6;
  color: #1f2a44;
}

.answer-list {
  display: grid;
  gap: 12px;
}

.answer-list :deep(.el-radio),
.answer-list :deep(.el-checkbox) {
  margin-right: 0;
  width: 100%;
}

.text-answer {
  margin-bottom: 20px;
}

.footer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 24px;
}

.analysis-card {
  max-width: 640px;
  margin: 0 auto 16px;
  padding: 18px;
  border-radius: 16px;
  background: #f7f9fc;
  text-align: left;
}

.analysis-card strong {
  display: block;
  margin-bottom: 10px;
}

.analysis-card p {
  margin: 0;
  color: #667085;
  line-height: 1.7;
}

.side-card + .side-card {
  margin-top: 20px;
}

.stat-list {
  display: grid;
  gap: 12px;
  margin-bottom: 16px;
}

.stat-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 0;
  border-bottom: 1px solid #eef2f7;
}

.stat-item:last-child {
  border-bottom: none;
}

.stat-item span {
  color: #667085;
}

.stat-item strong {
  color: #1f2a44;
  font-size: 18px;
}

.tips {
  margin: 0;
  padding-left: 18px;
  color: #667085;
  line-height: 1.8;
}

.tips code {
  padding: 2px 6px;
  border-radius: 999px;
  background: rgba(23, 92, 211, 0.08);
  color: #175cd3;
  font-family: 'Consolas', 'SFMono-Regular', monospace;
}

.momentum-card {
  overflow: hidden;
}

.momentum-card.is-hot {
  background:
    radial-gradient(circle at top right, rgba(245, 158, 11, 0.22), transparent 34%),
    linear-gradient(135deg, #fff8ef 0%, #ffffff 58%, #fff4e5 100%);
}

.momentum-card.is-steady {
  background:
    radial-gradient(circle at top right, rgba(16, 185, 129, 0.18), transparent 34%),
    linear-gradient(135deg, #f2fff8 0%, #ffffff 58%, #ecfff7 100%);
}

.momentum-card.is-warmup {
  background:
    radial-gradient(circle at top right, rgba(59, 130, 246, 0.16), transparent 34%),
    linear-gradient(135deg, #f5f9ff 0%, #ffffff 58%, #eef5ff 100%);
}

.momentum-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.momentum-label {
  display: block;
  margin-bottom: 8px;
  color: #667085;
  font-size: 13px;
}

.momentum-top strong {
  color: #1f2a44;
  font-size: 24px;
}

.momentum-ring {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 74px;
  height: 74px;
  border-radius: 50%;
  background:
    radial-gradient(circle, #ffffff 56%, transparent 57%),
    conic-gradient(#175cd3 calc(var(--percent, 0) * 1%), rgba(23, 92, 211, 0.14) 0);
  box-shadow: inset 0 0 0 1px rgba(23, 92, 211, 0.08);
}

.momentum-ring span {
  color: #175cd3;
  font-weight: 700;
}

.momentum-hint {
  margin: 14px 0 0;
  color: #617087;
  line-height: 1.75;
}

.momentum-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
  color: #667085;
  font-size: 13px;
}

.focus-card {
  background:
    radial-gradient(circle at top right, rgba(245, 158, 11, 0.15), transparent 36%),
    linear-gradient(135deg, #fffaf1 0%, #ffffff 60%, #fff7e7 100%);
}

.goal-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.goal-label {
  display: block;
  margin-bottom: 8px;
  color: #667085;
  font-size: 13px;
}

.goal-top strong {
  color: #1f2a44;
  font-size: 24px;
}

.goal-hint {
  margin: 14px 0 0;
  color: #667085;
  line-height: 1.7;
}

.goal-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.goal-chip {
  padding: 10px 14px;
  border: 1px solid #ead9b3;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.9);
  color: #6b5a2a;
  cursor: pointer;
  transition: 0.2s ease;
}

.goal-chip.active,
.goal-chip:hover {
  border-color: #f59e0b;
  color: #8a4b00;
  transform: translateY(-1px);
}

.celebration-card {
  background:
    radial-gradient(circle at top right, rgba(16, 185, 129, 0.16), transparent 35%),
    linear-gradient(135deg, #effff8 0%, #ffffff 62%, #f0fff9 100%);
}

.celebration-card strong {
  display: block;
  color: #14532d;
  font-size: 20px;
}

.celebration-card p {
  margin: 10px 0 0;
  color: #3f5d52;
  line-height: 1.75;
}

@media (max-width: 1200px) {
  .control-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .practice-stage {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .control-grid {
    grid-template-columns: 1fr;
  }

  .action-wrap {
    justify-content: flex-start;
  }
}
</style>
