<template>
  <div class="orders">
    <h2>我的订单</h2>
    <el-table :data="list" style="width: 100%">
      <el-table-column prop="orderNo" label="订单号" width="200" />
      <el-table-column prop="amount" label="金额" width="100" />
      <el-table-column label="交易方式" width="110">
        <template #default="{ row }">{{ row.tradeType === 2 ? '线上支付' : '线下面交' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button v-if="row.status <= 1" link type="danger" @click="cancel(row)">取消</el-button>
          <el-button v-if="row.status === 2" link type="primary" @click="confirm(row)">确认收货</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-empty v-if="!list.length" description="暂无订单" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { pageMyOrders, cancelOrder, confirmOrder } from '@/api/order'

const list = ref([])
const statusText = (s) => ({ 0: '待确认', 1: '待支付', 2: '待面交/已支付', 3: '已完成', 4: '已取消', 5: '超时关闭' }[s] || '未知')
const statusType = (s) => ({ 0: 'info', 1: 'warning', 2: '', 3: 'success', 4: 'info', 5: 'danger' }[s] || '')

async function load() {
  const data = await pageMyOrders({ page: 1, size: 20 })
  list.value = data.records
}

async function cancel(row) {
  await cancelOrder(row.orderId)
  load()
}

async function confirm(row) {
  await confirmOrder(row.orderId)
  load()
}

onMounted(load)
</script>
