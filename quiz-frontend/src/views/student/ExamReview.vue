<template>
  <div class="review-page">
    <el-page-header content="试卷回顾" @back="router.push('/my-scores')" />

    <el-card v-loading="loading" shadow="never" class="summary-card">
      <template v-if="review">
        <div class="summary-header">
          <div>
            <p class="eyebrow">Exam Review</p>
            <h2>{{ review.name }}</h2>
            <p>{{ review.courseName }} · {{ review.questionCount }} 题 · {{ review.duration }} 分钟</p>
          </div>
          <el-space wrap>
            <el-tag type="success">{{ review.totalScore }} 分</el-tag>
            <el-tag type="info">{{ review.generationMode === 'AUTO' ? '智能组卷' : '手动组卷' }}</el-tag>
            <el-tag type="warning">{{ statusLabel(review.status) }}</el-tag>
          </el-space>
        </div>

        <div class="question-list">
          <div v-for="question in review.questions" :key="question.questionId" class="question-card">
            <div class="question-header">
              <div class="question-title">
                <span class="question-order">{{ question.sortOrder }}.</span>
                <span>{{ question.content }}</span>
              </div>
              <el-space>
                <el-tag size="small">{{ typeLabel(question.type) }}</el-tag>
                <el-tag size="small" type="warning">{{ difficultyLabel(question.difficulty) }}</el-tag>
                <el-tag size="small" :type="question.correct === true ? 'success' : question.correct === false ? 'danger' : 'info'">
                  {{ correctnessLabel(question.correct) }}
                </el-tag>
              </el-space>
            </div>

            <div v-if="question.options.length" class="options">
              <div v-for="option in question.options" :key="`${question.questionId}-${option.key}`" class="option">
                <span class="option-key">{{ option.key }}.</span>
                <span>{{ option.content }}</span>
              </div>
            </div>

            <div class="answer-block">
              <div><strong>你的答案：</strong>{{ question.studentAnswer || '暂无作答记录' }}</div>
              <div><strong>得分：</strong>{{ question.awardedScore ?? 0 }} / {{ question.score }}</div>
              <div><strong>正确答案：</strong>{{ question.answer || '当前未提供答案' }}</div>
              <div><strong>解析：</strong>{{ question.answerAnalysis || '暂无解析' }}</div>
            </div>
          </div>
        </div>
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { loadScoreReview, type ScoreReview } from '../../api/student'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const review = ref<ScoreReview | null>(null)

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

function correctnessLabel(correct?: boolean) {
  if (correct === true) return '回答正确'
  if (correct === false) return '回答错误'
  return '待确认'
}

function statusLabel(status: string) {
  if (status === 'PUBLISHED') return '已发布'
  if (status === 'COMPLETED') return '已完成'
  if (status === 'GRADED') return '已出分'
  return '草稿'
}

async function loadReview() {
  const scoreId = String(route.params.scoreId || '')
  if (!scoreId) {
    router.replace('/my-scores')
    return
  }

  loading.value = true
  try {
    const result = await loadScoreReview(scoreId)
    review.value = result.data
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载试卷回顾失败')
    router.replace('/my-scores')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadReview()
})
</script>

<style scoped>
.review-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.summary-card {
  border: none;
}

.summary-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.summary-header h2 {
  margin: 6px 0 10px;
  color: #101828;
}

.summary-header p {
  margin: 0;
  color: #667085;
}

.eyebrow {
  margin: 0;
  color: #175cd3;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  font-size: 12px;
}

.question-list {
  margin-top: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.question-card {
  border: 1px solid #e4e7ec;
  border-radius: 14px;
  padding: 16px;
  background:
    linear-gradient(180deg, rgba(23, 92, 211, 0.04), transparent 65%),
    #fff;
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
  color: #101828;
  line-height: 1.7;
}

.question-order {
  font-weight: 700;
}

.options {
  margin-top: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.option {
  display: flex;
  gap: 8px;
  color: #475467;
}

.option-key {
  font-weight: 700;
}

.answer-block {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: #344054;
  line-height: 1.7;
}

@media (max-width: 900px) {
  .summary-header,
  .question-header {
    flex-direction: column;
  }
}
</style>
