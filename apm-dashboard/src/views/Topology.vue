<template>
  <div class="topology-page">
    <div class="welcome-section">
      <h1 class="page-heading">应用拓扑</h1>
      <p class="page-desc">服务间调用关系可视化，理解系统架构</p>
    </div>

    <div class="section-card">
      <div class="card-header" style="margin-bottom: 16px">
        <span class="card-title">应用拓扑</span>
        <el-button @click="fetchTopology" :loading="loading">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
      </div>

      <div v-loading="loading" class="topology-container">
        <div v-if="!loading && isEmpty" class="empty-state">
          <div class="empty-icon">
            <el-icon :size="48"><Share /></el-icon>
          </div>
          <p class="empty-text">暂无拓扑数据</p>
          <p class="empty-hint">接入 SDK 并发送请求后将自动展示服务拓扑</p>
        </div>
        <div v-else ref="chartRef" class="chart-wrapper" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Share } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import api from '../utils/api'

const loading = ref(false)
const isEmpty = ref(false)
const chartRef = ref(null)
let chartInstance = null

const fetchTopology = async () => {
  loading.value = true
  isEmpty.value = false
  try {
    const res = await api.get('/stats/topology')
    const data = res || {}
    const nodes = data.nodes || []
    const edges = data.edges || data.links || []
    if (!nodes.length) {
      isEmpty.value = true
      return
    }
    await nextTick()
    renderChart(nodes, edges)
  } catch (e) {
    ElMessage.error('获取拓扑数据失败')
    isEmpty.value = true
  } finally {
    loading.value = false
  }
}

const renderChart = (nodes, edges) => {
  if (chartInstance) chartInstance.dispose()
  chartInstance = echarts.init(chartRef.value)

  const graphNodes = nodes.map((node) => ({
    id: node.id || node.name,
    name: node.name,
    symbolSize: calculateNodeSize(node),
    symbol: 'circle',
    itemStyle: {
      color: new echarts.graphic.LinearGradient(0, 0, 1, 1, [
        { offset: 0, color: getNodeColor(node) },
        { offset: 1, color: getNodeColorDark(node) }
      ]),
      borderColor: '#fff',
      borderWidth: 2,
      shadowBlur: 12,
      shadowColor: 'rgba(0, 0, 0, 0.12)'
    },
    label: { show: true, position: 'bottom', fontSize: 12, color: '#64748b', formatter: '{b}' },
    tooltip: {
      formatter: () => {
        const qps = node.qps !== undefined ? node.qps : '-'
        const errorRate = node.error_rate !== undefined ? (node.error_rate * 100).toFixed(2) + '%' : '-'
        return `<div style="font-weight:600;margin-bottom:6px;color:#0f172a">${node.name}</div>` +
               `<div style="color:#64748b;font-size:12px">QPS: <b style="color:#0f172a">${qps}</b></div>` +
               `<div style="color:#64748b;font-size:12px">错误率: <b style="color:#0f172a">${errorRate}</b></div>`
      }
    }
  }))

  const graphEdges = edges.map((edge) => ({
    source: edge.source || edge.from,
    target: edge.target || edge.to,
    lineStyle: {
      color: 'rgba(148, 163, 184, 0.4)',
      width: Math.max(1, Math.min(3, (edge.qps || 1) / 15)),
      curveness: 0.2
    },
    tooltip: {
      formatter: () => {
        const qps = edge.qps !== undefined ? edge.qps : '-'
        const errorRate = edge.error_rate !== undefined ? (edge.error_rate * 100).toFixed(2) + '%' : '-'
        return `<div style="color:#64748b;font-size:12px">${edge.source || edge.from} → ${edge.target || edge.to}</div>` +
               `<div style="color:#64748b;font-size:12px">QPS: <b style="color:#0f172a">${qps}</b></div>`
      }
    }
  }))

  chartInstance.setOption({
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(255, 255, 255, 0.95)',
      borderColor: '#e2e8f0',
      borderWidth: 1,
      textStyle: { color: '#333', fontSize: 13 },
      padding: [10, 14],
      borderRadius: 10,
      extraCssText: 'box-shadow: 0 4px 12px rgba(0,0,0,0.08);'
    },
    series: [{
      type: 'graph',
      layout: 'force',
      data: graphNodes,
      links: graphEdges,
      roam: true,
      draggable: true,
      force: { repulsion: 350, gravity: 0.08, edgeLength: [120, 280], layoutAnimation: true },
      emphasis: { focus: 'adjacency', lineStyle: { width: 3 } },
      edgeSymbol: ['none', 'arrow'],
      edgeSymbolSize: [0, 8]
    }]
  })
}

const calculateNodeSize = (node) => {
  const qps = node.qps || 0
  return Math.max(30, Math.min(80, 30 + Math.log2(qps + 1) * 10))
}

const getNodeColor = (node) => {
  const errorRate = node.error_rate || 0
  if (errorRate > 0.1) return '#ef4444'
  if (errorRate > 0.05) return '#f59e0b'
  if (errorRate > 0.01) return '#3b82f6'
  return '#10b981'
}

const getNodeColorDark = (node) => {
  const errorRate = node.error_rate || 0
  if (errorRate > 0.1) return '#dc2626'
  if (errorRate > 0.05) return '#d97706'
  if (errorRate > 0.01) return '#2563eb'
  return '#059669'
}

const handleResize = () => { chartInstance?.resize() }

onMounted(() => {
  fetchTopology()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
  chartInstance = null
})
</script>

<style scoped>
.topology-page { animation: page-enter 0.4s ease; }

.topology-container {
  min-height: 500px;
  position: relative;
}
.chart-wrapper {
  width: 100%;
  height: 600px;
}
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 500px;
  gap: 12px;
}
.empty-icon {
  width: 80px;
  height: 80px;
  border-radius: 20px;
  background: var(--apm-bg);
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--apm-text-muted);
}
.empty-text {
  font-size: 15px;
  font-weight: 600;
  color: var(--apm-text-primary);
}
.empty-hint {
  font-size: 13px;
  color: var(--apm-text-muted);
}
</style>
