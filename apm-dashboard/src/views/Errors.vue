<template>
  <div class="errors-page">
    <div class="welcome-section">
      <h1 class="page-heading">错误分析</h1>
      <p class="page-desc">错误分组聚合，快速定位错误根因</p>
    </div>

    <div class="section-card">
      <div class="filter-bar">
        <el-select
          v-model="appId"
          placeholder="选择应用"
          clearable
          filterable
          style="width: 240px"
          @change="handleFilterChange"
        >
          <el-option
            v-for="app in appList"
            :key="app.id"
            :label="app.name"
            :value="app.id"
          />
        </el-select>
      </div>
    </div>

    <div class="section-card" style="margin-top: 0">
      <el-table
        v-loading="loading"
        :data="errorGroups"
        style="width: 100%"
        row-key="id"
      >
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="stack-detail">
              <pre v-if="row._stackTrace">{{ row._stackTrace }}</pre>
              <el-empty v-else description="暂无堆栈信息" :image-size="60" />
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="error_type" label="错误类型" width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="error-type-pill">{{ row.error_type }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="error_message" label="错误信息" min-width="300" show-overflow-tooltip />
        <el-table-column prop="app_name" label="应用" width="140" show-overflow-tooltip />
        <el-table-column prop="count" label="次数" width="100" sortable align="right">
          <template #default="{ row }">
            <span class="count-badge">{{ row.count }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="first_seen" label="首次出现" width="180" sortable>
          <template #default="{ row }">{{ formatTime(row.first_seen) }}</template>
        </el-table-column>
        <el-table-column prop="last_seen" label="最近出现" width="180" sortable>
          <template #default="{ row }">{{ formatTime(row.last_seen) }}</template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="fetchErrorGroups"
          @current-change="fetchErrorGroups"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../utils/api'
import { formatTime } from '../utils/format'

const appId = ref('')
const loading = ref(false)
const appList = ref([])
const errorGroups = ref([])
const page = ref(1)
const pageSize = ref(20)
const total = ref(0)

const fetchApps = async () => {
  try {
    const res = await api.get('/admin/apps')
    const data = res.data || res
    appList.value = data.records || data.list || (Array.isArray(data) ? data : [])
  } catch (e) {
    ElMessage.error('获取应用列表失败')
  }
}

const fetchErrorGroups = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    if (appId.value) params.app_id = appId.value
    const res = await api.get('/stats/errors/groups', { params })
    const data = res || {}
    const list = data.records || data.items || data.list || (Array.isArray(data) ? data : [])
    errorGroups.value = list.map(item => ({
      ...item,
      error_type: item.errorType || item.error_type,
      error_message: item.message || item.error_message,
      stack_trace: item.stackSummary || item.stack_trace || item.stackTrace || '',
      first_seen: item.firstSeen || item.first_seen,
      last_seen: item.lastSeen || item.last_seen
    }))
    total.value = data.total || list.length
  } catch (e) {
    ElMessage.error('获取错误列表失败')
    errorGroups.value = []
  } finally {
    loading.value = false
  }
}

const handleFilterChange = () => {
  page.value = 1
  fetchErrorGroups()
}

onMounted(() => {
  fetchApps()
  fetchErrorGroups()
})
</script>

<style scoped>
.errors-page { animation: page-enter 0.4s ease; }

.error-type-pill {
  display: inline-block;
  padding: 3px 10px;
  background: var(--apm-danger-bg);
  color: var(--apm-danger);
  font-size: 12px;
  font-weight: 600;
  border-radius: 6px;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.count-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 22px;
  padding: 0 8px;
  background: var(--apm-warning-bg);
  color: var(--apm-warning);
  font-size: 12px;
  font-weight: 600;
  border-radius: 11px;
}

.stack-detail {
  padding: 12px 24px;
}
.stack-detail pre {
  background: #1e293b;
  color: #e2e8f0;
  border-radius: var(--apm-radius-sm);
  padding: 16px;
  font-family: var(--apm-font-mono);
  font-size: 12px;
  line-height: 1.7;
  overflow-x: auto;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 400px;
  overflow-y: auto;
}
</style>
