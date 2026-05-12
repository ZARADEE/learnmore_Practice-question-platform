<template>
  <div class="dashboard">
    <el-card shadow="never" class="hero-card">
      <div class="hero-content">
        <div>
          <p class="eyebrow">Teacher Console</p>
          <h2>教师端管理总览</h2>
          <p>这里聚合了本周教学运营需要关注的基础规模、课堂榜单和复盘入口，方便教师快速切入数据分析场景。</p>
        </div>
        <div class="hero-actions">
          <div class="hero-panel">
            <span>复习重点</span>
            <strong>考试复盘 + 题目质检</strong>
            <p>从单纯管理数据，切换到分析教学反馈。</p>
          </div>
          <el-button type="primary" size="large" @click="router.push('/admin/analytics')">
            打开成绩分析
          </el-button>
        </div>
      </div>
    </el-card>

    <el-row :gutter="20">
      <el-col :xs="12" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="用户总数" :value="stats.users" />
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="题目总数" :value="stats.questions" />
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="试卷总数" :value="stats.exams" />
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="12" :lg="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="题库分类总数" :value="stats.courses" />
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header>快捷操作</template>
      <el-space wrap class="quick-actions">
        <el-button type="primary" size="large" @click="router.push('/admin/questions')">
          题库管理
        </el-button>
        <el-button size="large" @click="router.push('/admin/exams')">
          试卷管理
        </el-button>
        <el-button type="success" size="large" @click="router.push('/admin/analytics')">
          成绩分析
        </el-button>
        <el-button size="large" @click="router.push('/admin/courses')">
          分类管理
        </el-button>
        <el-button size="large" @click="router.push('/admin/users')">
          用户管理
        </el-button>
      </el-space>
    </el-card>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="14">
        <el-card shadow="never" class="ranking-card">
          <template #header>
            <div class="panel-header">
              <span>课堂榜单</span>
              <el-radio-group v-model="rankingMode" size="small">
                <el-radio-button value="practice">刷题积分</el-radio-button>
                <el-radio-button value="exam">考试成绩</el-radio-button>
              </el-radio-group>
            </div>
          </template>

          <div v-if="activeRanking.entries.length > 0" class="ranking-list">
            <button
              v-for="entry in activeRanking.entries"
              :key="`${rankingMode}-${entry.userId}`"
              type="button"
              class="ranking-item"
              :class="{ active: entry.userId === activeLeaderId }"
              @click="activeLeaderId = entry.userId"
            >
              <div class="ranking-index">#{{ entry.rank }}</div>
              <div class="ranking-user">
                <strong>{{ entry.realName }}</strong>
                <span>{{ entry.username }}</span>
              </div>
              <div class="ranking-score">
                {{ rankingMode === 'practice' ? `${Math.round(entry.score)} pts` : `${Math.round(entry.score)} 分` }}
              </div>
            </button>
          </div>

          <el-empty v-else description="排行榜还没有形成数据" />
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="10">
        <el-card shadow="never" class="teaching-card">
          <template #header>教学提示</template>

          <div v-if="activeLeader" class="teaching-content">
            <span class="teaching-label">当前聚焦</span>
            <h3>{{ activeLeader.realName }}</h3>
            <p>{{ activeLeader.username }} · {{ rankingMode === 'practice' ? '刷题节奏榜' : '考试成绩榜' }}</p>

            <div class="teaching-grid">
              <div>
                <span>当前名次</span>
                <strong>#{{ activeLeader.rank }}</strong>
              </div>
              <div>
                <span>核心指标</span>
                <strong>{{ activeLeaderMetric }}</strong>
              </div>
            </div>

            <div class="teaching-note">
              <strong>{{ teachingHeadline }}</strong>
              <p>{{ teachingDescription }}</p>
            </div>
          </div>

          <el-empty v-else description="等待榜单样本" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  countCourses,
  countExams,
  countQuestions,
  countUsers,
  getExamRanking,
  getPracticeRanking,
  type RankingBoard,
} from '../../api/admin'

const router = useRouter()

const stats = reactive({
  users: 0,
  questions: 0,
  exams: 0,
  courses: 0,
})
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
const activeLeaderId = ref('')

const activeRanking = computed(() => (rankingMode.value === 'practice' ? practiceRanking.value : examRanking.value))
const activeLeader = computed(() => {
  return activeRanking.value.entries.find((item) => item.userId === activeLeaderId.value) || activeRanking.value.entries[0] || null
})
const activeLeaderMetric = computed(() => {
  if (!activeLeader.value) return '--'
  return rankingMode.value === 'practice'
    ? `${Math.round(activeLeader.value.score)} pts`
    : `${Math.round(activeLeader.value.score)} 分`
})
const teachingHeadline = computed(() => {
  if (!activeLeader.value) return '等待榜单形成后再给出建议'
  if (rankingMode.value === 'practice') {
    return activeLeader.value.rank <= 2 ? '可邀请这位学生分享解题节奏' : '适合观察其是否存在练习断层'
  }
  return activeLeader.value.rank <= 2 ? '可作为阶段性范例进行讲评' : '建议结合试卷分析继续定位失分点'
})
const teachingDescription = computed(() => {
  if (!activeLeader.value) return '当前没有可用样本。'
  if (rankingMode.value === 'practice') {
    return activeLeader.value.rank <= 2
      ? '刷题积分靠前，通常意味着持续性和正确率都较稳定，适合在课堂上拆解其复习方法。'
      : '如果积分处在中后段，可以切到成绩分析页继续查看其薄弱知识点和错误高发题。'
  }
  return activeLeader.value.rank <= 2
    ? '考试表现稳定，适合从答题路径、主观题组织方式和时间分配上提炼经验。'
    : '如果考试分不高，建议优先看风险题与知识点热力，确定是基础失分还是分层问题。'
})

