<template>
  <div class="page">
    <el-card shadow="never">
      <el-row :gutter="16" align="middle">
        <el-col :span="8">
          <el-input
            v-model="searchForm.keyword"
            placeholder="搜索题库分类名称、编码或描述"
            clearable
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-col>
        <el-col :span="16">
          <el-space>
            <el-button type="primary" @click="handleSearch">搜索</el-button>
            <el-button @click="resetSearch">重置</el-button>
            <el-button type="primary" @click="handleCreate">新建题库分类</el-button>
          </el-space>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never">
      <template #header>题库分类列表</template>
      <el-table :data="tableData" v-loading="loading" border stripe>
        <el-table-column prop="name" label="分类名称" min-width="180" />
        <el-table-column prop="code" label="分类编码" width="130" />
        <el-table-column prop="description" label="分类描述" min-width="260" show-overflow-tooltip />
        <el-table-column prop="questionCount" label="题目数量" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">
              {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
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

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑题库分类' : '新建题库分类'" width="680px">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="100px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="formData.name" />
        </el-form-item>
        <el-form-item label="分类编码">
          <el-input v-model="formData.code" />
        </el-form-item>
        <el-form-item label="分类描述" prop="description">
          <el-input v-model="formData.description" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="分类状态" prop="status">
          <el-radio-group v-model="formData.status">
            <el-radio value="ACTIVE">启用</el-radio>
            <el-radio value="DISABLED">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  createCourse,
  deleteCourse,
  listCourses,
  updateCourse,
  type Course,
  type SaveCoursePayload,
} from '../../api/admin'

const loading = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)
const currentId = ref('')
const formRef = ref<FormInstance>()
const tableData = ref<Course[]>([])

const searchForm = reactive({
  keyword: '',
})

const formData = reactive<SaveCoursePayload>({
  name: '',
  code: '',
  description: '',
  status: 'ACTIVE',
})

const formRules: FormRules<SaveCoursePayload> = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }],
  description: [{ required: true, message: '请输入分类描述', trigger: 'blur' }],
  status: [{ required: true, message: '请选择分类状态', trigger: 'change' }],
}

async function handleSearch() {
  loading.value = true
  try {
    const res = await listCourses(searchForm.keyword)
    tableData.value = res.data
  } finally {
    loading.value = false
  }
}

function resetSearch() {
  searchForm.keyword = ''
  void handleSearch()
}

function resetForm() {
  currentId.value = ''
  Object.assign(formData, {
    name: '',
    code: '',
    description: '',
    status: 'ACTIVE',
  })
  formRef.value?.clearValidate()
}

function handleCreate() {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

function handleEdit(row: Course) {
  isEdit.value = true
  currentId.value = row.id
  Object.assign(formData, {
    name: row.name,
    code: row.code || '',
    description: row.description,
    status: row.status || 'ACTIVE',
  })
  dialogVisible.value = true
}

async function handleDelete(row: Course) {
  await ElMessageBox.confirm(`确定删除题库分类“${row.name}”吗？`, '提示', { type: 'warning' })
  await deleteCourse(row.id)
  ElMessage.success('删除成功')
  await handleSearch()
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    if (isEdit.value) {
      await updateCourse(currentId.value, { ...formData })
      ElMessage.success('更新成功')
    } else {
      await createCourse({ ...formData })
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    await handleSearch()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void handleSearch()
})
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
</style>
