<template>
  <div class="scores-page">
    <el-alert
      v-if="isDemo"
      type="warning"
      show-icon
      :closable="false"
      title="成绩中心当前展示的是演示数据，可继续用于验收交互与视觉效果。"
    />

    <el-card shadow="never" class="hero-card">
      <div class="hero-copy">
        <p class="eyebrow">Week 7 Progress</p>
        <h2>{{ report.studentName || '同学' }}的成绩成长报告</h2>
        <p class="subtitle">
          这里不再只展示分数列表，而是把最近考试趋势、知识点画像、薄弱项和优势项收拢到一个视图中。
        </p>
        <div class="hero-tags">
          <span class="hero-tag">{{ performanceLabel }}</span>
          <span class="hero-tag subdued">{{ momentumLabel }}</span>
          <span class="hero-tag subdued">数据源：{{ isDemo ? '演示模式' : '真实接口' }}</span>
        </div>
      </div>

      <div class="hero-spotlight">
        <div class="spotlight-card">
          <span>当前聚焦</span>
          <strong>{{ activeTrend.examName || '等待首场考试' }}</strong>
          <p v-if="activeTrend.examName">
            {{ activeTrend.score }} / {{ activeTrend.fullScore }} 分 · {{ activeTrend.submittedAt }}
          </p>
          <p v-else>完成一次考试后，这里会开始形成你的阶段画像。</p>
        </div>
        <el-button type="primary" plain @click="router.push('/practice')">
          返回刷题
        </el-button>
      </div>
    </el-card>

    <el-row :gutter="20">
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card accent-blue">
          <span class="metric-label">参加考试</span>
          <strong>{{ report.totalExams }}</strong>
          <p>累计考试次数</p>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card accent-green">
          <span class="metric-label">平均分</span>
          <strong>{{ scoreNumber(report.averageScore) }}</strong>
          <p>最高 {{ scoreNumber(report.highestScore) }} 分</p>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card accent-orange">
          <span class="metric-label">及格率</span>
          <strong>{{ scoreNumber(report.passRate) }}%</strong>
          <p>最低 {{ scoreNumber(report.lowestScore) }} 分</p>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :lg="6">
        <el-card shadow="hover" class="metric-card accent-rose">
          <span class="metric-label">知识点覆盖</span>
          <strong>{{ knowledgeStats.length }}</strong>
          <p>{{ report.weakKnowledgePoints.length }} 个待补强</p>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="15">
        <el-card shadow="never" class="trend-card">
          <template #header>
            <div class="section-header">
              <div>
                <span>最近 10 次成绩趋势</span>
                <p>将鼠标悬停在底部节点上，可切换焦点考试。</p>
              </div>
              <div class="trend-actions">
                <div class="section-badge">{{ trendSummary }}</div>
                <el-button size="small" text @click="toggleTrendAutoplay">
                  {{ trendAutoplay ? '停止回放' : '自动回放' }}
                </el-button>
              </div>
            </div>
          </template>

          <div v-if="report.scoreTrends.length > 0" class="trend-board">
            <div class="chart-shell">
              <svg viewBox="0 0 520 220" class="trend-svg" preserveAspectRatio="none">
                <defs>
                  <linearGradient id="trendArea" x1="0%" y1="0%" x2="0%" y2="100%">
                    <stop offset="0%" stop-color="rgba(24, 119, 242, 0.32)" />
                    <stop offset="100%" stop-color="rgba(24, 119, 242, 0)" />
                  </linearGradient>
                </defs>
                <polyline class="chart-area" :points="trendAreaPoints" />
                <polyline class="chart-line" :points="trendPoints" />
                <circle
                  v-for="(point, index) in trendCoordinates"
                  :key="`${point.x}-${point.y}`"
                  :cx="point.x"
                  :cy="point.y"
                  :class="['chart-dot', { active: index === activeTrendIndex }]"
                  r="5"
                />
              </svg>
            </div>

            <div class="trend-pills">
              <button
                v-for="(item, index) in report.scoreTrends"
                :key="`${item.examName}-${item.submittedAt}`"
                type="button"
                class="trend-pill"
                :class="{ active: index === activeTrendIndex }"
                @mouseenter="activeTrendIndex = index"
                @focus="activeTrendIndex = index"
              >
                <span>{{ item.examName }}</span>
                <strong>{{ item.score }} 分</strong>
              </button>
            </div>
          </div>

          <el-empty v-else description="暂无成绩趋势数据" />
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="9">
        <el-card shadow="never" class="knowledge-card">
          <template #header>
            <div class="section-header">
              <div>
                <span>知识点画像</span>
                <p>点击卡片查看具体掌握情况。</p>
              </div>
              <el-radio-group v-model="knowledgeMode" size="small">
                <el-radio-button value="all">全部</el-radio-button>
                <el-radio-button value="weak">薄弱</el-radio-button>
                <el-radio-button value="strong">优势</el-radio-button>
              </el-radio-group>
            </div>
          </template>

          <div v-if="filteredKnowledgeStats.length > 0" class="knowledge-shell">
            <div class="knowledge-list">
              <button
                v-for="item in filteredKnowledgeStats"
                :key="item.knowledgePoint"
                type="button"
                class="knowledge-item"
                :class="{ active: item.knowledgePoint === selectedKnowledgePoint }"
                @click="selectedKnowledgePoint = item.knowledgePoint"
              >
                <div class="knowledge-item-top">
                  <strong>{{ item.knowledgePoint }}</strong>
                  <span>{{ scoreNumber(item.masteryRate) }}%</span>
                </div>
                <div class="knowledge-track">
                  <span class="knowledge-fill" :style="{ width: `${clampPercentage(item.masteryRate)}%` }" />
                </div>
                <small>{{ item.masteryLevel }}</small>
              </button>
            </div>

            <div v-if="selectedKnowledgeStat" class="knowledge-detail">
              <span class="detail-label">当前聚焦</span>
              <h3>{{ selectedKnowledgeStat.knowledgePoint }}</h3>
              <p>{{ selectedKnowledgeStat.masteryLevel }} · 掌握率 {{ scoreNumber(selectedKnowledgeStat.masteryRate) }}%</p>
              <div class="detail-grid">
                <div>
                  <span>关联题数</span>
                  <strong>{{ selectedKnowledgeStat.questionCount }}</strong>
                </div>
                <div>
                  <span>作答次数</span>
                  <strong>{{ selectedKnowledgeStat.attemptedCount }}</strong>
                </div>
                <div>
                  <span>答对次数</span>
                  <strong>{{ selectedKnowledgeStat.correctCount }}</strong>
                </div>
                <div>
                  <span>建议动作</span>
                  <strong>{{ selectedKnowledgeStat.masteryRate >= 85 ? '开始拔高' : '继续巩固' }}</strong>
                </div>
              </div>
            </div>
          </div>

          <el-empty v-else description="当前筛选条件下没有知识点数据" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="insight-card">
          <template #header>学习建议</template>
          <div class="insight-group">
            <div class="insight-block">
              <span class="insight-label">优势知识点</span>
              <div class="tag-group">
                <el-tag
                  v-for="point in report.strongKnowledgePoints"
                  :key="point"
                  type="success"
                  effect="light"
                >
                  {{ point }}
                </el-tag>
                <span v-if="report.strongKnowledgePoints.length === 0" class="empty-tip">暂未形成优势标签</span>
              </div>
            </div>

            <div class="insight-block">
              <span class="insight-label">薄弱知识点</span>
              <div class="tag-group">
                <el-tag
                  v-for="point in report.weakKnowledgePoints"
                  :key="point"
                  type="danger"
                  effect="light"
                >
                  {{ point }}
                </el-tag>
                <span v-if="report.weakKnowledgePoints.length === 0" class="empty-tip">当前没有明显薄弱项</span>
              </div>
            </div>

            <div class="action-card">
              <strong>{{ actionHeadline }}</strong>
              <p>{{ actionDescription }}</p>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header>成绩记录</template>
          <el-table :data="records" border stripe>
            <el-table-column prop="examName" label="考试名称" min-width="220" />
            <el-table-column prop="courseName" label="所属题库" min-width="160" />
            <el-table-column label="总分" width="120">
              <template #default="{ row }">
                {{ row.totalScore }} / {{ row.fullScore }}
              </template>
            </el-table-column>
            <el-table-column prop="objectiveScore" label="客观题" width="100" />
            <el-table-column prop="subjectiveScore" label="主观题" width="100" />
            <el-table-column label="正确率" width="140">
              <template #default="{ row }">
                <el-progress :percentage="Math.round(row.accuracyRate * 100)" :stroke-width="10" />
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="statusTag(row.status)">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="submittedAt" label="提交时间" min-width="180" />
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link :disabled="!row.reviewAvailable" @click="openReview(row)">
                  查看试卷
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  loadScoreRecords,
  loadStudentReport,
  type KnowledgePointStat,
  type ScoreRecord,
  type ScoreTrend,
  type StudentDataSource,
  type StudentReport,
} from '../../api/student'

