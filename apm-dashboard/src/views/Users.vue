<template>
  <div class="users-page">
    <div class="welcome-section">
      <h1 class="page-heading">用户管理</h1>
      <p class="page-desc">管理系统用户账号、角色和权限</p>
    </div>

    <div class="section-card">
      <div class="card-header" style="margin-bottom: 16px">
        <span class="card-title">用户管理</span>
        <el-button type="primary" @click="openUserDialog(null)">
          <el-icon><Plus /></el-icon>新建用户
        </el-button>
      </div>

      <el-table v-loading="loading" :data="userList" style="width: 100%">
        <el-table-column prop="username" label="用户名" width="150">
          <template #default="{ row }">
            <div class="user-cell">
              <div class="user-avatar">{{ row.username.charAt(0).toUpperCase() }}</div>
              <span class="user-name">{{ row.username }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="200" show-overflow-tooltip />
        <el-table-column prop="role" label="角色" width="120" align="center">
          <template #default="{ row }">
            <span :class="['role-pill', `role-${row.role}`]">
              {{ roleMap[row.role] || row.role }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <span :class="['status-dot', row.status === 1 ? 'status-active' : 'status-inactive']">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="last_login" label="最近登录" width="180">
          <template #default="{ row }">{{ formatTime(row.last_login) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openUserDialog(row)">编辑</el-button>
            <el-button link type="warning" size="small" @click="handleResetPassword(row)">重置密码</el-button>
            <el-button link type="danger" size="small" @click="handleDeleteUser(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="fetchUsers"
          @current-change="fetchUsers"
        />
      </div>
    </div>

    <!-- Create/Edit User Dialog -->
    <el-dialog v-model="userDialogVisible" :title="editingUser ? '编辑用户' : '新建用户'" width="480px" destroy-on-close>
      <el-form ref="userFormRef" :model="userForm" :rules="userFormRules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="userForm.username" placeholder="请输入用户名" :disabled="!!editingUser" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="userForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item v-if="!editingUser" label="密码" prop="password">
          <el-input v-model="userForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="userForm.role" style="width: 100%">
            <el-option label="管理员" value="admin" />
            <el-option label="开发人员" value="dev" />
            <el-option label="运维人员" value="sre" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="userForm.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="userSubmitting" @click="handleSaveUser">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import api from '../utils/api'
import { formatTime } from '../utils/format'

const roleMap = { admin: '管理员', dev: '开发人员', sre: '运维人员' }

const loading = ref(false)
const userList = ref([])
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)

const userDialogVisible = ref(false)
const editingUser = ref(null)
const userSubmitting = ref(false)
const userFormRef = ref(null)

const userForm = reactive({
  username: '', email: '', password: '', role: 'dev', status: 1
})

const validateEmail = (rule, value, callback) => {
  const emailReg = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (value && !emailReg.test(value)) {
    callback(new Error('请输入正确的邮箱地址'))
  } else {
    callback()
  }
}

const userFormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { validator: validateEmail, trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const fetchUsers = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    const res = await api.get('/admin/users', { params })
    const data = res.data || res
    userList.value = data.records || data.items || data.list || (Array.isArray(data) ? data : [])
    total.value = data.total || userList.value.length
  } catch (e) {
    ElMessage.error('获取用户列表失败')
    userList.value = []
  } finally {
    loading.value = false
  }
}

const openUserDialog = (user) => {
  editingUser.value = user
  if (user) {
    Object.assign(userForm, {
      username: user.username, email: user.email,
      password: '', role: user.role, status: user.status
    })
  } else {
    Object.assign(userForm, { username: '', email: '', password: '', role: 'dev', status: 1 })
  }
  userDialogVisible.value = true
}

const handleSaveUser = async () => {
  const valid = await userFormRef.value?.validate().catch(() => false)
  if (!valid) return
  userSubmitting.value = true
  try {
    if (editingUser.value) {
      const payload = { email: userForm.email, role: userForm.role, status: userForm.status }
      await api.put(`/admin/users/${editingUser.value.id}`, payload)
      ElMessage.success('用户更新成功')
    } else {
      await api.post('/admin/users', { ...userForm })
      ElMessage.success('用户创建成功')
    }
    userDialogVisible.value = false
    fetchUsers()
  } catch (e) {
    ElMessage.error(editingUser.value ? '更新用户失败' : '创建用户失败')
  } finally {
    userSubmitting.value = false
  }
}

const handleResetPassword = async (row) => {
  try {
    await ElMessageBox.confirm(`确定重置用户「${row.username}」的密码吗？`, '重置密码', {
      type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消'
    })
    await api.post(`/admin/users/${row.id}/reset-password`)
    ElMessage.success('密码重置成功，新密码已发送至用户邮箱')
  } catch (e) { if (e !== 'cancel') ElMessage.error('密码重置失败') }
}

const handleDeleteUser = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？此操作不可恢复。`, '确认删除', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
    await api.delete(`/admin/users/${row.id}`)
    ElMessage.success('删除成功')
    fetchUsers()
  } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') }
}

onMounted(() => { fetchUsers() })
</script>

<style scoped>
.users-page { animation: page-enter 0.4s ease; }

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: var(--apm-primary-gradient);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.user-name {
  font-weight: 600;
  color: var(--apm-text-primary);
}

.role-pill {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}
.role-admin {
  background: var(--apm-info-bg);
  color: var(--apm-info);
}
.role-dev {
  background: var(--apm-primary-bg);
  color: var(--apm-primary);
}
.role-sre {
  background: var(--apm-success-bg);
  color: var(--apm-success);
}
</style>
