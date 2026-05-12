<template>
  <div class="exam-manage">
    <!-- 顶部操作栏 -->
    <el-card shadow="never" class="toolbar-card">
      <el-row :gutter="16" align="middle">
        <el-col :span="8">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索试卷名称"
            clearable
            @clear="handleSearch"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </el-col>
        <el-col :span="4">
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="resetSearch">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-col>
      </el-row>
    </el-card>

    <!-- 试卷列表 -->
    <el-card shadow="never" style="margin-top: 16px">
      <template #header>
        <el-row justify="space-between" align="middle">
          <span class="card-title">试卷列表</span>
          <el-space>
            <el-button type="success" @click="handleSmartGenerate">
              <el-icon><Cpu /></el-icon>
              智能组卷
            </el-button>
            <el-button type="primary" @click="handleCreate">
              <el-icon><Plus /></el-icon>
              手动创建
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
        <el-table-column prop="name" label="试卷名称" min-width="150" />
        <el-table-column prop="courseName" label="所属课程" width="120" />
        <el-table-column prop="totalScore" label="总分" width="80" />
        <el-table-column prop="duration" label="时长 (分钟)" width="100" />
        <el-table-column prop="questionCount" label="题目数" width="80" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status)">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-space>
              <el-button
                v-if="row.status === 'DRAFT'"
                type="success"
                link
                size="small"
                @click="handlePublish(row)"
              >
                发布
              </el-button>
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
      :title="isEdit ? '编辑试卷' : '新建试卷'"
      width="800px"
      @close="handleDialogClose"
    >
      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="100px"
      >
        <el-form-item label="试卷名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入试卷名称" />
        </el-form-item>

        <el-form-item label="所属课程" prop="courseId">
          <el-select v-model="formData.courseId" placeholder="请选择课程" style="width: 100%">
            <el-option label="高等数学" value="1" />
            <el-option label="大学英语" value="2" />
            <el-option label="数据结构" value="3" />
          </el-select>
        </el-form-item>

        <el-form-item label="考试时长" prop="duration">
          <el-input-number
            v-model="formData.duration"
            :min="1"
            :max="180"
            style="width: 100%"
          />
          <span style="margin-left: 8px; color: #909399">分钟</span>
        </el-form-item>

        <el-form-item label="试卷结构">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="单选题">
              <el-input-number v-model="structure.single" :min="0" :max="100" /> 道
            </el-descriptions-item>
            <el-descriptions-item label="多选题">
              <el-input-number v-model="structure.multiple" :min="0" :max="100" /> 道
            </el-descriptions-item>
            <el-descriptions-item label="判断题">
              <el-input-number v-model="structure.trueFalse" :min="0" :max="100" /> 道
            </el-descriptions-item>
            <el-descriptions-item label="填空题">
              <el-input-number v-model="structure.fillBlank" :min="0" :max="100" /> 道
            </el-descriptions-item>
            <el-descriptions-item label="简答题">
              <el-input-number v-model="structure.shortAnswer" :min="0" :max="100" /> 道
            </el-descriptions-item>
            <el-descriptions-item label="总分">
              <strong>{{ calculateTotalScore }}</strong> 分
            </el-descriptions-item>
          </el-descriptions>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 智能组卷对话框 -->
    <el-dialog
      v-model="smartDialogVisible"
      title="智能组卷"
      width="700px"
    >
      <el-alert
        title="智能组卷说明"
        type="info"
        :closable="false"
        style="margin-bottom: 16px"
      >
        系统将根据您设置的规则，自动从题库中抽取题目生成试卷。
      </el-alert>

      <el-form
        ref="smartFormRef"
        :model="smartFormData"
        :rules="smartFormRules"
        label-width="120px"
      >
        <el-form-item label="试卷名称" prop="name">
          <el-input v-model="smartFormData.name" placeholder="请输入试卷名称" />
        </el-form-item>

        <el-form-item label="所属课程" prop="courseId">
          <el-select v-model="smartFormData.courseId" placeholder="请选择课程" style="width: 100%">
            <el-option label="高等数学" value="1" />
            <el-option label="大学英语" value="2" />
            <el-option label="数据结构" value="3" />
          </el-select>
        </el-form-item>

        <el-form-item label="难度分布" prop="difficultyRatio">
          <el-slider
            v-model="smartFormData.difficultyRatio"
            :marks="difficultyMarks"
            :step="10"
            show-stops
          />
          <div style="display: flex; justify-content: space-between; margin-top: 8px">
            <span>简单</span>
            <span>中等</span>
            <span>困难</span>
          </div>
        </el-form-item>

        <el-form-item label="题目总数" prop="totalQuestions">
          <el-input-number
            v-model="smartFormData.totalQuestions"
            :min="1"
            :max="200"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="总分" prop="totalScore">
          <el-input-number
            v-model="smartFormData.totalScore"
            :min="1"
            :max="500"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="考试时长" prop="duration">
          <el-input-number
            v-model="smartFormData.duration"
            :min="1"
            :max="180"
            style="width: 100%"
          />
          <span style="margin-left: 8px; color: #909399">分钟</span>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="smartDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSmartSubmit" :loading="smartSubmitting">
          开始组卷
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Cpu } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'

