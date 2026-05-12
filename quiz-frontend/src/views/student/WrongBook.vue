<template>
  <div class="wrong-book-page">
    <el-alert
      v-if="dataSource === 'demo'"
      type="warning"
      show-icon
      :closable="false"
      title="错题本接口尚未落地，当前展示的是刷题页自动沉淀的演示数据。"
    />

    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="courseId" clearable placeholder="按题库筛选" style="width: 240px" @change="loadData">
          <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
        </el-select>
        <el-input v-model="keyword" clearable placeholder="搜索题干或标签" style="width: 280px" />
      </div>
    </el-card>

    <div v-if="filteredItems.length > 0" class="wrong-list">
      <el-card v-for="item in filteredItems" :key="item.id" shadow="never" class="wrong-item">
        <div class="wrong-head">
          <div>
            <el-tag>{{ typeLabel(item.type) }}</el-tag>
            <el-tag class="tag-gap" :type="difficultyTag(item.difficulty)" effect="plain">
              {{ difficultyLabel(item.difficulty) }}
            </el-tag>
            <el-tag class="tag-gap" effect="plain">{{ resolveCourseName(item.courseId, item.courseName) }}</el-tag>
          </div>
          <span class="wrong-time">最近错题：{{ formatTime(item.lastWrongAt) }}</span>
        </div>

        <h3>{{ item.content }}</h3>

        <div v-if="item.options.length" class="options">
          <div v-for="option in item.options" :key="option.key" class="option">
            <span>{{ option.key }}.</span>
            <span>{{ option.content }}</span>
          </div>
        </div>

        <div class="answer-box">
          <div>
            <label>你的答案</label>
            <strong class="danger-text">{{ item.studentAnswer || '未作答' }}</strong>
          </div>
          <div>
            <label>正确答案</label>
            <strong class="success-text">{{ item.answer }}</strong>
          </div>
          <div>
            <label>累计错题次数</label>
            <strong>{{ item.wrongCount }}</strong>
          </div>
        </div>

        <div class="analysis">
          <strong>题目解析</strong>
          <p>{{ item.answerAnalysis || '暂无解析' }}</p>
        </div>

        <el-button type="primary" plain @click="goPractice(item.courseId)">
          返回该题库重做
        </el-button>
      </el-card>
    </div>

    <el-empty v-else description="当前没有错题记录，继续保持。" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { loadStudentCourses, loadWrongBook, type StudentCourse, type StudentDataSource, type WrongBookItem } from '../../api/student'

const router = useRouter()

const courses = ref<StudentCourse[]>([])
const items = ref<WrongBookItem[]>([])
const dataSource = ref<StudentDataSource>('api')
const courseId = ref('')
const keyword = ref('')

const filteredItems = computed(() => {
  const normalized = keyword.value.trim().toLowerCase()
  if (!normalized) return items.value

  return items.value.filter((item) => {
    const tags = item.tags.join(' ').toLowerCase()
    return item.content.toLowerCase().includes(normalized) || tags.includes(normalized)
  })
})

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

function formatTime(value: string) {
  if (!value) return '暂无'
  return value.replace('T', ' ').replace('Z', '')
}

function resolveCourseName(id: string, fallback?: string) {
  return courses.value.find((item) => item.id === id)?.name || fallback || '未命名题库'
}

async function loadData() {
  const response = await loadWrongBook(courseId.value || undefined)
  items.value = response.data
  dataSource.value = response.source
}

function goPractice(nextCourseId: string) {
  router.push({
    path: '/practice',
    query: { courseId: nextCourseId },
  })
}

onMounted(async () => {
  const courseResult = await loadStudentCourses()
  courses.value = courseResult.data
  dataSource.value = courseResult.source
  await loadData()
})
</script>

<style scoped>
.wrong-book-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.toolbar {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.wrong-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.wrong-item {
  border-radius: 18px;
}

.wrong-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.tag-gap {
  margin-left: 8px;
}

.wrong-time {
  color: #667085;
  font-size: 13px;
}

.wrong-item h3 {
  margin: 18px 0;
  line-height: 1.7;
  color: #1f2a44;
}

.options {
  display: grid;
  gap: 10px;
  margin-bottom: 18px;
}

.option {
  display: flex;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f7f9fc;
}

.answer-box {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.answer-box > div {
  padding: 16px;
  border-radius: 14px;
  background: #f7f9fc;
}

.answer-box label {
  display: block;
  margin-bottom: 8px;
  color: #667085;
  font-size: 13px;
}

.danger-text {
  color: #f56c6c;
}

.success-text {
  color: #67c23a;
}

.analysis {
  margin-bottom: 18px;
}

.analysis strong {
  display: block;
  margin-bottom: 10px;
}

.analysis p {
  margin: 0;
  color: #667085;
  line-height: 1.8;
}

@media (max-width: 900px) {
  .wrong-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .answer-box {
    grid-template-columns: 1fr;
  }
}
</style>
