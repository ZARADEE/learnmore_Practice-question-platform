<template>
  <div class="question-manage">
    <!-- 顶部操作栏 -->
    <el-card shadow="never" class="toolbar-card">
      <el-row :gutter="16" align="middle">
        <el-col :span="8">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索题目题干或答案"
            clearable
            @clear="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </el-col>
        <el-col :span="6">
          <el-select
            v-model="searchForm.type"
            placeholder="题目类型"
            clearable
            style="width: 100%"
            @change="handleSearch"
          >
            <el-option label="单选题" value="SINGLE_CHOICE" />
            <el-option label="多选题" value="MULTIPLE_CHOICE" />
            <el-option label="判断题" value="TRUE_FALSE" />
            <el-option label="填空题" value="FILL_BLANK" />
            <el-option label="简答题" value="SHORT_ANSWER" />
          </el-select>
        </el-col>
        <el-col :span="6">
          <el-select
            v-model="searchForm.difficulty"
            placeholder="难度等级"
            clearable
            style="width: 100%"
            @change="handleSearch"
          >
            <el-option label="简单" value="EASY" />
            <el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
        </el-col>
        <el-col :span="4">
          <el-space>
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>
              搜索
            </el-button>
            <el-button @click="resetSearch">
              <el-icon><Refresh /></el-icon>
              重置
            </el-button>
          </el-space>
        </el-col>
      </el-row>
    </el-card>

    <!-- 题目列表 -->
    <el-card shadow="never" style="margin-top: 16px">
      <template #header>
        <el-row justify="space-between" align="middle">
          <span class="card-title">题目列表</span>
          <el-space>
            <el-button type="success" @click="handleImport">
              <el-icon><Upload /></el-icon>
              批量导入
            </el-button>
            <el-button type="primary" @click="handleCreate">
              <el-icon><Plus /></el-icon>
              新建题目
            </el-button>
          </el-space>
        </el-row>
      </template>

      <!-- 表格 -->
      <el-table
        :data="tableData"
        v-loading="loading"
        border
        stripe
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="content" label="题干" min-width="200" show-overflow-tooltip />
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getTypeTag(row.type)">
              {{ getTypeLabel(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="80">
          <template #default="{ row }">
            <el-tag :type="getDifficultyTag(row.difficulty)" effect="plain">
              {{ getDifficultyLabel(row.difficulty) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="score" label="分值" width="80" />
        <el-table-column prop="answerAnalysis" label="解析" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-space>
              <el-button type="primary" link size="small" @click="handleEdit(row)">
                编辑
              </el-button>
              <el-button type="danger" link size="small" @click="handleDelete(row)">
                删除
              </el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-row justify="end" style="margin-top: 16px">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSearch"
          @current-change="handleSearch"
        />
      </el-row>
    </el-card>

    <!-- 新建/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑题目' : '新建题目'"
      width="800px"
      @close="handleDialogClose"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="80px"
      >
        <el-form-item label="题目类型" prop="type">
          <el-select v-model="formData.type" placeholder="请选择题目类型" style="width: 100%">
            <el-option label="单选题" value="SINGLE_CHOICE" />
            <el-option label="多选题" value="MULTIPLE_CHOICE" />
            <el-option label="判断题" value="TRUE_FALSE" />
            <el-option label="填空题" value="FILL_BLANK" />
            <el-option label="简答题" value="SHORT_ANSWER" />
          </el-select>
        </el-form-item>

        <el-form-item label="难度等级" prop="difficulty">
          <el-select v-model="formData.difficulty" placeholder="请选择难度等级" style="width: 100%">
            <el-option label="简单" value="EASY" />
            <el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
        </el-form-item>

        <el-form-item label="分值" prop="score">
          <el-input-number v-model="formData.score" :min="1" :max="100" style="width: 100%" />
        </el-form-item>

        <el-form-item label="题干" prop="content">
          <el-input
            v-model="formData.content"
            type="textarea"
            :rows="4"
            placeholder="请输入题目内容"
          />
        </el-form-item>

        <el-form-item label="选项" v-if="['SINGLE_CHOICE', 'MULTIPLE_CHOICE'].includes(formData.type)">
          <div class="options-container">
            <div v-for="(option, index) in optionList" :key="index" class="option-item">
              <el-input
                v-model="optionList[index]"
                :placeholder="`请输入选项${String.fromCharCode(65 + index)}`"
                :prefix="String.fromCharCode(65 + index) + '.'"
              >
                <template #append>
                  <el-button
                    v-if="index > 0"
                    type="danger"
                    :icon="Delete"
                    circle
                    @click="removeOption(index)"
                  />
                </template>
              </el-input>
            </div>
            <el-button type="primary" plain style="margin-top: 8px" @click="addOption">
              <el-icon><Plus /></el-icon>
              添加选项
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="答案" prop="answer">
          <el-input
            v-model="formData.answer"
            placeholder="请输入正确答案（多个答案用逗号分隔）"
          />
        </el-form-item>

        <el-form-item label="解析" prop="answerAnalysis">
          <el-input
            v-model="formData.answerAnalysis"
            type="textarea"
            :rows="3"
            placeholder="请输入答案解析（选填）"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 批量导入对话框 -->
    <el-dialog
      v-model="importVisible"
      title="批量导入题目"
      width="700px"
    >
      <el-alert
        title="导入说明"
        type="info"
        :closable="false"
        style="margin-bottom: 16px"
      >
        <p>请按照以下 JSON 格式上传题目：</p>
        <pre style="background: #f5f7fa; padding: 12px; border-radius: 4px; overflow-x: auto;">
{
  "questions": [
    {
      "type": "SINGLE_CHOICE",
      "difficulty": "MEDIUM",
      "score": 10,
      "content": "题目内容",
      "options": ["选项 A", "选项 B", "选项 C", "选项 D"],
      "answer": "A",
      "answerAnalysis": "答案解析"
    }
  ]
}
        </pre>
      </el-alert>

      <el-upload
        drag
        :auto-upload="false"
        :limit="1"
        accept=".json"
        :on-change="handleFileChange"
      >
        <el-icon class="el-icon--upload"><upload-filled /></el-icon>
        <div class="el-upload__text">
          将文件拖到此处，或<em>点击上传</em>
        </div>
      </el-upload>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search,
  Refresh,
  Plus,
  Delete,
  Upload,
  UploadFilled,
} from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'

interface Question {
  id?: string
  type: string
  difficulty: string
  score: number
  content: string
  options?: string[]
  answer: string
  answerAnalysis?: string
}

const loading = ref(false)
const submitting = ref(false)
const searchForm = reactive({
  keyword: '',
  type: '',
  difficulty: '',
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0,
})

const tableData = ref<Question[]>([])
const dialogVisible = ref(false)
const importVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const optionList = ref<string[]>(['', ''])

const formData = reactive<Question>({
  type: 'SINGLE_CHOICE',
  difficulty: 'MEDIUM',
  score: 10,
  content: '',
  options: [],
  answer: '',
  answerAnalysis: '',
})

const formRules: FormRules = {
  type: [{ required: true, message: '请选择题目类型', trigger: 'change' }],
  difficulty: [{ required: true, message: '请选择难度等级', trigger: 'change' }],
  score: [{ required: true, message: '请输入分值', trigger: 'blur' }],
  content: [{ required: true, message: '请输入题干', trigger: 'blur' }],
  answer: [{ required: true, message: '请输入答案', trigger: 'blur' }],
}

// 类型标签映射
const getTypeTag = (type: string) => {
  const map: Record<string, any> = {
    SINGLE_CHOICE: '',
    MULTIPLE_CHOICE: 'warning',
    TRUE_FALSE: 'success',
    FILL_BLANK: 'info',
    SHORT_ANSWER: 'danger',
  }
  return map[type] || ''
}

const getTypeLabel = (type: string) => {
  const map: Record<string, string> = {
    SINGLE_CHOICE: '单选题',
    MULTIPLE_CHOICE: '多选题',
    TRUE_FALSE: '判断题',
    FILL_BLANK: '填空题',
    SHORT_ANSWER: '简答题',
  }
  return map[type] || type
}

// 难度标签映射
const getDifficultyTag = (difficulty: string) => {
  const map: Record<string, any> = {
    EASY: 'success',
    MEDIUM: 'warning',
    HARD: 'danger',
  }
  return map[difficulty] || ''
}

const getDifficultyLabel = (difficulty: string) => {
  const map: Record<string, string> = {
    EASY: '简单',
    MEDIUM: '中等',
    HARD: '困难',
  }
  return map[difficulty] || difficulty
}

// 搜索
const handleSearch = () => {
  loading.value = true
  // TODO: 调用后端 API 搜索题目
  setTimeout(() => {
    tableData.value = []
    pagination.total = 0
    loading.value = false
  }, 500)
}

// 重置搜索
const resetSearch = () => {
  searchForm.keyword = ''
  searchForm.type = ''
  searchForm.difficulty = ''
  handleSearch()
}

// 新建题目
const handleCreate = () => {
  isEdit.value = false
  dialogVisible.value = true
}

// 编辑题目
const handleEdit = (row: Question) => {
  isEdit.value = true
  Object.assign(formData, row)
  if (row.options) {
    optionList.value = [...row.options]
  }
  dialogVisible.value = true
}

// 删除题目
const handleDelete = (row: Question) => {
  ElMessageBox.confirm('确定要删除该题目吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    // TODO: 调用后端 API 删除题目
    ElMessage.success('删除成功')
    handleSearch()
  }).catch(() => {})
}

// 提交表单
const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    // 处理选项
    if (['SINGLE_CHOICE', 'MULTIPLE_CHOICE'].includes(formData.type)) {
      formData.options = optionList.value.filter(o => o.trim())
    } else {
      formData.options = undefined
    }

    // TODO: 调用后端 API 创建/更新题目
    await new Promise(resolve => setTimeout(resolve, 500))
    
    ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
    dialogVisible.value = false
    handleSearch()
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  } finally {
    submitting.value = false
  }
}

// 关闭对话框
const handleDialogClose = () => {
  formRef.value?.resetFields()
  Object.assign(formData, {
    type: 'SINGLE_CHOICE',
    difficulty: 'MEDIUM',
    score: 10,
    content: '',
    options: [],
    answer: '',
    answerAnalysis: '',
  })
  optionList.value = ['', '']
}

// 添加选项
const addOption = () => {
  optionList.value.push('')
}

// 删除选项
const removeOption = (index: number) => {
  optionList.value.splice(index, 1)
}

// 导入题目
const handleImport = () => {
  importVisible.value = true
}

// 文件选择
const handleFileChange = (file: any) => {
  const reader = new FileReader()
  reader.onload = async (e) => {
    try {
      const json = JSON.parse(e.target?.result as string)
      // TODO: 调用后端 API 批量导入题目
      ElMessage.success(`成功导入 ${json.questions?.length || 0} 道题目`)
      importVisible.value = false
      handleSearch()
    } catch (error) {
      ElMessage.error('文件格式错误')
    }
  }
  reader.readAsText(file.raw)
}

onMounted(() => {
  handleSearch()
})
</script>

<style scoped>
.question-manage {
  padding: 20px;
}

.toolbar-card {
  margin-bottom: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 500;
}

.options-container {
  width: 100%;
}

.option-item {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.option-item :deep(.el-input__wrapper) {
  flex: 1;
}

:deep(.el-upload-dragger) {
  padding: 40px 20px;
}
</style>
