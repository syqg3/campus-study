import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/Layout.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/',
    component: Layout,
    redirect: '/home',
    children: [
      { path: 'home', name: 'Home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
      { path: 'ai-chat', name: 'AiChat', component: () => import('@/views/AiChat.vue'), meta: { title: 'AI 答疑' } },
      { path: 'materials', name: 'MaterialList', component: () => import('@/views/MaterialList.vue'), meta: { title: '二手资料' } },
      { path: 'materials/publish', name: 'PublishMaterial', component: () => import('@/views/PublishMaterial.vue'), meta: { title: '发布资料' } },
      { path: 'materials/:id', name: 'MaterialDetail', component: () => import('@/views/MaterialDetail.vue'), meta: { title: '资料详情' } },
      { path: 'community', name: 'Community', component: () => import('@/views/Community.vue'), meta: { title: '互助社区' } },
      { path: 'orders', name: 'OrderList', component: () => import('@/views/OrderList.vue'), meta: { title: '我的订单' } },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