type KnowledgeMode = 'all' | 'weak' | 'strong'

const router = useRouter()

const records = ref<ScoreRecord[]>([])
const recordsSource = ref<StudentDataSource>('api')
const reportSource = ref<StudentDataSource>('api')
const knowledgeMode = ref<KnowledgeMode>('all')
const selectedKnowledgePoint = ref('')
const activeTrendIndex = ref(0)
const trendAutoplay = ref(false)
let trendTimer: ReturnType<typeof window.setInterval> | null = null

const report = ref<StudentReport>({
  studentId: '',
  studentName: '',
  totalExams: 0,
  averageScore: 0,
  highestScore: 0,
  lowestScore: 0,
  passRate: 0,
  scoreTrends: [],
  knowledgePoints: {},
  weakKnowledgePoints: [],
  strongKnowledgePoints: [],
})

const isDemo = computed(() => recordsSource.value === 'demo' || reportSource.value === 'demo')
const knowledgeStats = computed(() =>
  Object.values(report.value.knowledgePoints).sort((a, b) => b.masteryRate - a.masteryRate),
)

const filteredKnowledgeStats = computed(() => {
  if (knowledgeMode.value === 'weak') {
    return knowledgeStats.value.filter((item) => report.value.weakKnowledgePoints.includes(item.knowledgePoint))
  }
  if (knowledgeMode.value === 'strong') {
    return knowledgeStats.value.filter((item) => report.value.strongKnowledgePoints.includes(item.knowledgePoint))
  }
  return knowledgeStats.value
})

