<template>
  <div class="community-page">
    <div class="page-head">
      <div>
        <h2>同伴互助社区</h2>
        <p class="sub">分享学习笔记、提问交流，和同学一起把复习路走顺</p>
      </div>
      <el-button type="primary" @click="openPublish">发帖</el-button>
    </div>

    <div class="ce-grid">
      <!-- 左侧帖子流 -->
      <div class="feed">
        <div class="feed-top">
          <div class="tabs">
            <button class="tab" :class="{ active: tab === 'all' }" @click="tab = 'all'">
              全部<span class="cnt">{{ posts.length }}</span>
            </button>
            <button class="tab" :class="{ active: tab === 'mine' }" @click="tab = 'mine'">
              我的帖子<span class="cnt">{{ myCount }}</span>
            </button>
          </div>
          <el-input v-model="keyword" placeholder="搜索标题或正文" clearable style="width: 220px" />
        </div>

        <div v-if="filtered.length" class="post-list">
          <article class="post-card" v-for="p in filtered" :key="p.postId">
            <div class="post-head">
              <div class="avatar" :style="{ background: avatarBg(p.userId) }">{{ avatarText(p) }}</div>
              <div class="post-author">
                <div class="name">{{ authorName(p) }}</div>
                <div class="time">{{ fmtTime(p.createdAt) }}</div>
              </div>
              <el-tag v-if="p.courseId" size="small" effect="plain" round>课程 #{{ p.courseId }}</el-tag>
            </div>
            <div class="post-title">{{ p.title }}</div>
            <div class="post-content">{{ p.content }}</div>
            <div class="post-foot">
              <span class="stat">回复 {{ p.replyCount ?? 0 }}</span>
              <span class="stat">点赞 {{ p.likeCount ?? 0 }}</span>
              <span class="post-id">#{{ p.postId }}</span>
            </div>
          </article>
        </div>
        <el-empty v-else :description="emptyText">
          <el-button v-if="hasKeyword" @click="keyword = ''">清空搜索</el-button>
          <el-button v-else type="primary" @click="openPublish">来发第一帖</el-button>
        </el-empty>
      </div>

      <!-- 右侧栏 -->
      <aside class="side">
        <div class="side-card">
          <div class="side-head"><h3>社区概览</h3></div>
          <div class="ov-grid">
            <div class="ov" v-for="s in overview" :key="s.label">
              <div class="ov-num">{{ s.value }}</div>
              <div class="ov-label">{{ s.label }}</div>
            </div>
          </div>
        </div>

        <div class="side-card">
          <div class="side-head"><h3>分享你的学习心得</h3></div>
          <p class="teaser-text">复习笔记、踩坑经验、资料求购与互换，都可以发到社区里。</p>
          <el-button type="primary" plain style="width: 100%" @click="openPublish">发布帖子</el-button>
        </div>

        <div class="side-card">
          <div class="side-head"><h3>发帖小贴士</h3></div>
          <ul class="tips">
            <li>标题写清课程和主题，更容易被同学看到</li>
            <li>关联课程后，同课程同学可按课程检索</li>
            <li>文明交流，不发广告与无关内容</li>
          </ul>
        </div>
      </aside>
    </div>

    <!-- 发帖弹窗 -->
    <el-dialog v-model="dialog" class="post-dialog" title="发布帖子" width="560px" :close-on-click-modal="false">
      <el-form label-position="top">
        <el-form-item label="标题">
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="如：数据结构期末复习笔记整理" />
        </el-form-item>
        <el-form-item label="关联课程（可选）">
          <el-select v-model="form.courseId" placeholder="选择课程" clearable style="width: 100%">
            <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="6"
            maxlength="5000"
            show-word-limit
            resize="none"
            placeholder="分享你的学习笔记、复习方法，或提出课程问题……"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button
          type="primary"
          :loading="submitting"
          :disabled="!form.title.trim() || !form.content.trim()"
          @click="submit"
        >发布</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { pagePosts, publishPost } from '@/api/community'

const posts = ref([])
const dialog = ref(false)
const submitting = ref(false)
const tab = ref('all')
const keyword = ref('')
const form = reactive({ courseId: null, title: '', content: '' })

const myId = Number(localStorage.getItem('userId') || 0)
const myNickname = localStorage.getItem('nickname') || ''

const courses = [
  { id: 1, name: '数据结构' },
  { id: 3, name: '操作系统' },
  { id: 4, name: '计算机网络' },
  { id: 5, name: '数据库原理' },
  { id: 6, name: '软件工程' },
  { id: 7, name: '编译原理' },
]

