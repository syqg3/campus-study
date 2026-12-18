<template>
  <div class="home">
    <!-- 顶部横幅 -->
    <section class="hero">
      <div class="hero-main">
        <div class="hero-badge">校园智学 · 一站式学习互助平台</div>
        <h1>课程答疑、二手资料、同伴互助<br />都在这里</h1>
        <p class="hero-sub">AI 助教随时解答课程问题，二手教材与笔记低成本循环，和同学一起交流复习经验。</p>
        <div class="hero-search">
          <el-input
            v-model="keyword"
            size="large"
            placeholder="搜索二手资料，如：数据结构、考研真题"
            clearable
            @keyup.enter="search"
          >
            <template #append>
              <el-button @click="search">搜索资料</el-button>
            </template>
          </el-input>
        </div>
        <div class="hero-actions">
          <el-button size="large" class="btn-main" @click="router.push('/ai-chat')">去问 AI 助教</el-button>
          <el-button size="large" class="btn-ghost" @click="router.push('/materials')">逛二手资料</el-button>
        </div>
      </div>
      <div class="hero-side">
        <div class="hero-card">
          <div class="hc-label">在售学习资料</div>
          <div class="hc-num">{{ fmt(stats.materials) }}</div>
          <div class="hc-foot">教材 · 笔记 · 真题 · 题库</div>
        </div>
        <div class="hero-card small">
          <div class="hc-label">热门推荐</div>
          <div class="hc-title">{{ hot[0]?.title || '加载中…' }}</div>
          <div class="hc-price" v-if="hot[0]">¥{{ hot[0].price }}</div>
        </div>
      </div>
    </section>

    <!-- 数据概览 -->
    <section class="stats">
      <div class="stat-card" v-for="s in statCards" :key="s.label">
        <div class="stat-dot" :style="{ background: s.color }">{{ s.short }}</div>
        <div class="stat-body">
          <div class="stat-num">{{ fmt(s.value) }}</div>
          <div class="stat-label">{{ s.label }}</div>
        </div>
      </div>
    </section>

    <!-- 功能入口 -->
    <section class="block">
      <div class="block-head">
        <h3>功能入口</h3>
        <span class="block-sub">按需进入对应模块</span>
      </div>
      <div class="entries">
        <div class="entry" v-for="e in entries" :key="e.to" @click="router.push(e.to)">
          <div class="entry-icon" :style="{ background: e.bg, color: e.color }">
            <span class="entry-svg" v-html="e.svg"></span>
          </div>
          <div class="entry-title">{{ e.title }}</div>
          <div class="entry-desc">{{ e.desc }}</div>
          <div class="entry-arrow">进入模块 →</div>
        </div>
      </div>
    </section>

    <!-- 热门资料 -->
    <section class="block">
      <div class="block-head">
        <h3>热门在售资料</h3>
        <router-link class="more" to="/materials">查看全部 →</router-link>
      </div>
      <div class="goods">
        <div
          class="good"
          v-for="m in hot"
          :key="m.materialId"
          @click="router.push(`/materials/${m.materialId}`)"
        >
          <div class="good-cover" :style="{ background: coverBg(m.category) }">
            {{ categoryText(m.category) }}
          </div>
          <div class="good-body">
            <div class="good-title">{{ m.title }}</div>
            <div class="good-meta">
              <el-tag size="small" effect="plain">{{ categoryText(m.category) }}</el-tag>
              <span>{{ conditionText(m.conditionLevel) }}</span>
            </div>
            <div class="good-foot">
              <span class="good-price">¥{{ m.price }}</span>
              <span class="good-views">{{ m.viewCount ?? 0 }} 次浏览</span>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-if="!loading && !hot.length" description="暂无在售资料" :image-size="80" />
    </section>

    <!-- 社区最新帖子 -->
    <section class="block">
      <div class="block-head">
        <h3>社区最新帖子</h3>
        <router-link class="more" to="/community">进入社区 →</router-link>
      </div>
      <div class="posts">
        <div class="post" v-for="p in posts" :key="p.postId" @click="router.push('/community')">
          <div class="post-title">{{ p.title }}</div>
          <div class="post-content">{{ p.content }}</div>
          <div class="post-meta">
            <span>回复 {{ p.replyCount ?? 0 }}</span>
            <span>点赞 {{ p.likeCount ?? 0 }}</span>
            <span class="post-time">{{ fmtDate(p.createdAt) }}</span>
          </div>
        </div>
      </div>
      <el-empty v-if="!loading && !posts.length" description="还没有帖子，来发第一帖吧" :image-size="80" />
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { pageMaterials } from '@/api/material'
import { pagePosts } from '@/api/community'
import { pageMyOrders } from '@/api/order'
import { getAiHistory } from '@/api/ai'

