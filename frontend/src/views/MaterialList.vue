<template>
  <div class="material-list">
    <div class="filters">
      <el-input v-model="query.keyword" placeholder="搜索资料标题" clearable style="width: 240px" @keyup.enter="load" />
      <el-select v-model="query.category" placeholder="品类" clearable style="width: 140px">
        <el-option label="教材" :value="1" />
        <el-option label="笔记" :value="2" />
        <el-option label="考研真题" :value="3" />
        <el-option label="复习 PPT" :value="4" />
        <el-option label="电子题库" :value="5" />
      </el-select>
      <el-select v-model="query.conditionLevel" placeholder="成色" clearable style="width: 140px">
        <el-option label="全新" :value="4" />
        <el-option label="九成新" :value="3" />
        <el-option label="八成新" :value="2" />
        <el-option label="七成新及以下" :value="1" />
      </el-select>
      <el-input-number v-model="query.minPrice" :min="0" placeholder="最低价" controls-position="right" />
      <span>-</span>
      <el-input-number v-model="query.maxPrice" :min="0" placeholder="最高价" controls-position="right" />
      <el-button type="primary" @click="load">筛选</el-button>
      <el-button @click="goPublish">发布资料</el-button>
    </div>

    <el-row :gutter="16">
      <el-col v-for="m in list" :key="m.materialId" :span="6">
        <el-card class="card" @click="router.push(`/materials/${m.materialId}`)">
          <div class="title">{{ m.title }}</div>
          <div class="price">¥{{ m.price }}</div>
          <div class="meta">
            <el-tag size="small">{{ categoryText(m.category) }}</el-tag>
            <span>{{ conditionText(m.conditionLevel) }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-empty v-if="!list.length" description="暂无在售资料" />
    <el-pagination
      v-model:current-page="page"
      :page-size="12"
      :total="total"
      layout="prev, pager, next"
      @current-change="load"
    />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { pageMaterials } from '@/api/material'

const route = useRoute()
const router = useRouter()
const query = reactive({
  keyword: typeof route.query.keyword === 'string' ? route.query.keyword : '',
  courseId: null,
  category: null,
  conditionLevel: null,
  minPrice: null,
  maxPrice: null,
})
const list = ref([])
const total = ref(0)
const page = ref(1)

const categoryText = (c) => ({ 1: '教材', 2: '笔记', 3: '考研真题', 4: '复习 PPT', 5: '电子题库' }[c] || '其他')
const conditionText = (v) => ({ 1: '七成新及以下', 2: '八成新', 3: '九成新', 4: '全新' }[v] || '')

async function load() {
  const data = await pageMaterials({ ...query, page: page.value, size: 12 })
  list.value = data.records
  total.value = data.total
}

function goPublish() {
  router.push('/materials/publish')
}

onMounted(load)
</script>

<style scoped>
.filters { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; flex-wrap: wrap; }
.card { cursor: pointer; margin-bottom: 16px; }
.title { font-weight: 600; height: 44px; overflow: hidden; }
.price { color: #f56c6c; font-size: 18px; margin: 8px 0; }
.meta { display: flex; justify-content: space-between; align-items: center; color: #909399; font-size: 12px; }
.el-pagination { justify-content: center; margin-top: 12px; }
</style>
