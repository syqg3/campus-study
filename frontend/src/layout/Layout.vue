<template>
  <div class="layout">
    <header class="topbar">
      <div class="topbar-inner">
        <router-link to="/home" class="brand">
          <span class="brand-mark">智</span>
          <span class="brand-name">校园智学助手</span>
        </router-link>
        <nav class="menu">
          <router-link
            v-for="item in menus"
            :key="item.to"
            :to="item.to"
            class="menu-item"
            :class="{ active: isActive(item.to) }"
          >{{ item.label }}</router-link>
        </nav>
        <div class="user">
          <div class="avatar">{{ avatarText }}</div>
          <span class="nickname">{{ nickname }}</span>
          <el-button link type="primary" @click="logout">退出</el-button>
        </div>
      </div>
    </header>

    <main class="main">
      <router-view />
    </main>

    <footer class="footer">校园智学助手 · 课程 AI 答疑与二手学习资料循环平台</footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()

const menus = [
  { to: '/home', label: '首页' },
  { to: '/ai-chat', label: 'AI 答疑' },
  { to: '/materials', label: '二手资料' },
  { to: '/community', label: '互助社区' },
  { to: '/orders', label: '我的订单' },
]

function isActive(to) {
  return route.path === to || route.path.startsWith(to + '/')
}

const nickname = computed(() => {
  const n = localStorage.getItem('nickname')
  if (n) return n
  const id = localStorage.getItem('userId')
  return id ? `同学${id}` : '未登录'
})

const avatarText = computed(() => nickname.value.slice(0, 1))

function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('userId')
  localStorage.removeItem('nickname')
  router.push('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, #eef4ff 0%, #f5f7fa 280px);
}
.topbar {
  position: sticky;
  top: 0;
  z-index: 100;
  height: 60px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid #e8eef7;
  box-shadow: 0 2px 12px rgba(31, 45, 61, 0.04);
}
.topbar-inner {
  max-width: 1200px;
  height: 100%;
  margin: 0 auto;
  padding: 0 32px;
  display: flex;
  align-items: center;
  gap: 32px;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  flex-shrink: 0;
}
.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #4f8cff, #2f6bff);
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  box-shadow: 0 4px 10px rgba(47, 107, 255, 0.28);
}
.brand-name {
  font-size: 17px;
  font-weight: 700;
  color: #1f2d3d;
  white-space: nowrap;
}
.menu {
  display: flex;
  gap: 6px;
  flex: 1;
}
.menu-item {
  padding: 8px 14px;
  border-radius: 8px;
  color: #5a6b82;
  text-decoration: none;
  font-size: 14px;
  white-space: nowrap;
  transition: all 0.15s;
}
.menu-item:hover {
  color: #2f6bff;
  background: #eef4ff;
}
.menu-item.active {
  color: #2f6bff;
  font-weight: 600;
  background: #eaf2ff;
}
.user {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #dbe8ff;
  color: #2f6bff;
  display: grid;
  place-items: center;
  font-weight: 600;
  font-size: 13px;
}
.nickname {
  font-size: 14px;
  color: #334155;
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.main {
  flex: 1;
  width: 100%;
  max-width: 1200px;
  margin: 0 auto;
  padding: 24px 32px 32px;
  box-sizing: border-box;
}
.footer {
  text-align: center;
  padding: 16px 0 22px;
  color: #94a3b8;
  font-size: 12px;
}
</style>
