<template>
  <div class="orders-page">
    <div class="page-head">
      <div>
        <h2>我的订单</h2>
        <p class="sub">查看订单进度，及时取消或确认收货</p>
      </div>
      <el-button type="primary" @click="router.push('/materials')">去逛资料</el-button>
    </div>

    <!-- 统计卡 -->
    <div class="stats">
      <div class="stat-card" v-for="s in statCards" :key="s.label">
        <div class="stat-dot" :style="{ background: s.color }">{{ s.short }}</div>
        <div>
          <div class="stat-num">{{ s.value }}</div>
          <div class="stat-label">{{ s.label }}</div>
        </div>
      </div>
    </div>

    <!-- 订单表格 -->
    <div class="table-card">
      <div class="tabs">
        <button
          v-for="t in tabs"
          :key="t.key"
          class="tab"
          :class="{ active: activeTab === t.key }"
          @click="activeTab = t.key"
        >
          {{ t.label }}<span class="cnt">{{ countOf(t.key) }}</span>
        </button>
      </div>

      <el-table v-if="filtered.length" :data="filtered" style="width: 100%">
        <el-table-column label="订单号" min-width="210">
          <template #default="{ row }">
            <div class="order-no">{{ row.orderNo }}</div>
            <div class="order-time">{{ fmtTime(row.createdAt) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="资料编号" width="100">
          <template #default="{ row }">#{{ row.materialId }}</template>
        </el-table-column>
        <el-table-column label="金额" width="110" align="right">
          <template #default="{ row }"><span class="amount">¥{{ row.amount }}</span></template>
        </el-table-column>
        <el-table-column label="交易方式" width="110">
          <template #default="{ row }">{{ row.tradeType === 2 ? '线上支付' : '线下面交' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="light">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <el-button v-if="row.status <= 1" link type="danger" @click="cancel(row)">取消订单</el-button>
            <el-button v-else-if="row.status === 2" link type="primary" @click="confirm(row)">确认收货</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-else :description="emptyText">
        <el-button type="primary" @click="router.push('/materials')">去逛资料</el-button>
      </el-empty>
    </div>

    <!-- 底部推荐，填充空白 -->
    <section class="block" v-if="recommend.length">
      <div class="block-head">
        <h3>顺便看看 · 在售资料</h3>
        <router-link class="more" to="/materials">查看全部 →</router-link>
      </div>
      <div class="goods">
        <div
          class="good"
          v-for="m in recommend"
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
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageMyOrders, cancelOrder, confirmOrder } from '@/api/order'
import { pageMaterials } from '@/api/material'

const router = useRouter()
const all = ref([])
const activeTab = ref('all')

const tabs = [
  { key: 'all', label: '全部', match: () => true },
  { key: 'pending', label: '待确认/待支付', match: (o) => o.status <= 1 },
  { key: 'doing', label: '待面交/已支付', match: (o) => o.status === 2 },
  { key: 'done', label: '已完成', match: (o) => o.status === 3 },
  { key: 'closed', label: '已取消/关闭', match: (o) => o.status === 4 || o.status === 5 },
]

const statusText = (s) => ({ 0: '待确认', 1: '待支付', 2: '待面交/已支付', 3: '已完成', 4: '已取消', 5: '超时关闭' }[s] || '未知')
const statusType = (s) => ({ 0: 'info', 1: 'warning', 2: '', 3: 'success', 4: 'info', 5: 'danger' }[s] || '')
const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '—')

const filtered = computed(() => {
  const t = tabs.find((x) => x.key === activeTab.value)
  return all.value.filter(t ? t.match : () => true)
})

const countOf = (key) => {
  const t = tabs.find((x) => x.key === key)
  return all.value.filter(t ? t.match : () => true).length
}

const totalAmount = computed(() =>
  all.value
    .filter((o) => o.status !== 4 && o.status !== 5)
    .reduce((sum, o) => sum + Number(o.amount || 0), 0)
    .toFixed(2),
)

const statCards = computed(() => [
  { label: '全部订单', short: '单', value: all.value.length, color: '#2f6bff' },
  {
    label: '进行中',
    short: '进',
    value: all.value.filter((o) => o.status <= 2).length,
    color: '#f59e0b',
  },
  {
    label: '已完成',
    short: '完',
    value: all.value.filter((o) => o.status === 3).length,
    color: '#10b981',
  },
  { label: '累计消费（元）', short: '额', value: `¥${totalAmount.value}`, color: '#7c5cff' },
])

