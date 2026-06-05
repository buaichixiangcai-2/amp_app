<template>
  <div id="app">
    <router-view v-slot="{ Component }">
      <transition name="fade-slide" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
  </div>
</template>

<script setup>
</script>

<style>
/* ========== Design Tokens ========== */
:root {
  /* Primary */
  --apm-primary: #3b82f6;
  --apm-primary-light: #60a5fa;
  --apm-primary-bg: rgba(59, 130, 246, 0.08);
  --apm-primary-gradient: linear-gradient(135deg, #3b82f6, #6366f1);

  /* Semantic */
  --apm-success: #10b981;
  --apm-success-bg: rgba(16, 185, 129, 0.08);
  --apm-warning: #f59e0b;
  --apm-warning-bg: rgba(245, 158, 11, 0.08);
  --apm-danger: #ef4444;
  --apm-danger-bg: rgba(239, 68, 68, 0.08);
  --apm-info: #6366f1;
  --apm-info-bg: rgba(99, 102, 241, 0.08);

  /* Neutral */
  --apm-bg: #f1f5f9;
  --apm-bg-card: #ffffff;
  --apm-text-primary: #0f172a;
  --apm-text-secondary: #64748b;
  --apm-text-muted: #94a3b8;
  --apm-border: #e2e8f0;
  --apm-border-light: #f1f5f9;

  /* Shadow */
  --apm-shadow-sm: 0 1px 3px rgba(0, 0, 0, 0.06), 0 1px 2px rgba(0, 0, 0, 0.04);
  --apm-shadow-md: 0 4px 6px -1px rgba(0, 0, 0, 0.07), 0 2px 4px -2px rgba(0, 0, 0, 0.05);
  --apm-shadow-lg: 0 10px 15px -3px rgba(0, 0, 0, 0.08), 0 4px 6px -4px rgba(0, 0, 0, 0.05);

  /* Radius */
  --apm-radius-sm: 6px;
  --apm-radius-md: 10px;
  --apm-radius-lg: 14px;

  /* Transition */
  --apm-transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  --apm-transition-fast: all 0.15s cubic-bezier(0.4, 0, 0.2, 1);

  /* Font */
  --apm-font: 'Inter', 'PingFang SC', 'Hiragino Sans GB', 'Microsoft YaHei', sans-serif;
  --apm-font-mono: 'JetBrains Mono', 'Fira Code', 'Consolas', monospace;

  /* Stat card accent colors */
  --apm-accent-blue: linear-gradient(135deg, #3b82f6, #2563eb);
  --apm-accent-amber: linear-gradient(135deg, #f59e0b, #d97706);
  --apm-accent-emerald: linear-gradient(135deg, #10b981, #059669);
  --apm-accent-rose: linear-gradient(135deg, #ef4444, #dc2626);
}

/* ========== Reset ========== */
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: var(--apm-font);
  background-color: var(--apm-bg);
  color: var(--apm-text-primary);
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

#app {
  min-height: 100vh;
}

/* ========== Scrollbar ========== */
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}
::-webkit-scrollbar-track {
  background: transparent;
}
::-webkit-scrollbar-thumb {
  background: var(--apm-text-muted);
  border-radius: 3px;
}
::-webkit-scrollbar-thumb:hover {
  background: var(--apm-text-secondary);
}

/* ========== Route Transition ========== */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

/* ========== Global Card Override ========== */
.el-card {
  border: 1px solid var(--apm-border-light) !important;
  border-radius: var(--apm-radius-md) !important;
  box-shadow: var(--apm-shadow-sm) !important;
  transition: var(--apm-transition) !important;
}
.el-card:hover {
  box-shadow: var(--apm-shadow-md) !important;
}

/* ========== Global Table Override ========== */
.el-table {
  --el-table-border-color: var(--apm-border-light);
  --el-table-header-bg-color: #f8fafc;
  --el-table-header-text-color: var(--apm-text-secondary);
  font-size: 13px;
}
.el-table th.el-table__cell {
  font-weight: 600;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.03em;
}
.el-table td.el-table__cell {
  color: var(--apm-text-primary);
}

/* ========== Global Button Override ========== */
.el-button--primary {
  background: var(--apm-primary-gradient) !important;
  border: none !important;
  font-weight: 500;
}
.el-button--primary:hover {
  opacity: 0.9;
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(59, 130, 246, 0.3);
}

/* ========== Global Tag Override ========== */
.el-tag {
  border: none !important;
  font-weight: 500;
  border-radius: 6px !important;
}

/* ========== Global Pagination Override ========== */
.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

/* ========== Common Utilities ========== */
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

/* Page Animation */
@keyframes page-enter {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}

/* Welcome Section */
.welcome-section { margin-bottom: 24px; }
.page-heading {
  font-size: 22px;
  font-weight: 700;
  color: var(--apm-text-primary);
  letter-spacing: -0.02em;
  margin-bottom: 4px;
}
.page-desc {
  font-size: 13px;
  color: var(--apm-text-muted);
}

/* Section Card */
.section-card {
  background: var(--apm-bg-card);
  border-radius: var(--apm-radius-md);
  border: 1px solid var(--apm-border-light);
  padding: 20px;
  margin-bottom: 20px;
}

/* Card Title */
.card-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--apm-text-primary);
}

/* Status Dot */
.status-dot {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 500;
}
.status-dot::before {
  content: '';
  width: 7px;
  height: 7px;
  border-radius: 50%;
}
.status-active { color: var(--apm-success); }
.status-active::before { background: var(--apm-success); }
.status-inactive { color: var(--apm-text-muted); }
.status-inactive::before { background: var(--apm-text-muted); }
</style>
