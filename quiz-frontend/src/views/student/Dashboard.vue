<template>
  <div class="dashboard">
    <el-alert
      v-if="showDemoAlert"
      type="warning"
      show-icon
      :closable="false"
      title="学生端相关接口尚未全部落地时，会自动回退到演示数据。"
    />

    <el-card shadow="never" class="hero-card">
      <div class="hero-copy">
        <p class="eyebrow">Student Workspace</p>
        <h2>欢迎回来，{{ authStore.realName }}。</h2>
        <p class="subtitle">
          这里展示你的学生端学习概览。当前已按全部课程聚合累计刷题总数，主页面看到的是整体刷题数据，不再只看单个课程。
        </p>
        <div class="hero-status">
          <span class="status-label">学习状态</span>
          <strong>{{ studyStatus.title }}</strong>
          <p>{{ studyStatus.description }}</p>
        </div>
        <el-space wrap>
          <el-button type="primary" size="large" @click="goPractice()">
            进入刷题
          </el-button>
          <el-button size="large" @click="router.push('/wrong-book')">
            查看错题本
          </el-button>
          <el-button size="large" @click="router.push('/my-scores')">
            打开成绩中心
          </el-button>
        </el-space>
      </div>

      <div class="hero-panel">
        <div class="hero-metric">
          <span>当前课程</span>
          <strong>{{ selectedCourse?.name || '待选择' }}</strong>
        </div>
        <div class="hero-metric">
          <span>累计刷题</span>
          <strong>{{ overallPracticeCount }}</strong>
        </div>
        <div class="hero-metric">
          <span>连续答对</span>
          <strong>{{ progress.streakCount }}</strong>
        </div>
      </div>
    </el-card>

    <el-row :gutter="20">
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="今日刷题" :value="progress.todayCount" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="累计答题" :value="overallPracticeCount" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="正确率" :value="accuracyText" />
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="历史最好成绩" :value="bestScore" suffix="分" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="content-row">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header>
            <div class="section-header">
              <span>可用题库</span>
              <el-select v-model="selectedCourseId" placeholder="选择题库" style="width: 220px" @change="handleCourseChange">
                <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
              </el-select>
            </div>
          </template>

          <div class="course-grid">
            <div v-for="course in courses" :key="course.id" class="course-card" :class="{ active: course.id === selectedCourseId }">
              <div>
                <h3>{{ course.name }}</h3>
                <p>{{ course.description || '该题库已接入学生端学习入口。' }}</p>
              </div>
              <div class="course-meta">
                <el-tag size="small" effect="plain">{{ course.code || '未配置编码' }}</el-tag>
                <span>{{ course.questionCount }} 题</span>
              </div>
              <el-button type="primary" plain @click="goPractice(course.id)">
                从该题库开始
              </el-button>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="8">
        <div class="sidebar-stack">
          <el-card shadow="never" class="challenge-card">
            <template #header>快捷挑战</template>
            <div class="challenge-grid">
              <button
                v-for="preset in challengePresets"
                :key="preset.id"
                type="button"
                class="challenge-pill"
                :class="{ active: preset.id === activeChallengeId }"
                @mouseenter="activeChallengeId = preset.id"
                @focus="activeChallengeId = preset.id"
                @click="launchChallenge(preset)"
              >
                <strong>{{ preset.title }}</strong>
                <span>{{ preset.badge }}</span>
              </button>
            </div>

            <div v-if="activeChallenge" class="challenge-preview">
              <span class="preview-label">当前预设</span>
              <strong>{{ activeChallenge.title }}</strong>
              <p>{{ activeChallenge.description }}</p>
              <el-button type="primary" @click="launchChallenge(activeChallenge)">
                按这个节奏开始
              </el-button>
            </div>
          </el-card>

          <el-card shadow="never" class="leaderboard-card">
            <template #header>
              <div class="leaderboard-header">
                <span>我的位置</span>
                <el-radio-group v-model="rankingMode" size="small">
                  <el-radio-button value="practice">刷题榜</el-radio-button>
                  <el-radio-button value="exam">考试榜</el-radio-button>
                </el-radio-group>
              </div>
            </template>

            <div v-if="activeRanking.entries.length > 0" class="leaderboard-content">
              <div class="leaderboard-spotlight">
                <div>
                  <span>{{ rankingMode === 'practice' ? '当前名次' : '最佳名次' }}</span>
                  <strong>{{ activeRanking.currentUserRank ? `#${activeRanking.currentUserRank}` : '未上榜' }}</strong>
                </div>
                <div>
                  <span>{{ rankingMode === 'practice' ? '累计积分' : '最佳成绩' }}</span>
                  <strong>{{ formatRankingScore(activeRanking.currentUserScore) }}</strong>
                </div>
              </div>

              <div class="leaderboard-list">
                <div
                  v-for="entry in activeRanking.entries"
                  :key="`${rankingMode}-${entry.userId}`"
                  class="leaderboard-item"
                  :class="{ active: entry.highlighted }"
                >
                  <div class="leaderboard-rank">#{{ entry.rank }}</div>
                  <div class="leaderboard-user">
                    <strong>{{ entry.realName }}</strong>
                    <span>{{ entry.highlighted ? '你当前所在位置' : entry.username }}</span>
                  </div>
                  <div class="leaderboard-score">{{ formatRankingScore(entry.score) }}</div>
                </div>
              </div>
            </div>

            <el-empty v-else description="还没有形成排行榜数据" />
          </el-card>

          <el-card shadow="never" class="timeline-card">
            <template #header>学习入口</template>
            <div class="timeline-item">
              <strong>刷题页</strong>
              <span>支持顺序 / 随机两种模式，作答后展示答案与解析。</span>
            </div>
            <div class="timeline-item">
              <strong>错题本</strong>
              <span>自动沉淀答错题目，便于回顾和再次练习。</span>
            </div>
            <div class="timeline-item">
              <strong>成绩中心</strong>
              <span>查看考试结果、试卷回顾以及阶段成绩概览。</span>
            </div>
          </el-card>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  loadExamRanking,
  loadPracticeProgress,
  loadPracticeRanking,
  loadScoreRecords,
  loadStudentCourses,
  type PracticeProgress,
  type RankingBoard,
  type StudentCourse,
} from '../../api/student'
import { useAuthStore } from '../../stores/auth'

