<template>
  <div class="dashboard">
    <!-- 欢迎区域 -->
    <div class="welcome-section">
      <h1 class="page-heading">实时大盘</h1>
      <p class="page-desc">监控系统整体运行状态，数据每 5 秒自动刷新</p>
    </div>

    <!-- 应用选择器 -->
    <div class="app-filter">
      <el-select v-model="selectedAppId" placeholder="全部应用" clearable @change="handleAppChange" class="app-select" size="large">
        <el-option label="全部应用" :value="null" />
        <el-option v-for="app in apps" :key="app.id" :label="app.name" :value="app.id" />
      </el-select>
    </div>

    <!-- Stat 卡片 -->
    <div class="stat-grid">
      <div v-for="card in statCards" :key="card.label" class="stat-card">
        <div class="stat-icon" :style="{ background: card.gradient }">
          <el-icon :size="20"><component :is="card.icon" /></el-icon>
        </div>
        <div class="stat-body">
          <span class="stat-value">{{ card.value }}</span>
          <span class="stat-label">{{ card.label }}</span>
        </div>
      </div>
    </div>

    <!-- 趋势图 -->
    <div class="section-card chart-section">
      <div class="section-header">
        <h3>QPS / 错误率趋势</h3>
        <span class="section-hint">近 1 小时</span>
      </div>
      <div ref="trendChart" class="chart-area"></div>
    </div>

    <!-- 底部双栏 -->
    <div class="bottom-grid">
      <!-- 实时指标 -->
      <div class="section-card">
        <div class="section-header">
          <h3>实时指标</h3>
        </div>
        <div class="metrics-grid">
          <div v-for="m in metricItems" :key="m.label" class="metric-item">
            <span class="metric-value">{{ m.value }}</span>
            <span class="metric-label">{{ m.label }}</span>
          </div>
        </div>
      </div>

      <!-- Top 慢接口 -->
      <div class="section-card">
        <div class="section-header">
          <h3>Top 慢接口</h3>
        </div>
        <div class="top-list">
          <div v-for="(item, i) in (realtime.top_slow || [])" :key="i" class="top-item">
            <span class="top-rank">{{ i + 1 }}</span>
            <span class="top-name">{{ item.name }}</span>
            <span :class="['top-value', { slow: item.p95_ms > SLOW_LATENCY_MS }]">{{ item.p95_ms }} ms</span>
          </div>
          <div v-if="!(realtime.top_slow || []).length" class="empty-hint">暂无数据</div>
        </div>
      </div>

      <!-- Top 错误 -->
      <div class="section-card">
        <div class="section-header">
          <h3>Top 错误</h3>
        </div>
        <div class="top-list">
          <div v-for="(item, i) in (realtime.top_error || [])" :key="i" class="top-item">
            <span class="top-rank error">{{ i + 1 }}</span>
            <span class="top-name">{{ item.error_type }}</span>
            <span class="top-value badge">{{ item.count }}</span>
          </div>
          <div v-if="!(realtime.top_error || []).length" class="empty-hint">暂无数据</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { TrendCharts, Warning, Timer, DataLine } from '@element-plus/icons-vue'
import api from '../utils/api'
import { SLOW_LATENCY_MS, REALTIME_REFRESH_MS, TREND_REFRESH_MS, TREND_WINDOW_SECONDS, APP_LIST_PAGE_SIZE } from '../utils/constants'

const apps = ref([])
const selectedAppId = ref(null)
const realtime = ref({})
const trendChart = ref(null)
let chart = null
let refreshTimer = null
let trendTimer = null

const statCards = computed(() => [
  { label: '实时 QPS', value: realtime.value.qps || 0, icon: TrendCharts, gradient: 'var(--apm-accent-blue)' },
  { label: '错误率', value: ((realtime.value.error_rate || 0) * 100).toFixed(2) + '%', icon: Warning, gradient: 'var(--apm-accent-amber)' },
  { label: 'P95 耗时', value: (realtime.value.p95_ms || 0) + ' ms', icon: Timer, gradient: 'var(--apm-accent-emerald)' },
  { label: 'P99 耗时', value: (realtime.value.p99_ms || 0) + ' ms', icon: DataLine, gradient: 'var(--apm-accent-rose)' }
])

