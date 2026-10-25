<template>
  <div class="community">
    <div class="header">
      <h2>同伴互助社区</h2>
      <el-button type="primary" @click="dialog = true">发帖</el-button>
    </div>
    <el-card v-for="p in posts" :key="p.postId" class="post">
      <div class="title">{{ p.title }}</div>
      <div class="content">{{ p.content }}</div>
      <div class="meta">回复 {{ p.replyCount }} · 点赞 {{ p.likeCount }}</div>
    </el-card>
    <el-empty v-if="!posts.length" description="还没有帖子，来发第一帖吧" />

    <el-dialog v-model="dialog" title="发布帖子" width="520px">
      <el-input v-model="form.title" placeholder="标题" style="margin-bottom: 10px" />
      <el-input v-model="form.content" type="textarea" :rows="5" placeholder="分享你的学习笔记或提问……" />
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" @click="submit">发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { pagePosts, publishPost } from '@/api/community'

const posts = ref([])
const dialog = ref(false)
const form = reactive({ courseId: null, title: '', content: '' })

async function load() {
  const data = await pagePosts({ page: 1, size: 20 })
  posts.value = data.records
}

async function submit() {
  await publishPost({ ...form })
  dialog.value = false
  form.title = ''
  form.content = ''
  load()
}

onMounted(load)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; }
.post { margin-bottom: 12px; }
.post .title { font-weight: 600; }
.post .content { margin: 8px 0; white-space: pre-wrap; color: #606266; }
.post .meta { color: #909399; font-size: 12px; }
</style>