const emptyText = computed(() => (activeTab.value === 'all' ? '暂无订单，去挑一份合适的资料吧' : '该状态下暂无订单'))

const recommend = ref([])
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

async function loadRecommend() {
  try {
    const data = await pageMaterials({ page: 1, size: 4 })
    recommend.value = data.records || []
  } catch (e) {
    recommend.value = []
  }
}

async function load() {
  try {
    // 订单接口仅支持分页，一次取足当前用户的订单用于统计与筛选
    const data = await pageMyOrders({ page: 1, size: 100 })
    all.value = data.records || []
  } catch (e) {
    all.value = []
  }
}

async function cancel(row) {
  try {
    await ElMessageBox.confirm('确定要取消这个订单吗？取消后不可恢复。', '取消订单', {
      type: 'warning',
      confirmButtonText: '取消订单',
      cancelButtonText: '再想想',
    })
  } catch (e) {
    return
  }
  try {
    await cancelOrder(row.orderId)
    ElMessage.success('订单已取消')
    await load()
  } catch (e) {
    // 错误提示已由请求拦截器统一弹出
  }
}

async function confirm(row) {
  try {
    await ElMessageBox.confirm('确认已经收到资料？确认后订单将完成。', '确认收货', {
      type: 'info',
      confirmButtonText: '确认收货',
      cancelButtonText: '再想想',
    })
  } catch (e) {
    return
  }
  try {
    await confirmOrder(row.orderId)
    ElMessage.success('已确认收货')
    await load()
  } catch (e) {
    // 错误提示已由请求拦截器统一弹出
  }
}

onMounted(() => {
  load()
  loadRecommend()
})
</script>

<style scoped>
.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 18px;
}
.page-head h2 {
  margin: 0;
  font-size: 22px;
  color: #1f2d3d;
}
.sub {
  margin: 6px 0 0;
  font-size: 13px;
  color: #7a8aa0;
}

/* 统计卡 */
.stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 18px;
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 20px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  box-shadow: 0 6px 20px rgba(31, 45, 61, 0.06);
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
  font-size: 23px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.15;
}
.stat-label {
  margin-top: 2px;
  font-size: 12px;
  color: #7a8aa0;
}

/* 表格容器 */
.table-card {
  padding: 18px 22px 22px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(31, 45, 61, 0.05);
}
.tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}
.tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 16px;
  border: 1px solid #e6ecf5;
  border-radius: 999px;
  background: #f8fafd;
  color: #5a6b82;
  font-size: 13px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.15s;
}
.tab:hover {
  color: #2f6bff;
  border-color: #c9dcff;
}
.tab.active {
  background: #2f6bff;
  border-color: #2f6bff;
  color: #fff;
  font-weight: 600;
  box-shadow: 0 6px 14px rgba(47, 107, 255, 0.25);
}
.cnt {
  padding: 0 7px;
  border-radius: 999px;
  background: rgba(31, 45, 61, 0.07);
  font-size: 12px;
  line-height: 18px;
}
.tab.active .cnt {
  background: rgba(255, 255, 255, 0.24);
}

/* 表格细节 */
.orders-page :deep(.el-table th.el-table__cell) {
  background: #f8fafd;
  color: #5a6b82;
  font-weight: 600;
}
.orders-page :deep(.el-table) {
  --el-table-border-color: #eef2f8;
  border-radius: 10px;
}
.order-no {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}
.order-time {
  margin-top: 2px;
  font-size: 12px;
  color: #94a3b8;
}
.amount {
  font-size: 15px;
  font-weight: 700;
  color: #f56c6c;
}
.muted {
  color: #c0c8d4;
}
.el-empty {
  padding: 36px 0;
}

/* 底部推荐 */
.block {
  margin-top: 28px;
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
  font-size: 17px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.2;
}
.more {
  font-size: 13px;
  color: #2f6bff;
  text-decoration: none;
}
.more:hover {
  text-decoration: underline;
}
.goods {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
.good {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.2s;
}
.good:hover {
  transform: translateY(-3px);
  border-color: #dbe6ff;
  box-shadow: 0 10px 24px rgba(31, 45, 61, 0.08);
}
.good-cover {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.95);
  font-size: 18px;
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

@media (max-width: 960px) {
  .stats {
    grid-template-columns: repeat(2, 1fr);
  }
  .goods {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