const selectedKnowledgeStat = computed<KnowledgePointStat | null>(() => {
  return filteredKnowledgeStats.value.find((item) => item.knowledgePoint === selectedKnowledgePoint.value) || filteredKnowledgeStats.value[0] || null
})

const activeTrend = computed<ScoreTrend>(() => {
  return report.value.scoreTrends[activeTrendIndex.value] || {
    examName: '',
    score: 0,
    fullScore: 0,
    submittedAt: '',
  }
})

const performanceLabel = computed(() => {
  if (report.value.totalExams === 0) return '等待首考'
  if (report.value.averageScore >= 85) return '稳定领跑'
  if (report.value.averageScore >= 70) return '节奏良好'
  return '需要冲刺'
})

const momentumLabel = computed(() => {
  if (report.value.scoreTrends.length < 2) return '新起点'
  const latest = report.value.scoreTrends[report.value.scoreTrends.length - 1]
  const previous = report.value.scoreTrends[report.value.scoreTrends.length - 2]
  const delta = latest.score - previous.score
  if (delta >= 5) return '成绩上扬'
  if (delta <= -5) return '需要回稳'
  return '稳定输出'
})

const trendSummary = computed(() => {
  if (report.value.scoreTrends.length < 2) return '趋势样本较少'
  const first = report.value.scoreTrends[0]
  const last = report.value.scoreTrends[report.value.scoreTrends.length - 1]
  const delta = scoreNumber(last.score - first.score)
  return delta >= 0 ? `较首场提升 ${delta} 分` : `较首场回落 ${Math.abs(delta)} 分`
})