async function loadStats() {
  const [usersRes, questionsRes, examsRes, coursesRes] = await Promise.all([
    countUsers(),
    countQuestions(),
    countExams(),
    countCourses(),
  ])

  stats.users = usersRes.data
  stats.questions = questionsRes.data
  stats.exams = examsRes.data
  stats.courses = coursesRes.data
}

async function loadRankings() {
  const [practiceRes, examRes] = await Promise.all([getPracticeRanking(5), getExamRanking(5)])
  practiceRanking.value = practiceRes.data
  examRanking.value = examRes.data
}

watch(activeRanking, (value) => {
  activeLeaderId.value = value.entries[0]?.userId || ''
}, { immediate: true })

onMounted(() => {
  void Promise.all([loadStats(), loadRankings()])
})
</script>

<style scoped>
.dashboard {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-card {
  border: none;
  background:
    radial-gradient(circle at top right, rgba(15, 98, 254, 0.16), transparent 36%),
    radial-gradient(circle at bottom left, rgba(30, 160, 133, 0.14), transparent 32%),
    linear-gradient(135deg, #f4f8ff 0%, #ffffff 58%, #eef8f4 100%);
}

.hero-content {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(280px, 1fr);
  gap: 24px;
}

.eyebrow {
  margin: 0 0 10px;
  color: #175cd3;
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.hero-card h2 {
  margin: 0 0 10px;
  color: #17324d;
  font-size: 30px;
}

.hero-card p {
  margin: 0;
  color: #5f6f87;
  line-height: 1.75;
}

.hero-actions {
  display: grid;
  align-content: space-between;
  gap: 16px;
}

.hero-panel {
  padding: 20px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.86);
  box-shadow: inset 0 0 0 1px rgba(23, 92, 211, 0.08);
}

.hero-panel span {
  display: block;
  margin-bottom: 8px;
  color: #667085;
  font-size: 13px;
}

.hero-panel strong {
  display: block;
  margin-bottom: 8px;
  color: #17324d;
  font-size: 22px;
}

.stat-card {
  text-align: center;
}

.quick-actions {
  width: 100%;
}

.ranking-card,
.teaching-card {
  border: none;
  height: 100%;
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.ranking-list {
  display: grid;
  gap: 12px;
}

.ranking-item {
  display: grid;
  grid-template-columns: 52px minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
  padding: 14px 16px;
  border: 1px solid #dbe5f2;
  border-radius: 16px;
  background: #fff;
  cursor: pointer;
  transition: 0.2s ease;
  text-align: left;
}

.ranking-item:hover,
.ranking-item.active {
  border-color: rgba(23, 92, 211, 0.38);
  transform: translateY(-2px);
  box-shadow: 0 14px 30px rgba(23, 92, 211, 0.1);
}

.ranking-index {
  color: #175cd3;
  font-weight: 700;
}

.ranking-user strong {
  display: block;
  color: #17324d;
}

.ranking-user span {
  color: #667085;
  font-size: 13px;
}

.ranking-score {
  color: #17324d;
  font-weight: 700;
}

.teaching-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.teaching-label {
  color: #64748b;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.teaching-card h3 {
  margin: 0;
  color: #17324d;
  font-size: 28px;
}

.teaching-card p {
  margin: -6px 0 0;
  color: #617087;
  line-height: 1.7;
}

.teaching-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.teaching-grid div {
  padding: 16px;
  border-radius: 16px;
  background: #f8fbff;
}

.teaching-grid span {
  display: block;
  margin-bottom: 8px;
  color: #667085;
  font-size: 13px;
}

.teaching-grid strong {
  color: #17324d;
  font-size: 22px;
}

.teaching-note {
  padding: 18px;
  border-radius: 18px;
  background:
    radial-gradient(circle at top right, rgba(12, 166, 120, 0.12), transparent 34%),
    linear-gradient(135deg, rgba(23, 92, 211, 0.08), rgba(12, 166, 120, 0.08));
}

.teaching-note strong {
  display: block;
  margin-bottom: 10px;
  color: #17324d;
}

.teaching-note p {
  margin: 0;
}

@media (max-width: 900px) {
  .hero-content {
    grid-template-columns: 1fr;
  }

  .panel-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .teaching-grid {
    grid-template-columns: 1fr;
  }
}
</style>