const authStore = useAuthStore()
const router = useRouter()

const courses = ref<StudentCourse[]>([])
const selectedCourseId = ref('')
const showDemoAlert = ref(false)

const emptyProgress = (): PracticeProgress => ({
  totalAttempted: 0,
  totalCorrect: 0,
  accuracyRate: 0,
  streakCount: 0,
  bestStreak: 0,
  totalWrong: 0,
  todayCount: 0,
  completedCount: 0,
})

const progress = ref<PracticeProgress>(emptyProgress())
const overallProgress = ref<PracticeProgress>(emptyProgress())
const bestScore = ref(0)
const rankingMode = ref<'practice' | 'exam'>('practice')
const practiceRanking = ref<RankingBoard>({
  type: 'practice',
  currentUserRank: null,
  currentUserScore: null,
  entries: [],
})
const examRanking = ref<RankingBoard>({
  type: 'exam',
  currentUserRank: null,
  currentUserScore: null,
  entries: [],
})
type ChallengePreset = {
  id: string
  title: string
  badge: string
  mode: 'SEQUENTIAL' | 'RANDOM'
  description: string
  difficulty?: string
}

const challengePresets: ChallengePreset[] = [
  {
    id: 'steady',
    title: '顺序热身',
    badge: '稳扎稳打',
    mode: 'SEQUENTIAL',
    description: '从当前题库顺序推进，适合按章节完成今天的基础复习。',
  },
  {
    id: 'random',
    title: '随机抽查',
    badge: '状态检验',
    mode: 'RANDOM',
    description: '随机抽题快速摸底，适合课间或晚间做一轮短时检测。',
  },
  {
    id: 'hard',
    title: '高难冲刺',
    badge: '拉高阈值',
    mode: 'RANDOM',
    difficulty: 'HARD',
    description: '直接切到高难度随机题，用来冲击连对和排行榜积分。',
  },
] 
const activeChallengeId = ref('steady')

