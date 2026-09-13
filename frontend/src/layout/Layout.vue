<template>
  <div class="layout">
    <nav class="nav">
      <div class="logo">校园智学助手</div>
      <router-link to="/home">首页</router-link>
      <router-link to="/ai-chat">AI 答疑</router-link>
      <router-link to="/materials">二手资料</router-link>
      <router-link to="/community">互助社区</router-link>
      <router-link to="/orders">我的订单</router-link>
    </nav>
    <main class="main">
      <router-view />
    </main>
  </div>
</template>

<script setup>
</script>

<style scoped>
.layout { display: flex; min-height: 100vh; }
.nav { width: 180px; padding: 16px; background: #1f2d3d; color: #fff; display: flex; flex-direction: column; gap: 12px; }
.nav a { color: #c0c4cc; text-decoration: none; }
.nav a.router-link-active { color: #409eff; }
.logo { font-weight: bold; font-size: 16px; margin-bottom: 12px; }
.main { flex: 1; padding: 20px; }
</style>