const router = useRouter()
const keyword = ref('')
const loading = ref(true)
const hot = ref([])
const posts = ref([])
const stats = ref({ materials: null, posts: null, orders: null, aiCount: null })

const fmt = (v) => (v == null ? '—' : Number(v).toLocaleString('zh-CN'))
const fmtDate = (t) => (t ? String(t).slice(0, 10) : '')

const categoryText = (c) => ({ 1: '教材', 2: '笔记', 3: '考研真题', 4: '复习 PPT', 5: '电子题库' }[c] || '其他')
const conditionText = (v) => ({ 1: '七成新及以下', 2: '八成新', 3: '九成新', 4: '全新' }[v] || '')
const coverBg = (c) =>
  ({
    1: 'linear-gradient(135deg, #4f8cff, #2f6bff)',
    2: 'linear-gradient(135deg, #34d399, #10b981)',
    3: 'linear-gradient(135deg, #fbbf24, #f59e0b)',
    4: 'linear-gradient(135deg, #a78bfa, #7c5cff)',
    5: 'linear-gradient(135deg, #22d3ee, #06b6d4)',
  }[c] || 'linear-gradient(135deg, #94a3b8, #64748b)')

const statCards = computed(() => [
  { label: '在售资料', short: '资', value: stats.value.materials, color: '#2f6bff' },
  { label: '社区帖子', short: '帖', value: stats.value.posts, color: '#10b981' },
  { label: '我的订单', short: '单', value: stats.value.orders, color: '#f59e0b' },
  { label: '我的答疑', short: '答', value: stats.value.aiCount, color: '#7c5cff' },
])

const svg = (paths) =>
  `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${paths}</svg>`

const entries = [
  {
    to: '/ai-chat',
    title: 'AI 答疑',
    desc: '课程问题随时问，回答附推荐资料',
    bg: '#eef4ff',
    color: '#2f6bff',
    svg: svg('<path d="M4 5h16v10H9l-5 4z"/><path d="M8 9h8M8 12h5"/>'),
  },
  {
    to: '/materials',
    title: '二手资料',
    desc: '教材、笔记、真题低价循环',
    bg: '#e9f9f0',
    color: '#10b981',
    svg: svg('<path d="M4 5a2 2 0 0 1 2-2h12v16H6a2 2 0 0 0-2 2z"/><path d="M4 19a2 2 0 0 1 2-2h12"/>'),
  },
  {
    to: '/community',
    title: '互助社区',
    desc: '发帖交流，分享笔记与经验',
    bg: '#fff4e6',
    color: '#ea8a1f',
    svg: svg('<circle cx="9" cy="8" r="3"/><path d="M3 20a6 6 0 0 1 12 0"/><path d="M16 5.5a3 3 0 0 1 0 5.8"/><path d="M21 20a6 6 0 0 0-4-5.6"/>'),
  },
  {
    to: '/orders',
    title: '我的订单',
    desc: '查看订单进度与历史记录',
    bg: '#f3eeff',
    color: '#7c5cff',
    svg: svg('<path d="M6 3h12v18l-3-2-3 2-3-2-3 2z"/><path d="M9 8h6M9 12h6"/>'),
  },
]