const selectedCourse = computed(() => courses.value.find((item) => item.id === selectedCourseId.value))
const accuracyText = computed(() => `${Math.round(progress.value.accuracyRate * 100)}%`)
const overallPracticeCount = computed(() => overallProgress.value.totalAttempted)
const activeRanking = computed(() => (rankingMode.value === 'practice' ? practiceRanking.value : examRanking.value))
const activeChallenge = computed(() => challengePresets.find((item) => item.id === activeChallengeId.value) || challengePresets[0])
const studyStatus = computed(() => {
  if (progress.value.streakCount >= 5) {
    return {
      title: '高热状态',
      description: '当前连对较高，建议直接进入同课程高难随机题，趁状态扩大覆盖面。',
    }
  }
  if (progress.value.accuracyRate >= 0.8 && overallPracticeCount.value >= 10) {
    return {
      title: '稳定推进',
      description: '正确率已经进入稳定区间，适合维持顺序推进并定期抽查。',
    }
  }
  if (overallPracticeCount.value === 0) {
    return {
      title: '准备起步',
      description: '建议先从顺序热身开始，用 5 到 10 题建立今天的学习节奏。',
    }
  }
  return {
    title: '回温阶段',
    description: '先把基础正确率拉上来，再切到高难度挑战会更高效。',
  }
})

async function loadCourses() {
  const result = await loadStudentCourses()
  courses.value = result.data
  showDemoAlert.value = showDemoAlert.value || result.source === 'demo'

  if (!selectedCourseId.value && courses.value.length > 0) {
    selectedCourseId.value = courses.value[0].id
  }
}

async function loadCurrentCourseProgress() {
  if (!selectedCourseId.value) return
  const result = await loadPracticeProgress(selectedCourseId.value)
  progress.value = result.data
  showDemoAlert.value = showDemoAlert.value || result.source === 'demo'
}

async function loadOverallProgress() {
  if (courses.value.length === 0) {
    overallProgress.value = emptyProgress()
    return
  }

  const results = await Promise.all(courses.value.map((course) => loadPracticeProgress(course.id)))
  const summary = results.reduce<PracticeProgress>((acc, result) => {
    acc.totalAttempted += result.data.totalAttempted
    acc.totalCorrect += result.data.totalCorrect
    acc.totalWrong += result.data.totalWrong
    acc.todayCount += result.data.todayCount
    acc.completedCount += result.data.completedCount
    acc.bestStreak = Math.max(acc.bestStreak, result.data.bestStreak)
    return acc
  }, emptyProgress())

  summary.accuracyRate = summary.totalAttempted ? summary.totalCorrect / summary.totalAttempted : 0
  overallProgress.value = summary
  showDemoAlert.value = showDemoAlert.value || results.some((result) => result.source === 'demo')
}

async function loadScores() {
  const result = await loadScoreRecords()
  bestScore.value = result.data.reduce((max, item) => Math.max(max, item.totalScore), 0)
  showDemoAlert.value = showDemoAlert.value || result.source === 'demo'
}

async function loadRankings() {
  const [practiceResult, examResult] = await Promise.all([loadPracticeRanking(5), loadExamRanking(5)])
  practiceRanking.value = practiceResult.data
  examRanking.value = examResult.data
  showDemoAlert.value = showDemoAlert.value || practiceResult.source === 'demo' || examResult.source === 'demo'
}

async function handleCourseChange() {
  await loadCurrentCourseProgress()
}

function goPractice(courseId = selectedCourseId.value, extraQuery?: Record<string, string>) {
  router.push({
    path: '/practice',
    query: {
      ...(courseId ? { courseId } : {}),
      ...(extraQuery || {}),
    },
  })
}

function launchChallenge(preset: ChallengePreset) {
  goPractice(selectedCourseId.value, {
    mode: preset.mode,
    ...(preset.difficulty ? { difficulty: preset.difficulty } : {}),
  })
}

function formatRankingScore(value: number | null) {
  if (value == null) return '--'
  return rankingMode.value === 'practice' ? `${Math.round(value)} pts` : `${Math.round(value)} 分`
}

onMounted(async () => {
  await loadCourses()
  await Promise.all([loadCurrentCourseProgress(), loadOverallProgress(), loadScores(), loadRankings()])
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-card {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(280px, 1fr);
  gap: 24px;
  border: none;
  background:
    radial-gradient(circle at top right, rgba(64, 158, 255, 0.16), transparent 38%),
    linear-gradient(135deg, #f5f9ff 0%, #ffffff 55%, #eef4ff 100%);
}

.hero-copy h2 {
  margin: 0 0 12px;
  font-size: 30px;
  color: #1f2a44;
}

.eyebrow {
  margin: 0 0 10px;
  color: #3f6dd8;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.subtitle {
  margin: 0;
  color: #5d6b82;
  line-height: 1.7;
}

.hero-status {
  margin: 18px 0 0;
  padding: 16px 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.84);
  box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.1);
}

.status-label {
  display: block;
  margin-bottom: 8px;
  color: #6d7890;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.hero-status strong {
  display: block;
  color: #1f2a44;
  font-size: 22px;
}

.hero-status p {
  margin: 8px 0 0;
  color: #607087;
  line-height: 1.7;
}

.stat-card {
  text-align: center;
}

.hero-panel {
  display: grid;
  gap: 14px;
  align-content: center;
}

.hero-metric {
  padding: 16px 18px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.86);
  box-shadow: inset 0 0 0 1px rgba(64, 158, 255, 0.1);
}

