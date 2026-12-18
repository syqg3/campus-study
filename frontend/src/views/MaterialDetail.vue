<template>
  <div class="detail-page">
    <div class="crumb-row">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/materials' }">二手资料</el-breadcrumb-item>
        <el-breadcrumb-item>{{ categoryText(material?.category) }}</el-breadcrumb-item>
        <el-breadcrumb-item>资料详情</el-breadcrumb-item>
      </el-breadcrumb>
      <el-button link type="primary" @click="router.push('/materials')">← 返回列表</el-button>
    </div>

    <!-- 主体：左封面 + 右信息 -->
    <div v-if="material" class="detail-card">
      <div class="cover" :style="{ background: coverBg(material.category) }">
        <div class="cover-deco"></div>
        <div class="cover-cat">{{ categoryText(material.category) }}</div>
        <div class="cover-sub">校园二手学习资料</div>
        <div class="cover-status">在售</div>
      </div>

      <div class="info">
        <h1>{{ material.title }}</h1>
        <div class="tags">
          <el-tag>{{ categoryText(material.category) }}</el-tag>
          <el-tag type="success" effect="plain">{{ conditionText(material.conditionLevel) }}</el-tag>
          <el-tag type="info" effect="plain">支持线下面交 / 线上支付</el-tag>
        </div>

        <div class="price-row">
          <span class="price">¥{{ material.price }}</span>
          <span class="orig" v-if="material.originalPrice">原价 ¥{{ material.originalPrice }}</span>
        </div>

        <div class="facts">
          <div><span class="k">浏览量</span><span class="v">{{ material.viewCount ?? 0 }}</span></div>
          <div><span class="k">卖家编号</span><span class="v">#{{ material.sellerId }}</span></div>
          <div>
            <span class="k">所属课程</span>
            <span class="v">{{ material.courseId ? '课程 #' + material.courseId : '公共资料' }}</span>
          </div>
          <div><span class="k">上架时间</span><span class="v">{{ fmtDate(material.createdAt) }}</span></div>
        </div>

        <div class="actions">
          <el-button type="primary" size="large" class="btn-order" :loading="ordering" @click="createOrder">
            立即下单
          </el-button>
          <el-button size="large" @click="router.push('/materials')">继续逛逛</el-button>
        </div>
        <div class="tip">下单后可在「我的订单」查看进度，卖家确认后按约定完成面交或线上支付。</div>
      </div>
    </div>

    <!-- 加载骨架 -->
    <div v-else-if="loading" class="skeleton-card">
      <el-skeleton :rows="6" animated />
    </div>

    <!-- 不存在 / 已下架 -->
    <div v-else class="not-found">
      <el-empty description="资料不存在或已下架">
        <el-button type="primary" @click="router.push('/materials')">返回资料列表</el-button>
      </el-empty>
    </div>

    <!-- 资料描述 -->
    <section v-if="material" class="desc-card">
      <h3>资料描述</h3>
      <p class="desc">{{ material.description || '卖家暂未填写详细描述。' }}</p>
    </section>

    <!-- 同课程推荐 -->
    <section v-if="material" class="recommend">
      <div class="sec-head">
        <h3>同课程推荐</h3>
        <router-link class="more" to="/materials">查看全部 →</router-link>
      </div>
      <div v-if="recommend.length" class="rec-grid">
        <div class="rec-card" v-for="m in recommend" :key="m.materialId" @click="goDetail(m.materialId)">
          <div class="rec-cover" :style="{ background: coverBg(m.category) }">{{ categoryText(m.category) }}</div>
          <div class="rec-body">
            <div class="rec-title">{{ m.title }}</div>
            <div class="rec-meta">
              <el-tag size="small" effect="plain">{{ categoryText(m.category) }}</el-tag>
              <span>{{ conditionText(m.conditionLevel) }}</span>
            </div>
            <div class="rec-foot">
              <span class="rec-price">¥{{ m.price }}</span>
              <span class="rec-views">{{ m.viewCount ?? 0 }} 次浏览</span>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无同课程推荐" :image-size="80" />
    </section>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMaterial, pageMaterials } from '@/api/material'
import request from '@/api/request'

const route = useRoute()
const router = useRouter()
const material = ref(null)
const recommend = ref([])
const loading = ref(true)
const ordering = ref(false)

const categoryText = (c) => ({ 1: '教材', 2: '笔记', 3: '考研真题', 4: '复习 PPT', 5: '电子题库' }[c] || '其他')
const conditionText = (v) => ({ 1: '七成新及以下', 2: '八成新', 3: '九成新', 4: '全新' }[v] || '成色未知')
const fmtDate = (t) => (t ? String(t).slice(0, 10) : '—')
const coverBg = (c) =>
  ({
    1: 'linear-gradient(135deg, #4f8cff, #2f6bff)',
    2: 'linear-gradient(135deg, #34d399, #10b981)',
    3: 'linear-gradient(135deg, #fbbf24, #f59e0b)',
    4: 'linear-gradient(135deg, #a78bfa, #7c5cff)',
    5: 'linear-gradient(135deg, #22d3ee, #06b6d4)',
  }[c] || 'linear-gradient(135deg, #94a3b8, #64748b)')

async function loadDetail() {
  loading.value = true
  material.value = null
  try {
    material.value = await getMaterial(route.params.id)
  } catch (e) {
    material.value = null
  } finally {
    loading.value = false
  }
  if (material.value) {
    loadRecommend()
  } else {
    recommend.value = []
  }
}