const metricItems = computed(() => [
  { label: '总调用量', value: (realtime.value.total_count || 0).toLocaleString() },
  { label: '错误数', value: (realtime.value.error_count || 0).toLocaleString() },
  { label: 'P50', value: (realtime.value.p50_ms || 0) + ' ms' },
  { label: 'P95', value: (realtime.value.p95_ms || 0) + ' ms' },
  { label: 'P99', value: (realtime.value.p99_ms || 0) + ' ms' }
])

const fetchApps = async () => {
  try {
    const res = await api.get('/admin/apps', { params: { page: 1, size: APP_LIST_PAGE_SIZE } })
    apps.value = res.records || []
    if (apps.value.length > 0) selectedAppId.value = apps.value[0].id
  } catch (error) { ElMessage.error('获取应用列表失败') }
}

const handleAppChange = () => { fetchRealtime(); fetchTrend() }

const fetchRealtime = async () => {
  try {
    const params = { window: '60s' }
    if (selectedAppId.value) params.app_id = selectedAppId.value
    realtime.value = await api.get('/stats/realtime', { params })
  } catch (error) { /* 实时数据获取失败时保持上次数据 */ }
}

const fetchTrend = async () => {
  try {
    const now = Math.floor(Date.now() / 1000)
    const params = { start_time: now - TREND_WINDOW_SECONDS, end_time: now }
    if (selectedAppId.value) params.app_id = selectedAppId.value
    const data = await api.get('/stats/trend', { params })
    renderChart(data || [])
  } catch (error) { /* 趋势数据获取失败时保持上次图表 */ }
}

const renderChart = (data) => {
  if (!chart && trendChart.value) chart = echarts.init(trendChart.value)
  if (!chart) return

  const times = data.map(d => new Date(d.time * 1000).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' }))

  chart.setOption({
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(15, 23, 42, 0.92)',
      borderColor: 'transparent',
      textStyle: { color: '#e2e8f0', fontSize: 12 },
      padding: [10, 14], borderRadius: 8,
      axisPointer: { type: 'cross', crossStyle: { color: '#94a3b8' } }
    },
    legend: {
      data: ['QPS', '错误率'], top: 0, right: 0,
      itemWidth: 12, itemHeight: 12, itemGap: 20,
      textStyle: { color: '#64748b', fontSize: 12 }
    },
    grid: { top: 40, right: 60, bottom: 24, left: 48 },
    xAxis: {
      type: 'category', data: times,
      axisLine: { lineStyle: { color: '#e2e8f0' } },
      axisTick: { show: false },
      axisLabel: { color: '#94a3b8', fontSize: 11 }
    },
    yAxis: [
      {
        type: 'value', name: 'QPS',
        nameTextStyle: { color: '#94a3b8', fontSize: 11, padding: [0, 40, 0, 0] },
        axisLine: { show: false }, axisTick: { show: false },
        axisLabel: { color: '#94a3b8', fontSize: 11 },
        splitLine: { lineStyle: { color: '#f1f5f9', type: 'dashed' } }
      },
      {
        type: 'value', name: '错误率',
        nameTextStyle: { color: '#94a3b8', fontSize: 11, padding: [0, 0, 0, 40] },
        axisLine: { show: false }, axisTick: { show: false },
        axisLabel: { color: '#94a3b8', fontSize: 11, formatter: '{value}%' },
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: 'QPS', type: 'line', data: data.map(d => d.qps), smooth: true,
        symbol: 'circle', symbolSize: 6, showSymbol: false,
        lineStyle: { width: 2.5, color: '#3b82f6' },
        itemStyle: { color: '#3b82f6' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(59, 130, 246, 0.2)' },
          { offset: 1, color: 'rgba(59, 130, 246, 0.02)' }
        ]) }
      },
      {
        name: '错误率', type: 'line', yAxisIndex: 1,
        data: data.map(d => (d.error_rate * 100).toFixed(2)), smooth: true,
        symbol: 'circle', symbolSize: 6, showSymbol: false,
        lineStyle: { width: 2.5, color: '#f59e0b' },
        itemStyle: { color: '#f59e0b' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(245, 158, 11, 0.15)' },
          { offset: 1, color: 'rgba(245, 158, 11, 0.02)' }
        ]) }
      }
    ],
    animationDuration: 800, animationEasing: 'cubicOut'
  })
}

