<template>
  <div class="ai-chat">
    <h2>AI 课程答疑</h2>
    <el-input
      v-model="question"
      type="textarea"
      :rows="3"
      maxlength="500"
      show-word-limit
      placeholder="例如：进程调度中时间片轮转和短作业优先的区别是什么？"
    />
    <div class="actions">
      <el-select v-model="courseId" placeholder="选择课程（可选）" clearable style="width: 240px">
        <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
      </el-select>
      <el-button type="primary" :loading="loading" @click="ask">提问</el-button>
    </div>

    <el-card v-if="answer" class="answer">
      <div class="meta">耗时 {{ answer.responseMs }} ms</div>
      <div class="content">{{ answer.answer }}</div>
      <div v-if="answer.citedMaterials?.length" class="cites">
        <span>推荐资料：</span>
        <el-tag v-for="m in answer.citedMaterials" :key="m" @click="goMaterial">{{ m }}</el-tag>
      </div>
    </el-card>

    <el-card class="history">
      <template #header>历史会话</template>
      <div v-for="h in history" :key="h.chatId" class="history-item" @click="answer = null">
        <div class="q">Q：{{ h.question }}</div>
        <div class="a">A：{{ h.answer }}</div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { askAi, getAiHistory } from '@/api/ai'

const router = useRouter()
const question = ref('')
const courseId = ref(null)
const loading = ref(false)
const answer = ref(null)
const history = ref([])
const courses = ref([
  { id: 12, name: '操作系统' },
  { id: 8, name: '数据结构' },
])

async function ask() {
  if (!question.value.trim()) return
  loading.value = true
  try {
    answer.value = await askAi({ courseId: courseId.value, question: question.value })
    history.value = await getAiHistory({ page: 1, size: 10 })
  } finally {
    loading.value = false
  }
}

function goMaterial() {
  router.push('/materials')
}

onMounted(async () => {
  history.value = await getAiHistory({ page: 1, size: 10 })
})
</script>

<style scoped>
.actions { margin: 12px 0; display: flex; gap: 12px; }
.answer { margin-bottom: 16px; }
.answer .meta { color: #909399; font-size: 12px; margin-bottom: 8px; }
.answer .content { white-space: pre-wrap; line-height: 1.8; }
.cites { margin-top: 12px; display: flex; gap: 8px; align-items: center; }
.history-item { padding: 10px 0; border-bottom: 1px dashed #ebeef5; cursor: pointer; }
.history-item .q { font-weight: 600; }
.history-item .a { color: #606266; font-size: 13px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
</style>
