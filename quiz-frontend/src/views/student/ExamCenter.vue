<template>
  <div class="exam-center">
    <el-card shadow="never" class="hero-card">
      <div>
        <p class="eyebrow">Week 6 Online Exam</p>
        <h2>在线考试中心</h2>
        <p>
          第六周开发事项已经接入学生端闭环。这里可以查看已发布试卷、进入考试、交卷后前往成绩中心查看结果。
        </p>
      </div>
      <el-space wrap>
        <el-button @click="router.push('/my-scores')">成绩中心</el-button>
        <el-button type="primary" :loading="loading" @click="loadExams">刷新列表</el-button>
      </el-space>
    </el-card>

    <el-row :gutter="20">
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card">
          <el-statistic title="可参加考试" :value="pendingCount" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card">
          <el-statistic title="已提交考试" :value="submittedCount" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card">
          <el-statistic title="平均得分" :value="averageScore" suffix="分" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card">
          <el-statistic title="待批改" :value="submittedPendingCount" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" v-loading="loading">
      <template #header>已发布试卷</template>

      <el-empty v-if="!loading && exams.length === 0" description="当前还没有可参加的考试" />

      <div v-else class="exam-grid">
        <article v-for="exam in exams" :key="exam.id" class="exam-card">
          <div class="exam-header">
            <div>
              <h3>{{ exam.name }}</h3>
              <p>{{ exam.courseName }} · {{ exam.questionCount }} 题 · {{ exam.duration }} 分钟</p>
            </div>
            <el-tag :type="exam.submitted ? statusTag(exam.resultStatus) : 'success'">
              {{ exam.submitted ? statusLabel(exam.resultStatus) : '可参加' }}
            </el-tag>
          </div>

          <div class="exam-meta">
            <span>总分 {{ exam.totalScore }} 分</span>
            <span v-if="exam.submitted && exam.score != null">得分 {{ exam.score }} 分</span>
            <span v-else>尚未提交</span>
          </div>

          <div class="section-list">
            <el-tag v-for="section in exam.sections" :key="`${exam.id}-${section.type}`" size="small" effect="plain">
              {{ typeLabel(section.type) }} {{ section.count }} 题
            </el-tag>
          </div>

          <div class="exam-footer">
            <span class="time-text" v-if="exam.submittedAt">提交于 {{ exam.submittedAt }}</span>
            <span class="time-text" v-else>发布后可直接进入考试</span>

            <el-space wrap>
              <el-button
                v-if="!exam.submitted && exam.status === 'PUBLISHED'"
                type="primary"
                @click="startExam(exam.id)"
              >
                开始考试
              </el-button>
              <el-button
                v-else-if="exam.submitted && exam.resultStatus === 'GRADED' && exam.resultId"
                type="primary"
                plain
                @click="router.push({ name: 'ScoreReview', params: { scoreId: exam.resultId } })"
              >
                查看试卷
              </el-button>
              <el-button v-else-if="exam.submitted" plain @click="router.push('/my-scores')">前往成绩中心</el-button>
            </el-space>
          </div>
        </article>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loadStudentExams, type StudentExamItem } from '../../api/student'

const router = useRouter()

const loading = ref(false)
const exams = ref<StudentExamItem[]>([])

const pendingCount = computed(() => exams.value.filter((item) => !item.submitted).length)
const submittedCount = computed(() => exams.value.filter((item) => item.submitted).length)
const submittedPendingCount = computed(() => exams.value.filter((item) => item.resultStatus === 'SUBMITTED').length)
const averageScore = computed(() => {
  const finished = exams.value.filter((item) => item.submitted && item.score != null)
  if (finished.length === 0) return 0
  return Math.round(finished.reduce((sum, item) => sum + Number(item.score || 0), 0) / finished.length)
})

function typeLabel(type: string) {
  if (type === 'MULTIPLE_CHOICE') return '多选题'
  if (type === 'TRUE_FALSE') return '判断题'
  if (type === 'FILL_BLANK') return '填空题'
  if (type === 'SHORT_ANSWER') return '简答题'
  return '单选题'
}

function statusLabel(status?: string) {
  if (status === 'SUBMITTED') return '待批改'
  if (status === 'IN_PROGRESS') return '进行中'
  return '已完成'
}

function statusTag(status?: string) {
  if (status === 'SUBMITTED') return 'warning'
  if (status === 'IN_PROGRESS') return ''
  return 'success'
}

function enterFullscreen() {
  const elem = document.documentElement
  if (elem.requestFullscreen) {
    return elem.requestFullscreen()
  } else if ((elem as any).webkitRequestFullscreen) {
    return (elem as any).webkitRequestFullscreen()
  } else if ((elem as any).msRequestFullscreen) {
    return (elem as any).msRequestFullscreen()
  }
  return Promise.reject(new Error('Fullscreen API not supported'))
}

async function startExam(examId: string) {
  try {
    // 先尝试进入全屏
    await enterFullscreen()
    ElMessage.success('已进入全屏模式')
  } catch (error) {
    console.warn('无法自动进入全屏:', error)
    ElMessage.warning('请手动按 F11 进入全屏模式')
  }

  // 然后跳转到考试页面
  router.push({ name: 'StudentExamView', params: { examId } })
}

async function loadExams() {
  loading.value = true
  try {
    exams.value = await loadStudentExams()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载考试列表失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadExams()
})
</script>

<style scoped>
.exam-center {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  border: none;
  background:
    radial-gradient(circle at top right, rgba(64, 158, 255, 0.16), transparent 40%),
    linear-gradient(135deg, #f5f9ff 0%, #ffffff 55%, #eef4ff 100%);
}

.hero-card h2 {
  margin: 0 0 10px;
  color: #1f2a44;
}

.hero-card p {
  margin: 0;
  color: #667085;
  line-height: 1.7;
}

.eyebrow {
  margin: 0 0 8px;
  color: #3f6dd8;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.metric-card {
  text-align: center;
}

.exam-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 16px;
}

.exam-card {
  display: flex;
  min-height: 220px;
  flex-direction: column;
  justify-content: space-between;
  gap: 16px;
  padding: 20px;
  border-radius: 18px;
  background:
    linear-gradient(180deg, rgba(64, 158, 255, 0.04), transparent 65%),
    #fff;
  border: 1px solid #e8eef7;
}

.exam-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.exam-header h3 {
  margin: 0 0 8px;
  color: #1f2a44;
}

.exam-header p,
.time-text,
.exam-meta {
  margin: 0;
  color: #667085;
  line-height: 1.6;
}

.exam-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 14px;
}

.section-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.exam-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

@media (max-width: 900px) {
  .hero-card,
  .exam-footer,
  .exam-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