onMounted(async () => {
  await fetchApps()
  fetchRealtime()
  fetchTrend()
  refreshTimer = setInterval(fetchRealtime, REALTIME_REFRESH_MS)
  trendTimer = setInterval(fetchTrend, TREND_REFRESH_MS)
})

onUnmounted(() => {
  if (refreshTimer) clearInterval(refreshTimer)
  if (trendTimer) clearInterval(trendTimer)
  if (chart) chart.dispose()
})
</script>

<style scoped>
.dashboard {
  animation: page-enter 0.4s ease;
}

/* App Filter */
.app-filter {
  margin-bottom: 24px;
}
.app-select {
  width: 240px;
}

/* Stat Grid */
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 20px;
}
.stat-card {
  background: var(--apm-bg-card);
  border-radius: var(--apm-radius-md);
  border: 1px solid var(--apm-border-light);
  padding: 20px;
  display: flex;
  align-items: center;
  gap: 14px;
  transition: var(--apm-transition);
}
.stat-card:hover {
  box-shadow: var(--apm-shadow-md);
  transform: translateY(-2px);
}
.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}
.stat-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.stat-value {
  font-size: 22px;
  font-weight: 700;
  color: var(--apm-text-primary);
  letter-spacing: -0.02em;
  font-variant-numeric: tabular-nums;
}
.stat-label {
  font-size: 12px;
  color: var(--apm-text-muted);
  font-weight: 500;
}

/* Section Card */
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.section-header h3 {
  font-size: 14px;
  font-weight: 600;
  color: var(--apm-text-primary);
}
.section-hint {
  font-size: 12px;
  color: var(--apm-text-muted);
}
.chart-area {
  height: 320px;
}

/* Bottom Grid */
.bottom-grid {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 16px;
}

/* Metrics */
.metrics-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}
.metric-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  background: var(--apm-bg);
  border-radius: var(--apm-radius-sm);
  transition: var(--apm-transition-fast);
}
.metric-item:hover { background: var(--apm-primary-bg); }
.metric-value {
  font-size: 15px;
  font-weight: 700;
  color: var(--apm-text-primary);
  font-variant-numeric: tabular-nums;
}
.metric-label {
  font-size: 11px;
  color: var(--apm-text-muted);
  font-weight: 500;
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

/* Top List */
.top-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.top-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: var(--apm-radius-sm);
  transition: var(--apm-transition-fast);
}
.top-item:hover { background: var(--apm-bg); }
.top-rank {
  width: 22px;
  height: 22px;
  border-radius: 6px;
  background: var(--apm-primary-bg);
  color: var(--apm-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  flex-shrink: 0;
}
.top-rank.error {
  background: var(--apm-danger-bg);
  color: var(--apm-danger);
}
.top-name {
  flex: 1;
  font-size: 13px;
  color: var(--apm-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.top-value {
  font-size: 12px;
  font-weight: 600;
  color: var(--apm-text-secondary);
  font-variant-numeric: tabular-nums;
  flex-shrink: 0;
}
.top-value.slow {
  color: var(--apm-danger);
}
.top-value.badge {
  background: var(--apm-danger-bg);
  color: var(--apm-danger);
  padding: 1px 8px;
  border-radius: 10px;
}
.empty-hint {
  text-align: center;
  padding: 24px;
  font-size: 13px;
  color: var(--apm-text-muted);
}
</style>