const actionHeadline = computed(() => {
  if (report.value.weakKnowledgePoints.length > 0) {
    return `先补 ${report.value.weakKnowledgePoints[0]}，再做一次针对练习`
  }
  if (report.value.strongKnowledgePoints.length > 0) {
    return `继续拔高 ${report.value.strongKnowledgePoints[0]}，尝试更高难度题目`
  }
  return '先完成一次考试，系统才能生成更具体的学习建议'
})

const actionDescription = computed(() => {
  if (report.value.weakKnowledgePoints.length > 0) {
    return '薄弱项建议优先回到刷题页做定向练习，再用下一次考试验证是否回升。'
  }
  if (report.value.strongKnowledgePoints.length > 0) {
    return '优势项已经成型，可以把更多时间分配给综合题或主观题。'
  }
  return '当前数据量不足，建议先继续完成练习与考试闭环。'
})

const trendCoordinates = computed(() => {
  const trends = report.value.scoreTrends
  if (trends.length === 0) return []

  const width = 520
  const height = 220
  const paddingX = 26
  const paddingTop = 18
  const paddingBottom = 28

  return trends.map((item, index) => {
    const ratio = item.fullScore > 0 ? item.score / item.fullScore : 0
    const x =
      trends.length === 1
        ? width / 2
        : paddingX + ((width - paddingX * 2) * index) / Math.max(trends.length - 1, 1)
    const y = paddingTop + (height - paddingTop - paddingBottom) * (1 - ratio)
    return { x, y }
  })
})

const trendPoints = computed(() => trendCoordinates.value.map((point) => `${point.x},${point.y}`).join(' '))
const trendAreaPoints = computed(() => {
  if (trendCoordinates.value.length === 0) return ''
  const first = trendCoordinates.value[0]
  const last = trendCoordinates.value[trendCoordinates.value.length - 1]
  return [
    `${first.x},192`,
    ...trendCoordinates.value.map((point) => `${point.x},${point.y}`),
    `${last.x},192`,
  ].join(' ')
})

function scoreNumber(value: number) {
  return Math.round(value * 100) / 100
}

function clampPercentage(value: number) {
  return Math.min(100, Math.max(0, Math.round(value)))
}

function statusLabel(status: string) {
  if (status === 'IN_PROGRESS') return '进行中'
  if (status === 'SUBMITTED') return '待批改'
  return '已出分'
}

function statusTag(status: string) {
  if (status === 'IN_PROGRESS') return 'warning'
  if (status === 'SUBMITTED') return ''
  return 'success'
}

function openReview(record: ScoreRecord) {
  if (!record.reviewAvailable) return
  router.push({ name: 'ScoreReview', params: { scoreId: record.id } })
}

function stopTrendAutoplay() {
  if (trendTimer != null) {
    window.clearInterval(trendTimer)
    trendTimer = null
  }
  trendAutoplay.value = false
}

function startTrendAutoplay() {
  if (report.value.scoreTrends.length < 2) return
  stopTrendAutoplay()
  trendAutoplay.value = true
  trendTimer = window.setInterval(() => {
    activeTrendIndex.value = (activeTrendIndex.value + 1) % report.value.scoreTrends.length
  }, 1800)
}

function toggleTrendAutoplay() {
  if (trendAutoplay.value) {
    stopTrendAutoplay()
    return
  }
  startTrendAutoplay()
}

watch(filteredKnowledgeStats, (value) => {
  if (value.length === 0) {
    selectedKnowledgePoint.value = ''
    return
  }

  const exists = value.some((item) => item.knowledgePoint === selectedKnowledgePoint.value)
  if (!exists) {
    selectedKnowledgePoint.value = value[0].knowledgePoint
  }
}, { immediate: true })

