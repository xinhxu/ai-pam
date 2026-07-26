import { createRouter, createWebHashHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    redirect: '/holdings'
  },
  {
    path: '/holdings',
    name: 'Holdings',
    component: () => import('@/views/HoldingPage.vue')
  },
  {
    path: '/review',
    name: 'Review',
    component: () => import('@/views/ReviewPage.vue')
  },
  {
    path: '/history',
    name: 'History',
    component: () => import('@/views/HistoryPage.vue')
  }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

export default router