.hero-metric span {
  display: block;
  margin-bottom: 8px;
  color: #6d7890;
  font-size: 13px;
}

.hero-metric strong {
  font-size: 22px;
  color: #1f2a44;
}

.content-row {
  margin-top: 0;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.course-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 16px;
}

.course-card {
  display: flex;
  min-height: 200px;
  flex-direction: column;
  justify-content: space-between;
  padding: 20px;
  border-radius: 18px;
  background: #f7f9fc;
  border: 1px solid transparent;
  transition: 0.2s ease;
}

.course-card.active {
  border-color: rgba(64, 158, 255, 0.35);
  background: #edf5ff;
}

.course-card h3 {
  margin: 0 0 10px;
}

.course-card p {
  margin: 0;
  color: #667085;
  line-height: 1.6;
}

.course-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 16px 0;
  color: #6d7890;
  font-size: 13px;
}

.timeline-card {
  height: 100%;
}

.sidebar-stack {
  display: grid;
  gap: 20px;
}

.challenge-card,
.leaderboard-card {
  border: none;
}

.challenge-grid {
  display: grid;
  gap: 10px;
}

.challenge-pill {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border: 1px solid #dbe5f2;
  border-radius: 16px;
  background: #fff;
  color: #1f2a44;
  cursor: pointer;
  transition: 0.2s ease;
}

.challenge-pill strong {
  font-size: 15px;
}

.challenge-pill span {
  color: #64748b;
  font-size: 13px;
}

.challenge-pill:hover,
.challenge-pill.active {
  border-color: rgba(23, 92, 211, 0.36);
  transform: translateY(-2px);
  box-shadow: 0 14px 28px rgba(23, 92, 211, 0.1);
}

.challenge-preview {
  margin-top: 14px;
  padding: 18px;
  border-radius: 18px;
  background:
    radial-gradient(circle at top right, rgba(23, 92, 211, 0.12), transparent 36%),
    #f8fbff;
}

.preview-label {
  display: block;
  margin-bottom: 8px;
  color: #64748b;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.challenge-preview strong {
  display: block;
  margin-bottom: 8px;
  color: #1f2a44;
  font-size: 22px;
}

.challenge-preview p {
  margin: 0 0 14px;
  color: #667085;
  line-height: 1.7;
}

.leaderboard-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.leaderboard-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.leaderboard-spotlight {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.leaderboard-spotlight div {
  padding: 16px;
  border-radius: 16px;
  background: #f8fbff;
}

.leaderboard-spotlight span {
  display: block;
  margin-bottom: 8px;
  color: #667085;
  font-size: 13px;
}

.leaderboard-spotlight strong {
  color: #1f2a44;
  font-size: 24px;
}

.leaderboard-list {
  display: grid;
  gap: 10px;
}

.leaderboard-item {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
  padding: 14px 16px;
  border-radius: 16px;
  border: 1px solid #e7edf5;
  background: #fff;
}

.leaderboard-item.active {
  border-color: rgba(12, 166, 120, 0.32);
  background: linear-gradient(135deg, rgba(12, 166, 120, 0.08), rgba(23, 92, 211, 0.04));
}

.leaderboard-rank {
  color: #175cd3;
  font-weight: 700;
}

.leaderboard-user strong {
  display: block;
  color: #1f2a44;
}

.leaderboard-user span {
  color: #667085;
  font-size: 13px;
}

.leaderboard-score {
  color: #1f2a44;
  font-weight: 700;
}

.timeline-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px 0;
  border-bottom: 1px solid #eef2f7;
}

.timeline-item:last-child {
  border-bottom: none;
}

.timeline-item strong {
  color: #1f2a44;
}

.timeline-item span {
  color: #667085;
  line-height: 1.6;
}

@media (max-width: 992px) {
  .hero-card {
    grid-template-columns: 1fr;
  }

  .leaderboard-spotlight {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .leaderboard-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