function search() {
  const kw = keyword.value.trim()
  router.push({ path: '/materials', query: kw ? { keyword: kw } : {} })
}

async function load() {
  const [m, c, o, a] = await Promise.allSettled([
    pageMaterials({ page: 1, size: 8 }),
    pagePosts({ page: 1, size: 3 }),
    pageMyOrders({ page: 1, size: 1 }),
    getAiHistory({ page: 1, size: 100 }),
  ])
  if (m.status === 'fulfilled') {
    hot.value = m.value.records || []
    stats.value.materials = m.value.total
  }
  if (c.status === 'fulfilled') {
    posts.value = c.value.records || []
    stats.value.posts = c.value.total
  }
  if (o.status === 'fulfilled') stats.value.orders = o.value.total
  if (a.status === 'fulfilled') {
    // 历史接口返回数组而非分页对象，按数组长度统计
    stats.value.aiCount = Array.isArray(a.value) ? a.value.length : (a.value?.total ?? 0)
  }
  loading.value = false
}

onMounted(load)
</script>

<style scoped>
/* ---------- 顶部横幅 ---------- */
.hero {
  position: relative;
  overflow: hidden;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 32px;
  padding: 36px 44px 68px;
  border-radius: 18px;
  color: #fff;
  background: linear-gradient(120deg, #3b6fff 0%, #5b5bf0 55%, #7a5cff 100%);
  box-shadow: 0 12px 30px rgba(59, 111, 255, 0.22);
}
.hero::before {
  content: '';
  position: absolute;
  right: -70px;
  top: -90px;
  width: 260px;
  height: 260px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.09);
}
.hero::after {
  content: '';
  position: absolute;
  right: 160px;
  bottom: -110px;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.06);
}
.hero-main {
  position: relative;
  z-index: 1;
  max-width: 600px;
}
.hero-badge {
  display: inline-block;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.18);
  font-size: 12px;
  letter-spacing: 0.5px;
}
.hero h1 {
  margin: 14px 0 10px;
  font-size: 32px;
  line-height: 1.35;
  font-weight: 700;
  letter-spacing: 0.5px;
}
.hero-sub {
  margin: 0 0 22px;
  font-size: 14px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.84);
}
.hero-search {
  max-width: 520px;
}
.hero-search :deep(.el-input__wrapper) {
  border-radius: 10px 0 0 10px;
  box-shadow: none;
  padding-left: 14px;
}
.hero-search :deep(.el-input-group__append) {
  border-radius: 0 10px 10px 0;
  background: #fff;
  color: #2f6bff;
  font-weight: 600;
  box-shadow: none;
  border: none;
  padding: 0 18px;
}
.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 20px;
}
.hero-actions .el-button {
  height: 40px;
  padding: 0 22px;
  border-radius: 999px;
  font-weight: 600;
  margin: 0;
}
.hero-actions .el-button + .el-button {
  margin-left: 0;
}
.hero-actions .btn-main {
  background: #fff;
  color: #2f6bff;
  border: none;
  box-shadow: 0 6px 16px rgba(15, 30, 80, 0.18);
}
.hero-actions .btn-main:hover,
.hero-actions .btn-main:focus {
  background: #f0f5ff;
  color: #2f6bff;
}
.hero-actions .btn-ghost {
  background: rgba(255, 255, 255, 0.14);
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.45);
}
.hero-actions .btn-ghost:hover,
.hero-actions .btn-ghost:focus {
  background: rgba(255, 255, 255, 0.24);
  color: #fff;
  border-color: rgba(255, 255, 255, 0.7);
}