watch(
  () => report.value.scoreTrends.length,
  (length) => {
    activeTrendIndex.value = length > 0 ? length - 1 : 0
    if (length < 2) {
      stopTrendAutoplay()
    }
  },
  { immediate: true },
)

onMounted(async () => {
  const [recordResult, reportResult] = await Promise.all([loadScoreRecords(), loadStudentReport()])
  records.value = recordResult.data
  recordsSource.value = recordResult.source
  report.value = reportResult.data
  reportSource.value = reportResult.source
})

onUnmounted(() => {
  stopTrendAutoplay()
})
</script>

<style scoped>
.scores-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-card {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(320px, 1fr);
  gap: 24px;
  border: none;
  background:
    radial-gradient(circle at top right, rgba(64, 158, 255, 0.2), transparent 34%),
    radial-gradient(circle at bottom left, rgba(87, 197, 182, 0.18), transparent 30%),
    linear-gradient(135deg, #f4f8ff 0%, #ffffff 55%, #eef7ff 100%);
}

.hero-copy h2 {
  margin: 0 0 12px;
  font-size: 30px;
  color: #17324d;
}

.eyebrow {
  margin: 0 0 10px;
  color: #1662d4;
  font-size: 12px;
  letter-spacing: 0.16em;
  text-transform: uppercase;
}

.subtitle {
  margin: 0;
  color: #5f6f87;
  line-height: 1.75;
}

.hero-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 18px;
}

.hero-tag {
  display: inline-flex;
  align-items: center;
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(23, 92, 211, 0.1);
  color: #175cd3;
  font-size: 13px;
  font-weight: 600;
}

.hero-tag.subdued {
  background: rgba(255, 255, 255, 0.7);
  color: #4b617d;
}

.hero-spotlight {
  display: grid;
  align-content: space-between;
  gap: 16px;
}

.spotlight-card {
  padding: 20px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.88);
  box-shadow: inset 0 0 0 1px rgba(23, 92, 211, 0.08);
}

.spotlight-card span {
  display: block;
  margin-bottom: 10px;
  color: #6b7280;
  font-size: 13px;
}

.spotlight-card strong {
  display: block;
  margin-bottom: 8px;
  color: #17324d;
  font-size: 22px;
  line-height: 1.3;
}

.spotlight-card p {
  margin: 0;
  color: #66778f;
  line-height: 1.7;
}

.metric-card {
  border: none;
  min-height: 152px;
  overflow: hidden;
  background: #fff;
}

.metric-card :deep(.el-card__body) {
  display: flex;
  height: 100%;
  flex-direction: column;
  justify-content: space-between;
}

.metric-card strong {
  font-size: 36px;
  line-height: 1;
}

.metric-card p {
  margin: 0;
  color: #607085;
}

