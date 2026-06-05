<template>
  <div class="apps-page">
    <div class="welcome-section">
      <h1 class="page-heading">应用管理</h1>
      <p class="page-desc">管理需要监控的应用，获取接入凭证</p>
    </div>

    <div class="section-card">
      <div class="card-header" style="margin-bottom: 16px">
        <span class="card-title">应用管理</span>
        <el-button type="primary" @click="showCreateDialog">
          <el-icon><Plus /></el-icon>新建应用
        </el-button>
      </div>

      <el-table :data="apps" v-loading="loading">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="name" label="应用名" min-width="140">
          <template #default="{ row }">
            <span class="app-name">{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="app_key" label="App Key" width="200">
          <template #default="{ row }">
            <code class="key-code">{{ row.app_key }}</code>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" show-overflow-tooltip />
        <el-table-column prop="sample_rate" label="采样率" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <span :class="['status-dot', row.status === 1 ? 'status-active' : 'status-inactive']">
              {{ row.status === 1 ? '启用' : '停用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="last_heartbeat" label="最近心跳" width="180" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button size="small" text type="primary" @click="showEditDialog(row)">
              <el-icon><Edit /></el-icon>编辑
            </el-button>
            <el-button size="small" text type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        @current-change="fetchApps"
        layout="total, prev, pager, next"
        class="pagination-wrapper"
      />
    </div>

    <!-- 创建/编辑对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑应用' : '新建应用'" width="500px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="应用名">
          <el-input v-model="form.name" placeholder="请输入应用名" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" placeholder="请输入描述" />
        </el-form-item>
        <el-form-item label="采样率">
          <el-input-number v-model="form.sample_rate" :min="0" :max="1" :step="0.1" :precision="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 密钥展示对话框 -->
    <el-dialog v-model="secretDialogVisible" title="应用凭证" width="500px">
      <el-alert type="warning" :closable="false" style="margin-bottom: 16px">
        请妥善保管 App Secret，此密钥仅显示一次！
      </el-alert>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="App Key">{{ createdApp.app_key }}</el-descriptions-item>
        <el-descriptions-item label="App Secret">{{ createdApp.app_secret }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'
import api from '../utils/api'

const apps = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(20)
const total = ref(0)

const dialogVisible = ref(false)
const secretDialogVisible = ref(false)
const isEdit = ref(false)
const submitting = ref(false)
const editId = ref(null)

const form = reactive({ name: '', description: '', sample_rate: 1.0 })
const createdApp = reactive({ app_key: '', app_secret: '' })

const fetchApps = async () => {
  loading.value = true
  try {
    const res = await api.get('/admin/apps', { params: { page: page.value, size: size.value } })
    const data = res.data || res
    apps.value = data.records || data.list || (Array.isArray(data) ? data : [])
    total.value = data.total || apps.value.length
  } catch (error) {
    ElMessage.error('获取应用列表失败')
    apps.value = []
  } finally {
    loading.value = false
  }
}

const showCreateDialog = () => {
  isEdit.value = false
  form.name = ''
  form.description = ''
  form.sample_rate = 1.0
  dialogVisible.value = true
}

const showEditDialog = (row) => {
  isEdit.value = true
  editId.value = row.id
  form.name = row.name
  form.description = row.description
  form.sample_rate = row.sample_rate
  dialogVisible.value = true
}

const handleSubmit = async () => {
  submitting.value = true
  try {
    if (isEdit.value) {
      await api.put(`/admin/apps/${editId.value}`, form)
      ElMessage.success('更新成功')
    } else {
      const data = await api.post('/admin/apps', form)
      createdApp.app_key = data.app_key
      createdApp.app_secret = data.app_secret
      secretDialogVisible.value = true
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchApps()
  } catch (error) {
    // handled
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除应用「${row.name}」？`, '确认', { type: 'warning' })
    await api.delete(`/admin/apps/${row.id}`)
    ElMessage.success('删除成功')
    fetchApps()
  } catch (error) {
    // cancelled
  }
}

onMounted(fetchApps)
</script>

<style scoped>
.apps-page { animation: page-enter 0.4s ease; }

.app-name {
  font-weight: 600;
  color: var(--apm-text-primary);
}

.key-code {
  font-family: var(--apm-font-mono);
  font-size: 12px;
  background: var(--apm-bg);
  padding: 2px 8px;
  border-radius: 4px;
  color: var(--apm-text-secondary);
}
</style>
