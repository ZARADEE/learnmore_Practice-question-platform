<template>
  <div class="dashboard">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card shadow="never">
          <h2>管理员控制台</h2>
          <p class="subtitle">系统运行概况</p>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="用户总数" :value="0" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="题目总数" :value="0" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="试卷总数" :value="0" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <el-statistic title="课程总数" :value="0" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header>快捷操作</template>
          <el-space>
            <el-button type="primary" size="large" @click="$router.push('/admin/questions')">
              题库管理
            </el-button>
            <el-button size="large" @click="$router.push('/admin/exams')">
              组卷管理
            </el-button>
            <el-button size="large" @click="$router.push('/admin/courses')">
              课程管理
            </el-button>
            <el-button size="large" @click="$router.push('/admin/users')">
              用户管理
            </el-button>
          </el-space>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
</script>

<style scoped>
.dashboard h2 {
  margin: 0 0 8px;
}

.subtitle {
  color: #909399;
  margin: 0;
}

.stat-card {
  text-align: center;
}
</style>