.metric-label {
  color: #6a7488;
  font-size: 13px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.accent-blue {
  background: linear-gradient(180deg, rgba(23, 92, 211, 0.08), #fff 60%);
}

.accent-blue strong {
  color: #175cd3;
}

.accent-green {
  background: linear-gradient(180deg, rgba(12, 166, 120, 0.08), #fff 60%);
}

.accent-green strong {
  color: #0ca678;
}

.accent-orange {
  background: linear-gradient(180deg, rgba(242, 153, 74, 0.1), #fff 60%);
}

.accent-orange strong {
  color: #d97706;
}

.accent-rose {
  background: linear-gradient(180deg, rgba(208, 77, 107, 0.1), #fff 60%);
}

.accent-rose strong {
  color: #c2416c;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-header span {
  color: #17324d;
  font-weight: 700;
}

.section-header p {
  margin: 4px 0 0;
  color: #6a7488;
  font-size: 13px;
}

.section-badge {
  padding: 8px 12px;
  border-radius: 999px;
  background: #edf5ff;
  color: #175cd3;
  font-size: 13px;
  font-weight: 600;
}

.trend-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.trend-card,
.knowledge-card,
.insight-card {
  border: none;
  height: 100%;
}

.trend-board {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.chart-shell {
  padding: 14px 12px 4px;
  border-radius: 20px;
  background:
    linear-gradient(180deg, rgba(24, 119, 242, 0.05), rgba(24, 119, 242, 0.01)),
    #f8fbff;
}

.trend-svg {
  width: 100%;
  height: 220px;
}

.chart-area {
  fill: url(#trendArea);
  stroke: none;
}

.chart-line {
  fill: none;
  stroke: #1877f2;
  stroke-width: 4;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.chart-dot {
  fill: #fff;
  stroke: #1877f2;
  stroke-width: 3;
  transition: transform 0.2s ease, fill 0.2s ease;
}

.chart-dot.active {
  fill: #1877f2;
  transform: scale(1.12);
}

.trend-pills {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 12px;
}

.trend-pill {
  display: flex;
  min-height: 76px;
  flex-direction: column;
  justify-content: space-between;
  padding: 14px;
  border: 1px solid #d8e4f5;
  border-radius: 16px;
  background: #fff;
  color: #17324d;
  cursor: pointer;
  transition: 0.2s ease;
}

.trend-pill:hover,
.trend-pill.active {
  border-color: rgba(23, 92, 211, 0.42);
  transform: translateY(-2px);
  box-shadow: 0 14px 30px rgba(23, 92, 211, 0.12);
}

.trend-pill span {
  color: #66778f;
  font-size: 13px;
  line-height: 1.5;
  text-align: left;
}

.trend-pill strong {
  font-size: 20px;
  text-align: left;
}

.knowledge-shell {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.knowledge-list {
  display: grid;
  gap: 12px;
}

.knowledge-item {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px 16px;
  border: 1px solid #dce6f5;
  border-radius: 16px;
  background: #fff;
  color: #17324d;
  cursor: pointer;
  transition: 0.2s ease;
}

.knowledge-item:hover,
.knowledge-item.active {
  border-color: rgba(12, 166, 120, 0.36);
  background: #f5fffb;
  transform: translateY(-2px);
}

.knowledge-item-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.knowledge-item-top strong {
  font-size: 15px;
}

.knowledge-item-top span,
.knowledge-item small {
  color: #66778f;
}

.knowledge-track {
  height: 10px;
  overflow: hidden;
  border-radius: 999px;
  background: #edf2f7;
}

.knowledge-fill {
  display: block;
  height: 100%;
  border-radius: inherit;
  background: linear-gradient(90deg, #28c0aa 0%, #1e9dd8 100%);
}

.knowledge-detail {
  padding: 20px;
  border-radius: 20px;
  background:
    radial-gradient(circle at top right, rgba(40, 192, 170, 0.14), transparent 34%),
    #f8fbff;
}

.detail-label {
  color: #4f6a84;
  font-size: 12px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.knowledge-detail h3 {
  margin: 10px 0 8px;
  color: #17324d;
  font-size: 24px;
}

.knowledge-detail p {
  margin: 0 0 16px;
  color: #61748b;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.detail-grid div {
  padding: 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.86);
}

.detail-grid span {
  display: block;
  margin-bottom: 6px;
  color: #66778f;
  font-size: 13px;
}

.detail-grid strong {
  color: #17324d;
  line-height: 1.5;
}

.insight-group {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.insight-block {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.insight-label {
  color: #17324d;
  font-weight: 700;
}

.tag-group {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.empty-tip {
  color: #7b8797;
  font-size: 14px;
}

.action-card {
  padding: 18px;
  border-radius: 18px;
  background:
    linear-gradient(135deg, rgba(23, 92, 211, 0.08), rgba(12, 166, 120, 0.08)),
    #fff;
}

.action-card strong {
  display: block;
  margin-bottom: 10px;
  color: #17324d;
}

.action-card p {
  margin: 0;
  color: #63748a;
  line-height: 1.75;
}

@media (max-width: 1200px) {
  .hero-card {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .section-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .trend-actions {
    width: 100%;
    justify-content: space-between;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
