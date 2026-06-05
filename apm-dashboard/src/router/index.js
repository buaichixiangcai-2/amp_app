import { createRouter, createWebHistory } from 'vue-router'
import { STORAGE_KEYS } from '../utils/constants'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue')
  },
  {
    path: '/',
    component: () => import('../layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { title: '实时大盘' }
      },
      {
        path: 'apps',
        name: 'Apps',
        component: () => import('../views/Apps.vue'),
        meta: { title: '应用管理' }
      },
      {
        path: 'endpoints',
        name: 'Endpoints',
        component: () => import('../views/Endpoints.vue'),
        meta: { title: '接口排行' }
      },
      {
        path: 'errors',
        name: 'Errors',
        component: () => import('../views/Errors.vue'),
        meta: { title: '错误分析' }
      },
      {
        path: 'topology',
        name: 'Topology',
        component: () => import('../views/Topology.vue'),
        meta: { title: '应用拓扑' }
      },
      {
        path: 'alerts',
        name: 'Alerts',
        component: () => import('../views/Alerts.vue'),
        meta: { title: '告警管理' }
      },
      {
        path: 'users',
        name: 'Users',
        component: () => import('../views/Users.vue'),
        meta: { title: '用户管理' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem(STORAGE_KEYS.ACCESS_TOKEN)
  if (to.path !== '/login' && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/dashboard')
  } else {
    next()
  }
})

export default router