const AVATAR_BG = [
  'linear-gradient(135deg, #4f8cff, #2f6bff)',
  'linear-gradient(135deg, #34d399, #10b981)',
  'linear-gradient(135deg, #fbbf24, #f59e0b)',
  'linear-gradient(135deg, #a78bfa, #7c5cff)',
  'linear-gradient(135deg, #22d3ee, #06b6d4)',
]

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(5, 16) : '')
const avatarBg = (uid) => AVATAR_BG[Math.abs(Number(uid) || 0) % AVATAR_BG.length]
const authorName = (p) =>
  p.userId === myId && myNickname ? `${myNickname}（我）` : `同学 #${p.userId}`
const avatarText = (p) => authorName(p).slice(0, 1)

const myCount = computed(() => posts.value.filter((p) => p.userId === myId).length)
const hasKeyword = computed(() => !!keyword.value.trim())

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return posts.value.filter((p) => {
    if (tab.value === 'mine' && p.userId !== myId) return false
    if (kw && !`${p.title} ${p.content}`.toLowerCase().includes(kw)) return false
    return true
  })
})

const overview = computed(() => {
  const list = posts.value
  return [
    { label: '帖子', value: list.length },
    { label: '回复', value: list.reduce((s, p) => s + Number(p.replyCount || 0), 0) },
    { label: '点赞', value: list.reduce((s, p) => s + Number(p.likeCount || 0), 0) },
    { label: '参与同学', value: new Set(list.map((p) => p.userId)).size },
  ]
})

const emptyText = computed(() => {
  if (hasKeyword.value) return '没有找到匹配的帖子'
  if (tab.value === 'mine') return '你还没有发过帖子'
  return '还没有帖子，来发第一帖吧'
})

function openPublish() {
  dialog.value = true
}

async function load() {
  try {
    const data = await pagePosts({ page: 1, size: 20 })
    posts.value = data.records || []
  } catch (e) {
    posts.value = []
  }
}

async function submit() {
  if (submitting.value) return
  submitting.value = true
  try {
    await publishPost({
      courseId: form.courseId,
      title: form.title.trim(),
      content: form.content.trim(),
    })
    ElMessage.success('发布成功')
    dialog.value = false
    form.courseId = null
    form.title = ''
    form.content = ''
    await load()
  } catch (e) {
    // 错误提示由请求拦截器统一弹出
  } finally {
    submitting.value = false
  }
}

onMounted(load)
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

/* 双栏 */
.ce-grid {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 18px;
  align-items: start;
}
.feed-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}
.tabs {
  display: flex;
  gap: 8px;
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

/* 帖子卡片 */
.post-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.post-card {
  padding: 18px 20px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  box-shadow: 0 6px 20px rgba(31, 45, 61, 0.04);
  transition: all 0.2s;
}
.post-card:hover {
  transform: translateY(-2px);
  border-color: #dbe6ff;
  box-shadow: 0 10px 24px rgba(31, 45, 61, 0.07);
}
.post-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  flex-shrink: 0;
}
.post-author {
  flex: 1;
  min-width: 0;
}
.name {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}
.time {
  margin-top: 1px;
  font-size: 12px;
  color: #94a3b8;
}
.post-title {
  margin-bottom: 8px;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.5;
  color: #1f2d3d;
}
.post-content {
  font-size: 13.5px;
  line-height: 1.8;
  color: #475569;
  white-space: pre-wrap;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
}
.post-foot {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid #f2f5fa;
  font-size: 12px;
  color: #94a3b8;
}
.post-id {
  margin-left: auto;
  color: #c0c8d4;
}
.feed .el-empty {
  padding: 40px 0;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
}

/* 侧栏 */
.side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.side-card {
  padding: 16px 16px 14px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 14px;
  box-shadow: 0 6px 20px rgba(31, 45, 61, 0.05);
}
.side-head {
  margin-bottom: 12px;
}
.side-head h3 {
  margin: 0;
  padding-left: 9px;
  border-left: 4px solid #2f6bff;
  font-size: 15px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.2;
}
.ov-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}
.ov {
  padding: 12px 10px;
  border-radius: 10px;
  background: #f8fafd;
  text-align: center;
}
.ov-num {
  font-size: 20px;
  font-weight: 700;
  color: #1f2d3d;
  line-height: 1.2;
}
.ov-label {
  margin-top: 2px;
  font-size: 12px;
  color: #7a8aa0;
}
.teaser-text {
  margin: 0 0 12px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #64748b;
}
.tips {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.tips li {
  position: relative;
  padding-left: 14px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #64748b;
}
.tips li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #2f6bff;
}

@media (max-width: 960px) {
  .ce-grid {
    grid-template-columns: 1fr;
  }
  .feed-top {
    flex-direction: column;
    align-items: stretch;
  }
  .feed-top .el-input {
    width: 100% !important;
  }
}
</style>

<style>
.post-dialog .el-dialog__body {
  padding-top: 8px;
}
.post-dialog .el-form-item__label {
  font-size: 13px;
  color: #5a6b82;
}
</style>
