<template>
  <el-card v-if="material" class="detail">
    <h2>{{ material.title }}</h2>
    <div class="price">¥{{ material.price }}</div>
    <el-descriptions :column="2" border>
      <el-descriptions-item label="品类">{{ material.category }}</el-descriptions-item>
      <el-descriptions-item label="成色">{{ material.conditionLevel }}</el-descriptions-item>
      <el-descriptions-item label="浏览量">{{ material.viewCount }}</el-descriptions-item>
      <el-descriptions-item label="卖家编号">{{ material.sellerId }}</el-descriptions-item>
    </el-descriptions>
    <p class="desc">{{ material.description }}</p>
    <el-button type="primary" @click="createOrder">立即下单</el-button>
  </el-card>
  <el-empty v-else description="资料不存在或已下架" />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getMaterial } from '@/api/material'
import request from '@/api/request'

const route = useRoute()
const router = useRouter()
const material = ref(null)

onMounted(async () => {
  const data = await getMaterial(route.params.id)
  material.value = data
})

async function createOrder() {
  await request.post('/orders', { materialId: material.value.materialId, tradeType: 1 })
  router.push('/orders')
}
</script>

<style scoped>
.detail h2 { margin: 0 0 8px; }
.price { color: #f56c6c; font-size: 22px; margin-bottom: 12px; }
.desc { margin: 16px 0; line-height: 1.8; white-space: pre-wrap; }
</style>