async function loadRecommend() {
  const m = material.value
  try {
    const params = { page: 1, size: 8 }
    if (m.courseId) params.courseId = m.courseId
    else params.category = m.category
    const data = await pageMaterials(params)
    let list = (data.records || []).filter((x) => x.materialId !== m.materialId)

    // 同课程不足 4 条时，用全站在售资料补齐
    if (list.length < 4) {
      const more = await pageMaterials({ page: 1, size: 16 })
      const seen = new Set([String(m.materialId), ...list.map((x) => String(x.materialId))])
      for (const x of more.records || []) {
        if (!seen.has(String(x.materialId))) {
          list.push(x)
          seen.add(String(x.materialId))
        }
        if (list.length >= 4) break
      }
    }
    recommend.value = list.slice(0, 4)
  } catch (e) {
    recommend.value = []
  }
}

function goDetail(id) {
  router.push(`/materials/${id}`)
}

async function createOrder() {
  if (ordering.value) return
  ordering.value = true
  try {
    await request.post('/orders', { materialId: material.value.materialId, tradeType: 1 })
    ElMessage.success('下单成功，正在跳转到我的订单')
    router.push('/orders')
  } catch (e) {
    // 错误提示已由请求拦截器统一弹出
  } finally {
    ordering.value = false
  }
}

onMounted(loadDetail)
watch(() => route.params.id, () => {
  if (route.name === 'MaterialDetail') loadDetail()
})
</script>

<style scoped>
.detail-page {
  max-width: 1080px;
  margin: 0 auto;
}

/* 面包屑行 */
.crumb-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

/* 主体卡片 */
.detail-card {
  display: grid;
  grid-template-columns: 380px 1fr;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(31, 45, 61, 0.06);
}

/* 左侧封面 */
.cover {
  position: relative;
  overflow: hidden;
  min-height: 360px;
  padding: 28px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  color: #fff;
}
.cover-deco {
  position: absolute;
  right: -60px;
  top: -60px;
  width: 200px;
  height: 200px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
}
.cover::after {
  content: '';
  position: absolute;
  left: -50px;
  bottom: -70px;
  width: 180px;
  height: 180px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}
.cover-cat {
  font-size: 40px;
  font-weight: 800;
  letter-spacing: 6px;
  text-shadow: 0 4px 14px rgba(0, 0, 0, 0.14);
}
.cover-sub {
  font-size: 13px;
  letter-spacing: 2px;
  color: rgba(255, 255, 255, 0.85);
}
.cover-status {
  position: absolute;
  left: 20px;
  top: 20px;
  padding: 3px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.22);
  border: 1px solid rgba(255, 255, 255, 0.4);
  font-size: 12px;
}

/* 右侧信息 */
.info {
  display: flex;
  flex-direction: column;
  padding: 32px 36px;
}
.info h1 {
  margin: 0 0 14px;
  font-size: 24px;
  line-height: 1.4;
  color: #1f2d3d;
}
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 18px;
}
.price-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding: 14px 18px;
  border-radius: 12px;
  background: #fff7f5;
  margin-bottom: 20px;
}
.price {
  font-size: 34px;
  font-weight: 800;
  color: #f56c6c;
  line-height: 1;
}
.orig {
  font-size: 14px;
  color: #94a3b8;
  text-decoration: line-through;
}
.facts {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px 14px;
  margin-bottom: 24px;
}
.facts > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  border-radius: 10px;
  background: #f8fafd;
  font-size: 13px;
}
.facts .k {
  color: #7a8aa0;
}
.facts .v {
  color: #1f2d3d;
  font-weight: 600;
}
.actions {
  display: flex;
  gap: 12px;
  margin-top: auto;
}
.actions .el-button {
  height: 44px;
  padding: 0 26px;
  border-radius: 10px;
  font-size: 15px;
  margin: 0;
}
.actions .btn-order {
  box-shadow: 0 8px 18px rgba(47, 107, 255, 0.28);
}
.tip {
  margin-top: 12px;
  font-size: 12px;
  color: #94a3b8;
}

/* 描述 */
.desc-card {
  margin-top: 20px;
  padding: 24px 28px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 16px;
}
.desc-card h3,
.recommend h3 {
  margin: 0;
  padding-left: 10px;
  border-left: 4px solid #2f6bff;
  border-radius: 2px;
  font-size: 17px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.2;
}
.desc {
  margin: 14px 0 0;
  font-size: 14px;
  line-height: 1.9;
  color: #475569;
  white-space: pre-wrap;
}

/* 同课程推荐 */
.recommend {
  margin-top: 28px;
}
.sec-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 14px;
}
.more {
  font-size: 13px;
  color: #2f6bff;
  text-decoration: none;
}
.more:hover {
  text-decoration: underline;
}
.rec-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
.rec-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.2s;
}
.rec-card:hover {
  transform: translateY(-3px);
  border-color: #dbe6ff;
  box-shadow: 0 10px 24px rgba(31, 45, 61, 0.08);
}
.rec-cover {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.95);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 3px;
}
.rec-body {
  display: flex;
  flex-direction: column;
  flex: 1;
  padding: 12px 14px 14px;
}
.rec-title {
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
.rec-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 8px 0 10px;
  font-size: 12px;
  color: #7a8aa0;
}
.rec-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: auto;
}
.rec-price {
  font-size: 17px;
  font-weight: 700;
  color: #f56c6c;
}
.rec-views {
  font-size: 12px;
  color: #a0aec0;
}

/* 加载与空态 */
.skeleton-card {
  padding: 32px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 16px;
}
.not-found {
  padding: 40px 0;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 16px;
}

@media (max-width: 960px) {
  .detail-card {
    grid-template-columns: 1fr;
  }
  .cover {
    min-height: 200px;
  }
  .rec-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