/* 右侧玻璃卡 */
.hero-side {
  position: relative;
  z-index: 1;
  width: 280px;
  flex-shrink: 0;
}
.hero-card {
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 14px;
  padding: 16px 18px;
  backdrop-filter: blur(6px);
}
.hero-card.small {
  margin-top: 12px;
  transform: translateX(22px);
}
.hc-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.82);
}
.hc-num {
  font-size: 34px;
  font-weight: 700;
  line-height: 1.25;
  margin-top: 2px;
}
.hc-foot {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.72);
  margin-top: 2px;
}
.hc-title {
  margin-top: 6px;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.hc-price {
  margin-top: 4px;
  font-size: 16px;
  font-weight: 700;
  color: #ffe08a;
}

/* ---------- 数据概览（叠在横幅底部） ---------- */
.stats {
  position: relative;
  z-index: 2;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin: -38px 16px 0;
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  padding: 16px 20px;
  box-shadow: 0 6px 20px rgba(31, 45, 61, 0.08);
}
.stat-dot {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  flex-shrink: 0;
}
.stat-num {
  font-size: 24px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.15;
}
.stat-label {
  font-size: 12px;
  color: #7a8aa0;
  margin-top: 2px;
}

/* ---------- 通用区块 ---------- */
.block {
  margin-top: 30px;
}
.block-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 14px;
}
.block-head h3 {
  margin: 0;
  padding-left: 10px;
  border-left: 4px solid #2f6bff;
  border-radius: 2px;
  font-size: 18px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.2;
}
.block-sub {
  font-size: 12px;
  color: #94a3b8;
}
.more {
  color: #2f6bff;
  font-size: 13px;
  text-decoration: none;
}
.more:hover {
  text-decoration: underline;
}

/* ---------- 功能入口 ---------- */
.entries {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
.entry {
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  padding: 20px;
  cursor: pointer;
  transition: all 0.2s;
}
.entry:hover {
  transform: translateY(-3px);
  border-color: #dbe6ff;
  box-shadow: 0 10px 24px rgba(31, 45, 61, 0.08);
}
.entry-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  margin-bottom: 14px;
}
.entry-svg {
  display: inline-flex;
}
.entry-svg :deep(svg) {
  width: 24px;
  height: 24px;
}
.entry-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2d3d;
}
.entry-desc {
  margin-top: 4px;
  font-size: 12.5px;
  line-height: 1.6;
  color: #7a8aa0;
}
.entry-arrow {
  margin-top: 12px;
  font-size: 12.5px;
  color: #2f6bff;
}

/* ---------- 热门资料 ---------- */
.goods {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
.good {
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.2s;
}
.good:hover {
  transform: translateY(-3px);
  border-color: #dbe6ff;
  box-shadow: 0 10px 24px rgba(31, 45, 61, 0.08);
}
.good-cover {
  height: 72px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.95);
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 3px;
}
.good-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 12px 14px 14px;
}
.good-title {
  height: 42px;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
  color: #1f2d3d;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.good-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 8px 0 10px;
  font-size: 12px;
  color: #7a8aa0;
}
.good-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
}
.good-price {
  font-size: 17px;
  font-weight: 700;
  color: #f56c6c;
}
.good-views {
  font-size: 12px;
  color: #a0aec0;
}

/* ---------- 社区帖子 ---------- */
.posts {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.post {
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  padding: 18px 20px;
  cursor: pointer;
  transition: all 0.2s;
}
.post:hover {
  transform: translateY(-3px);
  border-color: #dbe6ff;
  box-shadow: 0 10px 24px rgba(31, 45, 61, 0.08);
}
.post-title {
  font-size: 14.5px;
  font-weight: 600;
  color: #1f2d3d;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.post-content {
  margin: 8px 0 12px;
  height: 44px;
  font-size: 13px;
  line-height: 1.7;
  color: #5a6b82;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.post-meta {
  display: flex;
  gap: 14px;
  font-size: 12px;
  color: #94a3b8;
}
.post-time {
  margin-left: auto;
}

@media (max-width: 1024px) {
  .hero {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-side {
    display: none;
  }
  .entries,
  .goods {
    grid-template-columns: repeat(2, 1fr);
  }
  .posts {
    grid-template-columns: 1fr;
  }
  .stats {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