interface Exam {
  id?: string
  name: string
  courseId: string
  courseName?: string
  totalScore: number
  duration: number
  questionCount: number
  status: string
}

const loading = ref(false)
const submitting = ref(false)
const smartSubmitting = ref(false)
const searchForm = reactive({
  keyword: '',
})

const pagination = reactive({
  page: 1,
  size: 10,
  total: 0,
})

const tableData = ref<Exam[]>([])
const dialogVisible = ref(false)
const smartDialogVisible = ref(false)
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const smartFormRef = ref<FormInstance>()

const structure = reactive({
  single: 10,
  multiple: 5,
  trueFalse: 5,
  fillBlank: 5,
  shortAnswer: 2,
})

const formData = reactive<Exam>({
  name: '',
  courseId: '',
  totalScore: 0,
  duration: 90,
  questionCount: 0,
  status: 'DRAFT',
})

const smartFormData = reactive({
  name: '',
  courseId: '',
  difficultyRatio: 50,
  totalQuestions: 30,
  totalScore: 100,
  duration: 90,
})

const difficultyMarks = {
  0: '简单 100%',
  50: '中等 100%',
  100: '困难 100%',
}

const formRules: FormRules = {
  name: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  duration: [{ required: true, message: '请输入考试时长', trigger: 'blur' }],
}

const smartFormRules: FormRules = {
  name: [{ required: true, message: '请输入试卷名称', trigger: 'blur' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  totalQuestions: [{ required: true, message: '请输入题目总数', trigger: 'blur' }],
  totalScore: [{ required: true, message: '请输入总分', trigger: 'blur' }],
  duration: [{ required: true, message: '请输入考试时长', trigger: 'blur' }],
}

// 计算总分
const calculateTotalScore = computed(() => {
  return structure.single * 2 + structure.multiple * 4 + 
         structure.trueFalse * 2 + structure.fillBlank * 3 + 
         structure.shortAnswer * 10
})

// 状态标签映射
const getStatusTag = (status: string) => {
  const map: Record<string, any> = {
    DRAFT: 'info',
    PUBLISHED: 'success',
    COMPLETED: 'warning',
  }
  return map[status] || ''
}

// 状态标签映射
const getStatusLabel = (status: string) => {
  const map: Record<string, string> = {
    DRAFT: '草稿',
    PUBLISHED: '已发布',
    COMPLETED: '已结束',
  }
  return map[status] || status
}

// 搜索
const handleSearch = () => {
  loading.value = true
  // TODO: 调用后端 API 搜索试卷
  setTimeout(() => {
    tableData.value = []
    pagination.total = 0
    loading.value = false
  }, 500)
}

// 重置搜索
const resetSearch = () => {
  searchForm.keyword = ''
  handleSearch()
}

// 智能组卷
const handleSmartGenerate = () => {
  smartDialogVisible.value = true
}

// 手动创建
const handleCreate = () => {
  isEdit.value = false
  dialogVisible.value = true
}

// 编辑试卷
const handleEdit = (row: Exam) => {
  isEdit.value = true
  Object.assign(formData, row)
  dialogVisible.value = true
}

// 发布试卷
const handlePublish = (row: Exam) => {
  ElMessageBox.confirm('确定要发布该试卷吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    // TODO: 调用后端 API 发布试卷
    ElMessage.success('发布成功')
    handleSearch()
  }).catch(() => {})
}

// 删除试卷
const handleDelete = (row: Exam) => {
  ElMessageBox.confirm('确定要删除该试卷吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    // TODO: 调用后端 API 删除试卷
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
    formData.questionCount = structure.single + structure.multiple + 
                            structure.trueFalse + structure.fillBlank + 
                            structure.shortAnswer
    formData.totalScore = calculateTotalScore.value

    // TODO: 调用后端 API 创建/更新试卷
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

// 提交智能组卷
const handleSmartSubmit = async () => {
  const valid = await smartFormRef.value?.validate().catch(() => false)
  if (!valid) return

  smartSubmitting.value = true
  try {
    // TODO: 调用后端 API 智能组卷
    await new Promise(resolve => setTimeout(resolve, 1000))
    
    ElMessage.success('组卷成功')
    smartDialogVisible.value = false
    handleSearch()
  } catch (e: any) {
    ElMessage.error(e.message || '组卷失败')
  } finally {
    smartSubmitting.value = false
  }
}

// 关闭对话框
const handleDialogClose = () => {
  formRef.value?.resetFields()
  Object.assign(formData, {
    name: '',
    courseId: '',
    totalScore: 0,
    duration: 90,
    questionCount: 0,
    status: 'DRAFT',
  })
}

onMounted(() => {
  handleSearch()
})
</script>

<style scoped>
.exam-manage {
  padding: 20px;
}

.toolbar-card {
  margin-bottom: 16px;
}

.card-title {
  font-size: 16px;
  font-weight: 500;
}
</style>
