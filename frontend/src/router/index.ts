import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', requiresAuth: false }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/login/register.vue'),
    meta: { title: '注册', requiresAuth: false }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台', icon: 'HomeFilled' }
      },
      {
        path: 'repair/submit',
        name: 'RepairSubmit',
        component: () => import('@/views/repair/submit.vue'),
        meta: { title: '报修提交', icon: 'Plus' }
      },
      {
        path: 'repair/my',
        name: 'MyRepairs',
        component: () => import('@/views/repair/my-repairs.vue'),
        meta: { title: '我的报修', icon: 'Document' }
      },
      {
        path: 'repair/assigned',
        name: 'AssignedRepairs',
        component: () => import('@/views/repair/assigned-repairs.vue'),
        meta: { title: '我的工单', icon: 'Tools', roles: ['ROLE_MAINTENANCE', 'ROLE_ADMIN'] }
      },
      {
        path: 'repair/all',
        name: 'AllRepairs',
        component: () => import('@/views/repair/all-repairs.vue'),
        meta: { title: '全部报修', icon: 'List', roles: ['ROLE_ADMIN'] }
      },
      {
        path: 'repair/detail/:id',
        name: 'RepairDetail',
        component: () => import('@/views/repair/detail.vue'),
        meta: { title: '报修详情', hidden: true }
      },
      {
        path: 'assets',
        name: 'Assets',
        component: () => import('@/views/assets/index.vue'),
        meta: { title: '资产台账', icon: 'Box' }
      },
      {
        path: 'inventory',
        name: 'Inventory',
        component: () => import('@/views/inventory/index.vue'),
        meta: { title: '耗材库存', icon: 'Goods', roles: ['ROLE_ADMIN', 'ROLE_MAINTENANCE'] }
      },
      {
        path: 'statistics',
        name: 'Statistics',
        component: () => import('@/views/statistics/index.vue'),
        meta: { title: '数据统计', icon: 'DataAnalysis', roles: ['ROLE_ADMIN', 'ROLE_MAINTENANCE'] }
      },
      {
        path: 'user/profile',
        name: 'UserProfile',
        component: () => import('@/views/user/profile.vue'),
        meta: { title: '个人中心', icon: 'User', hidden: true }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to, _from, next) => {
  const userStore = useUserStore()
  const token = localStorage.getItem('token')
  
  document.title = to.meta.title ? `${to.meta.title} - 校园智能报修平台` : '校园智能报修平台'
  
  if (to.meta.requiresAuth === false) {
    next()
    return
  }
  
  if (!token) {
    next('/login')
    return
  }
  
  if (!userStore.userInfo) {
    await userStore.getUserInfo()
  }
  
  if (to.meta.roles && Array.isArray(to.meta.roles)) {
    const hasRole = to.meta.roles.some((role: string) => 
      userStore.roles?.includes(role)
    )
    if (!hasRole) {
      next('/dashboard')
      return
    }
  }
  
  next()
})

export default router
