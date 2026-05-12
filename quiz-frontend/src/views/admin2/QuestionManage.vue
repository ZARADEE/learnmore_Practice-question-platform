<template>
  <div class="page">
    <el-card shadow="never">
      <el-row :gutter="16" align="middle">
        <el-col :span="6">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索题干或答案"
            clearable
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-col>
        <el-col :span="5">
          <el-select v-model="searchForm.courseId" clearable placeholder="题库分类" @change="handleSearch">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-select v-model="searchForm.type" clearable placeholder="题型" @change="handleSearch">
            <el-option v-for="item in questionTypes" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-select v-model="searchForm.difficulty" clearable placeholder="难度" @change="handleSearch">
            <el-option v-for="item in difficultyOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-col>
        <el-col :span="5">
          <el-space>
            <el-button type="primary" @click="handleSearch">搜索</el-button>
            <el-button @click="resetSearch">重置</el-button>
            <el-button type="success" @click="importVisible = true">JSON 导入</el-button>
            <el-button type="primary" @click="handleCreate">新建题目</el-button>
          </el-space>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never">
      <template #header>题目列表</template>
      <el-table :data="tableData" v-loading="loading" border stripe>
        <el-table-column prop="content" label="题干" min-width="260" show-overflow-tooltip />
        <el-table-column prop="type" label="题型" width="120">
          <template #default="{ row }">
            <el-tag>{{ getTypeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="100">
          <template #default="{ row }">
            <el-tag :type="getDifficultyTag(row.difficulty)" effect="plain">
              {{ getDifficultyLabel(row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="分值" width="80" />
        <el-table-column prop="answerAnalysis" label="解析" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-space>
              <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
              <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑题目' : '新建题目'" width="820px">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="90px">
        <el-form-item label="题库分类" prop="courseId">
          <el-select v-model="formData.courseId" placeholder="选择题库分类" style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="题型" prop="type">
          <el-select v-model="formData.type" style="width: 100%">
            <el-option v-for="item in questionTypes" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度" prop="difficulty">
          <el-select v-model="formData.difficulty" style="width: 100%">
            <el-option v-for="item in difficultyOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="分值" prop="score">
          <el-input-number v-model="formData.score" :min="1" :max="100" />
        </el-form-item>
        <el-form-item label="题干" prop="content">
          <el-input v-model="formData.content" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item v-if="isChoiceQuestion" label="选项">
          <div class="options-panel">
            <div v-for="(option, index) in formData.options" :key="option.key" class="option-row">
              <span class="option-key">{{ option.key }}</span>
              <el-input v-model="option.content" />
              <el-button
                v-if="formData.options.length > 2"
                type="danger"
                link
                @click="removeOption(index)"
              >
                删除
              </el-button>
            </div>
            <el-button plain type="primary" @click="addOption">添加选项</el-button>
          </div>
        </el-form-item>
        <el-form-item label="答案" prop="answer">
          <el-input v-model="formData.answer" />
        </el-form-item>
        <el-form-item label="解析">
          <el-input v-model="formData.answerAnalysis" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="tagsInput" placeholder="使用英文逗号分隔多个标签" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importVisible" title="JSON 导入题目" width="760px">
      <el-form label-width="90px">
        <el-form-item label="题库分类">
          <el-select v-model="importCourseId" placeholder="选择题库分类" style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="course.name" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="JSON 内容">
          <el-input
            v-model="importText"
            type="textarea"
            :rows="14"
            placeholder='{"questions":[{"type":"SINGLE_CHOICE","difficulty":"MEDIUM","score":10,"content":"题干","options":["A","B","C","D"],"answer":"A","answerAnalysis":"解析"}]}'
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="handleImportSubmit">导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  createQuestion,
  deleteQuestion,
  importQuestions,
  listCourses,
  listQuestions,
  updateQuestion,
  type Course,
  type QuestionItem,
  type SaveQuestionPayload,
} from '../../api/admin'

const questionTypes = [
  { label: '单选题', value: 'SINGLE_CHOICE' },
  { label: '多选题', value: 'MULTIPLE_CHOICE' },
  { label: '判断题', value: 'TRUE_FALSE' },
  { label: '填空题', value: 'FILL_BLANK' },
  { label: '简答题', value: 'SHORT_ANSWER' },
] as const

const difficultyOptions = [
  { label: '简单', value: 'EASY' },
  { label: '中等', value: 'MEDIUM' },
  { label: '困难', value: 'HARD' },
] as const

const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const importVisible = ref(false)
const importing = ref(false)
const isEdit = ref(false)
const currentId = ref('')
const formRef = ref<FormInstance>()
const tableData = ref<QuestionItem[]>([])
const courses = ref<Course[]>([])
const tagsInput = ref('')
const importCourseId = ref('')
const importText = ref('')

const searchForm = reactive({
  keyword: '',
  courseId: '',
  type: '',
  difficulty: '',
})

const formData = reactive<SaveQuestionPayload>({
  courseId: '',
  type: 'SINGLE_CHOICE',
  difficulty: 'MEDIUM',
  score: 10,
  content: '',
  options: [
    { key: 'A', content: '' },
    { key: 'B', content: '' },
  ],
  answer: '',
  answerAnalysis: '',
  tags: [],
})

const formRules: FormRules<SaveQuestionPayload> = {
  courseId: [{ required: true, message: '请选择题库分类', trigger: 'change' }],
  type: [{ required: true, message: '请选择题型', trigger: 'change' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  score: [{ required: true, message: '请输入分值', trigger: 'change' }],
  content: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入答案', trigger: 'blur' }],
}

const isChoiceQuestion = computed(() =>
  ['SINGLE_CHOICE', 'MULTIPLE_CHOICE'].includes(formData.type),
)

function getTypeLabel(type: string) {
  return questionTypes.find((item) => item.value === type)?.label || type
}

function getDifficultyLabel(difficulty: string) {
  return difficultyOptions.find((item) => item.value === difficulty)?.label || difficulty
}

function getDifficultyTag(difficulty: string) {
  if (difficulty === 'EASY') return 'success'
  if (difficulty === 'MEDIUM') return 'warning'
  return 'danger'
}

function buildDefaultOptions() {
  return [
    { key: 'A', content: '' },
    { key: 'B', content: '' },
  ]
}

async function loadCourses() {
  const res = await listCourses()
  courses.value = res.data
  if (!formData.courseId && courses.value.length > 0) {
    formData.courseId = courses.value[0].id
    importCourseId.value = courses.value[0].id
  }
}

async function handleSearch() {
  loading.value = true
  try {
    const res = await listQuestions({
      courseId: searchForm.courseId || undefined,
      type: searchForm.type || undefined,
      difficulty: searchForm.difficulty || undefined,
      keyword: searchForm.keyword || undefined,
    })
    tableData.value = res.data
  } finally {
    loading.value = false
  }
}

function resetSearch() {
  searchForm.keyword = ''
  searchForm.courseId = ''
  searchForm.type = ''
  searchForm.difficulty = ''
  void handleSearch()
}

function resetForm() {
  currentId.value = ''
  tagsInput.value = ''
  Object.assign(formData, {
    courseId: courses.value[0]?.id || '',
    type: 'SINGLE_CHOICE',
    difficulty: 'MEDIUM',
    score: 10,
    content: '',
    options: buildDefaultOptions(),
    answer: '',
    answerAnalysis: '',
    tags: [],
  })
  formRef.value?.clearValidate()
}

function handleCreate() {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

function handleEdit(row: QuestionItem) {
  isEdit.value = true
  currentId.value = row.id
  Object.assign(formData, {
    courseId: row.courseId,
    type: row.type,
    difficulty: row.difficulty,
    score: row.score,
    content: row.content,
    options: row.options.length > 0 ? row.options.map((option) => ({ ...option })) : buildDefaultOptions(),
    answer: row.answer,
    answerAnalysis: row.answerAnalysis,
    tags: row.tags,
  })
  tagsInput.value = row.tags.join(', ')
  dialogVisible.value = true
}

async function handleDelete(row: QuestionItem) {
  await ElMessageBox.confirm('确定删除该题目吗？', '提示', { type: 'warning' })
  await deleteQuestion(row.id)
  ElMessage.success('删除成功')
  await handleSearch()
}

function addOption() {
  const key = String.fromCharCode(65 + formData.options.length)
  formData.options.push({ key, content: '' })
}

function removeOption(index: number) {
  formData.options.splice(index, 1)
}

function normalizeQuestionPayload() {
  formData.tags = tagsInput.value
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)

  if (!isChoiceQuestion.value) {
    formData.options = []
  } else {
    formData.options = formData.options
      .filter((option) => option.content.trim())
      .map((option, index) => ({
        key: String.fromCharCode(65 + index),
        content: option.content.trim(),
      }))
  }
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  normalizeQuestionPayload()
  submitting.value = true
  try {
    if (isEdit.value) {
      await updateQuestion(currentId.value, { ...formData })
      ElMessage.success('更新成功')
    } else {
      await createQuestion({ ...formData })
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    await handleSearch()
  } finally {
    submitting.value = false
  }
}

async function handleImportSubmit() {
  if (!importCourseId.value) {
    ElMessage.error('请选择题库分类')
    return
  }

  importing.value = true
  try {
    const parsed = JSON.parse(importText.value) as { questions?: Array<Record<string, unknown>> }
    const questions = (parsed.questions || []).map((question) => {
      const options = Array.isArray(question.options) ? question.options : []
      return {
        courseId: importCourseId.value,
        type: String(question.type || 'SINGLE_CHOICE') as SaveQuestionPayload['type'],
        difficulty: String(question.difficulty || 'MEDIUM') as SaveQuestionPayload['difficulty'],
        score: Number(question.score || 10),
        content: String(question.content || ''),
        options: options.map((item, index) =>
          typeof item === 'string'
            ? { key: String.fromCharCode(65 + index), content: item }
            : {
                key: String((item as { key?: string }).key || String.fromCharCode(65 + index)),
                content: String((item as { content?: string }).content || ''),
              },
        ),
        answer: String(question.answer || ''),
        answerAnalysis: String(question.answerAnalysis || ''),
        tags: Array.isArray(question.tags)
          ? question.tags.map((item) => String(item))
          : [],
      }
    })

    const res = await importQuestions({
      courseId: importCourseId.value,
      questions,
    })

    ElMessage.success(`导入完成：成功 ${res.data.success}，失败 ${res.data.failed}`)
    importVisible.value = false
    importText.value = ''
    await handleSearch()
  } catch (error) {
    ElMessage.error('JSON 解析失败或导入失败')
  } finally {
    importing.value = false
  }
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

.options-panel {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.option-row {
  display: grid;
  grid-template-columns: 24px 1fr auto;
  align-items: center;
  gap: 8px;
}

.option-key {
  font-weight: 600;
  color: #606266;
}
</style>
