<template>
  <div class="alerts-page">
    <div class="welcome-section">
      <h1 class="page-heading">告警管理</h1>
      <p class="page-desc">配置告警规则，监控指标异常自动通知</p>
    </div>

    <!-- Alert Rules Section -->
    <div class="section-card">
      <div class="card-header" style="margin-bottom: 16px">
        <span class="card-title">告警规则</span>
        <el-button type="primary" @click="openRuleDialog(null)">
          <el-icon><Plus /></el-icon>新建规则
        </el-button>
      </div>

      <el-table v-loading="rulesLoading" :data="ruleList" style="width: 100%">
        <el-table-column prop="name" label="规则名" min-width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="rule-name">{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="app_name" label="应用" width="130" show-overflow-tooltip />
        <el-table-column prop="metric" label="指标" width="130">
          <template #default="{ row }">
            <code class="metric-code">{{ row.metric }}</code>
          </template>
        </el-table-column>
        <el-table-column prop="operator" label="运算符" width="80" align="center">
          <template #default="{ row }">{{ operatorMap[row.operator] || row.operator }}</template>
        </el-table-column>
        <el-table-column prop="threshold" label="阈值" width="100" align="right">
          <template #default="{ row }">
            <span class="threshold-value">{{ row.threshold }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="duration" label="持续时间" width="100" align="right">
          <template #default="{ row }">{{ row.duration }}s</template>
        </el-table-column>
        <el-table-column prop="level" label="级别" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="levelTagType(row.level)" size="small" effect="dark">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="channel" label="通道" width="100" />
        <el-table-column prop="enabled" label="启用" width="80" align="center">
          <template #default="{ row }">
            <el-switch v-model="row.enabled" :active-value="true" :inactive-value="false" @change="handleToggleRule(row)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openRuleDialog(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="handleDeleteRule(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Alert History Section -->
    <div class="section-card" style="margin-top: 0">
      <span class="card-title" style="display: block; margin-bottom: 16px">告警历史</span>

      <el-table v-loading="alertsLoading" :data="alertList" style="width: 100%">
        <el-table-column prop="rule_name" label="规则名" min-width="140" show-overflow-tooltip />
        <el-table-column prop="app_name" label="应用" width="130" show-overflow-tooltip />
        <el-table-column prop="level" label="级别" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="levelTagType(row.level)" size="small" effect="dark">{{ row.level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="metric_value" label="指标值" width="100" align="right" />
        <el-table-column prop="content" label="内容" min-width="250" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <span :class="['status-indicator', row.status === 'resolved' ? 'resolved' : 'triggered']">
              {{ row.status === 'resolved' ? '已恢复' : '触发中' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="triggered_at" label="触发时间" width="180">
          <template #default="{ row }">{{ formatTime(row.triggered_at) }}</template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="alertPage"
          v-model:page-size="alertPageSize"
          :total="alertTotal"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="fetchAlerts"
          @current-change="fetchAlerts"
        />
      </div>
    </div>

    <!-- Create/Edit Rule Dialog -->
    <el-dialog v-model="ruleDialogVisible" :title="editingRule ? '编辑规则' : '新建规则'" width="560px" destroy-on-close>
      <el-form ref="ruleFormRef" :model="ruleForm" :rules="ruleFormRules" label-width="90px">
        <el-form-item label="规则名" prop="name">
          <el-input v-model="ruleForm.name" placeholder="请输入规则名" />
        </el-form-item>
        <el-form-item label="应用" prop="app_id">
          <el-select v-model="ruleForm.app_id" placeholder="选择应用" filterable style="width: 100%">
            <el-option v-for="app in appList" :key="app.id" :label="app.name" :value="app.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="指标" prop="metric">
          <el-select v-model="ruleForm.metric" placeholder="选择指标" style="width: 100%">
            <el-option label="错误率" value="error_rate" />
            <el-option label="平均耗时" value="avg_duration" />
            <el-option label="P99耗时" value="p99" />
            <el-option label="QPS" value="qps" />
            <el-option label="错误数" value="error_count" />
          </el-select>
        </el-form-item>
        <el-form-item label="运算符" prop="operator">
          <el-select v-model="ruleForm.operator" style="width: 100%">
            <el-option label="> 大于" value="gt" />
            <el-option label=">= 大于等于" value="gte" />
            <el-option label="< 小于" value="lt" />
            <el-option label="<= 小于等于" value="lte" />
            <el-option label="= 等于" value="eq" />
          </el-select>
        </el-form-item>
        <el-form-item label="阈值" prop="threshold">
          <el-input-number v-model="ruleForm.threshold" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="持续时间" prop="duration">
          <el-input-number v-model="ruleForm.duration" :min="1" :step="30" style="width: 100%" />
          <span class="form-tip">秒</span>
        </el-form-item>
        <el-form-item label="级别" prop="level">
          <el-select v-model="ruleForm.level" style="width: 100%">
            <el-option label="P0 - 紧急" value="P0" />
            <el-option label="P1 - 严重" value="P1" />
            <el-option label="P2 - 一般" value="P2" />
            <el-option label="P3 - 提醒" value="P3" />
          </el-select>
        </el-form-item>
        <el-form-item label="通道" prop="channel">
          <el-select v-model="ruleForm.channel" style="width: 100%">
            <el-option label="邮件" value="email" />
            <el-option label="Webhook" value="webhook" />
            <el-option label="钉钉" value="dingtalk" />
            <el-option label="企业微信" value="wecom" />
          </el-select>
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="ruleForm.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="ruleSubmitting" @click="handleSaveRule">确定</el-button>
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

const operatorMap = { gt: '>', gte: '>=', lt: '<', lte: '<=', eq: '=' }
const levelTagType = (level) => {
  const map = { P0: 'danger', P1: 'warning', P2: '', P3: 'info' }
  return map[level] || ''
}

const appList = ref([])
const ruleList = ref([])
const rulesLoading = ref(false)
const alertList = ref([])
const alertsLoading = ref(false)
const alertPage = ref(1)
const alertPageSize = ref(20)
const alertTotal = ref(0)

const ruleDialogVisible = ref(false)
const editingRule = ref(null)
const ruleSubmitting = ref(false)
const ruleFormRef = ref(null)

const ruleForm = reactive({
  name: '', app_id: '', metric: '', operator: 'gt',
  threshold: 0, duration: 60, level: 'P1', channel: 'email', enabled: true
})

const ruleFormRules = {
  name: [{ required: true, message: '请输入规则名', trigger: 'blur' }],
  app_id: [{ required: true, message: '请选择应用', trigger: 'change' }],
  metric: [{ required: true, message: '请选择指标', trigger: 'change' }],
  operator: [{ required: true, message: '请选择运算符', trigger: 'change' }],
  threshold: [{ required: true, message: '请输入阈值', trigger: 'blur' }],
  duration: [{ required: true, message: '请输入持续时间', trigger: 'blur' }],
  level: [{ required: true, message: '请选择级别', trigger: 'change' }],
  channel: [{ required: true, message: '请选择通道', trigger: 'change' }]
}

const fetchApps = async () => {
  try {
    const res = await api.get('/admin/apps')
    const data = res.data || res
    appList.value = data.records || data.list || (Array.isArray(data) ? data : [])
  } catch (e) { ElMessage.error('获取应用列表失败') }
}

const fetchRules = async () => {
  rulesLoading.value = true
  try {
    const res = await api.get('/admin/rules')
    ruleList.value = res.data || res
  } catch (e) { ElMessage.error('获取规则列表失败'); ruleList.value = [] }
  finally { rulesLoading.value = false }
}

const fetchAlerts = async () => {
  alertsLoading.value = true
  try {
    const params = { page: alertPage.value, size: alertPageSize.value }
    const res = await api.get('/admin/alerts', { params })
    const data = res.data || res
    alertList.value = data.records || data.items || data.list || (Array.isArray(data) ? data : [])
    alertTotal.value = data.total || alertList.value.length
  } catch (e) { ElMessage.error('获取告警历史失败'); alertList.value = [] }
  finally { alertsLoading.value = false }
}

const openRuleDialog = (rule) => {
  editingRule.value = rule
  if (rule) {
    Object.assign(ruleForm, {
      name: rule.name, app_id: rule.app_id, metric: rule.metric,
      operator: rule.operator, threshold: rule.threshold, duration: rule.duration,
      level: rule.level, channel: rule.channel, enabled: rule.enabled
    })
  } else {
    Object.assign(ruleForm, {
      name: '', app_id: '', metric: '', operator: 'gt',
      threshold: 0, duration: 60, level: 'P1', channel: 'email', enabled: true
    })
  }
  ruleDialogVisible.value = true
}

const handleSaveRule = async () => {
  const valid = await ruleFormRef.value?.validate().catch(() => false)
  if (!valid) return
  ruleSubmitting.value = true
  try {
    if (editingRule.value) {
      await api.put(`/admin/rules/${editingRule.value.id}`, { ...ruleForm })
      ElMessage.success('规则更新成功')
    } else {
      await api.post('/admin/rules', { ...ruleForm })
      ElMessage.success('规则创建成功')
    }
    ruleDialogVisible.value = false
    fetchRules()
  } catch (e) { ElMessage.error(editingRule.value ? '更新规则失败' : '创建规则失败') }
  finally { ruleSubmitting.value = false }
}

const handleToggleRule = async (row) => {
  try {
    await api.put(`/admin/rules/${row.id}`, { enabled: row.enabled })
    ElMessage.success(row.enabled ? '已启用' : '已禁用')
  } catch (e) { row.enabled = !row.enabled; ElMessage.error('操作失败') }
}

const handleDeleteRule = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除规则「${row.name}」吗？`, '确认删除', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
    await api.delete(`/admin/rules/${row.id}`)
    ElMessage.success('删除成功')
    fetchRules()
  } catch (e) { if (e !== 'cancel') ElMessage.error('删除失败') }
}

onMounted(() => { fetchApps(); fetchRules(); fetchAlerts() })
</script>

<style scoped>
.alerts-page { animation: page-enter 0.4s ease; }

.rule-name {
  font-weight: 600;
  color: var(--apm-text-primary);
}

.metric-code {
  font-family: var(--apm-font-mono);
  font-size: 12px;
  background: var(--apm-bg);
  padding: 2px 8px;
  border-radius: 4px;
  color: var(--apm-info);
}

.threshold-value {
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--apm-text-primary);
}

.status-indicator {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 500;
}
.status-indicator::before {
  content: '';
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.resolved { color: var(--apm-success); }
.resolved::before { background: var(--apm-success); }
.triggered { color: var(--apm-danger); }
.triggered::before {
  background: var(--apm-danger);
  animation: pulse 1.5s infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

.form-tip {
  margin-left: 8px;
  color: var(--apm-text-muted);
  font-size: 13px;
}
</style>
