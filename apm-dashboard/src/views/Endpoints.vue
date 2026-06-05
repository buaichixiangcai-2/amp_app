<template>
  <div class="endpoints-page">
    <div class="welcome-section">
      <h1 class="page-heading">接口排行</h1>
      <p class="page-desc">各接口的调用量、耗时、错误率排行分析</p>
    </div>

    <div class="section-card">
      <div class="filter-bar">
        <el-select
          v-model="appId"
          placeholder="选择应用"
          clearable
          filterable
          style="width: 240px"
          @change="fetchEndpoints"
        >
          <el-option
            v-for="app in appList"
            :key="app.id"
            :label="app.name"
            :value="app.id"
          />
        </el-select>
        <el-radio-group v-model="rankType" @change="fetchEndpoints" class="rank-tabs">
          <el-radio-button value="slow">耗时排行</el-radio-button>
          <el-radio-button value="error">错误排行</el-radio-button>
          <el-radio-button value="traffic">流量排行</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <div class="section-card" style="margin-top: 0">
      <el-table v-loading="loading" :data="endpointList" style="width: 100%">
        <el-table-column prop="name" label="接口名" min-width="300" show-overflow-tooltip>
          <template #default="{ row }">
            <code class="endpoint-name">{{ row.name }}</code>
          </template>
        </el-table-column>
        <el-table-column prop="call_count" label="调用量" width="120" sortable align="right">
          <template #default="{ row }">
            <span class="count-value">{{ (row.call_count || 0).toLocaleString() }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="p95_ms" label="P95(ms)" width="140" sortable align="right">
          <template #default="{ row }">
            <span v-if="row.p95_ms > SLOW_LATENCY_MS" class="latency-badge latency-slow">{{ row.p95_ms }} ms</span>
            <span v-else class="latency-badge latency-normal">{{ row.p95_ms }} ms</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../utils/api'
import { SLOW_LATENCY_MS } from '../utils/constants'

const appId = ref('')
const rankType = ref('slow')
const loading = ref(false)
const appList = ref([])
const endpointList = ref([])

const fetchApps = async () => {
  try {
    const res = await api.get('/admin/apps')
    const data = res.data || res
    appList.value = data.records || data.list || (Array.isArray(data) ? data : [])
  } catch (e) {
    ElMessage.error('获取应用列表失败')
  }
}

const fetchEndpoints = async () => {
  loading.value = true
  try {
    const params = { limit: 20 }
    if (appId.value) params.app_id = appId.value
    const res = await api.get('/stats/endpoints/top', { params })
    endpointList.value = res.data || res
  } catch (e) {
    ElMessage.error('获取接口排行数据失败')
    endpointList.value = []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchApps()
  fetchEndpoints()
})
</script>

<style scoped>
.endpoints-page { animation: page-enter 0.4s ease; }

.rank-tabs :deep(.el-radio-button__inner) {
  border-radius: 0;
}

.rank-tabs :deep(.el-radio-button:first-child .el-radio-button__inner) {
  border-radius: 6px 0 0 6px;
}

.rank-tabs :deep(.el-radio-button:last-child .el-radio-button__inner) {
  border-radius: 0 6px 6px 0;
}

.endpoint-name {
  font-family: var(--apm-font-mono);
  font-size: 13px;
  color: var(--apm-text-primary);
  background: var(--apm-bg);
  padding: 2px 8px;
  border-radius: 4px;
}

.count-value {
  font-weight: 600;
  color: var(--apm-text-primary);
  font-variant-numeric: tabular-nums;
}

.latency-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}
.latency-normal {
  background: var(--apm-success-bg);
  color: var(--apm-success);
}
.latency-slow {
  background: var(--apm-danger-bg);
  color: var(--apm-danger);
}
</style>
