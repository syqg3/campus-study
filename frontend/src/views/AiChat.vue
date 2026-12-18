<template>
  <div class="ai-page">
    <div class="page-head">
      <div>
        <h2>AI 课程答疑</h2>
        <p class="sub">结合课程知识点与在售资料，给出分点讲解、例题和易错提醒</p>
      </div>
      <el-tag effect="plain" round>已保存 {{ history.length }} 条会话</el-tag>
    </div>

    <div class="ai-grid">
      <!-- 左侧主区 -->
      <div class="chat-card">
        <div class="dialog">
          <!-- 有回答时：用户气泡 + AI 气泡 -->
          <template v-if="answer">
            <div class="msg user">
              <div class="bubble user-bubble">{{ currentQuestion }}</div>
              <div class="avatar user-avatar">我</div>
            </div>

            <div class="msg ai">
              <div class="avatar ai-avatar">智</div>
              <div class="bubble ai-bubble">
                <div class="ai-top">
                  <span class="ai-title">
                    <span class="ai-name">校园智学 AI 助教</span>
                    <el-tag v-if="answer.demo" size="small" type="warning" effect="plain" round>演示模式</el-tag>
                  </span>
                  <span class="ai-meta">耗时 {{ answer.responseMs ?? '—' }} ms</span>
                </div>
                <div class="ai-content">{{ answer.answer }}</div>

                <div class="cites" v-if="answer.citedMaterials?.length">
                  <div class="cites-title">参考在售资料</div>
                  <div class="cite-list">
                    <div class="cite" v-for="(c, i) in answer.citedMaterials" :key="i" @click="goCite(c)">
                      <div class="cite-main">
                        <div class="cite-name">{{ citeTitle(c) }}</div>
                        <div class="cite-price" v-if="citePrice(c)">¥{{ citePrice(c) }}</div>
                      </div>
                      <span class="cite-go">查看 →</span>
                    </div>
                  </div>
                </div>

                <div class="fb" v-if="answer.chatId">
                  <span class="fb-label">这个回答有帮助吗？</span>
                  <button
                    class="fb-btn"
                    :class="{ on: answer.feedback === 1 }"
                    @click="feedback(1)"
                  >有用</button>
                  <button
                    class="fb-btn"
                    :class="{ on: answer.feedback === 2 }"
                    @click="feedback(2)"
                  >没用</button>
                </div>
              </div>
            </div>
          </template>

          <!-- 无回答时：欢迎与示例问题 -->
          <div v-else-if="!loading" class="welcome">
            <div class="welcome-icon">智</div>
            <h3>同学，有什么课程问题？</h3>
            <p>可以直接在下方输入，也可以点一个示例问题试试。</p>
            <div class="sample-group">
              <div class="sample-label">试试这样问</div>
              <div class="chips">
                <button
                  class="chip"
                  v-for="q in samples"
                  :key="q"
                  @click="useSample(q)"
                >{{ q }}</button>
              </div>
            </div>
          </div>

          <!-- 思考中 -->
          <div v-if="loading" class="msg ai">
            <div class="avatar ai-avatar">智</div>
            <div class="bubble ai-bubble thinking">正在整理思路，请稍候…</div>
          </div>
        </div>

        <!-- 输入区 -->
        <div class="composer">
          <div class="composer-row">
            <el-select v-model="courseId" placeholder="选择课程（可选）" clearable style="width: 190px">
              <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
            <div class="sample-inline" v-if="answer">
              <button
                class="mini-chip"
                v-for="q in samples.slice(0, 2)"
                :key="q"
                :title="q"
                @click="useSample(q)"
              >{{ q }}</button>
            </div>
          </div>
          <el-input
            v-model="question"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            resize="none"
            placeholder="输入你的问题，例如：进程中时间片轮转和短作业优先如何取舍？"
            @keydown.ctrl.enter="ask"
          />
          <div class="composer-foot">
            <span class="hint">Ctrl + Enter 快速发送，回答约 400 字以内</span>
            <el-button type="primary" :loading="loading" :disabled="!question.trim()" @click="ask">
              提问
            </el-button>
          </div>
        </div>
      </div>

      <!-- 右侧栏 -->
      <aside class="side">
        <div class="side-card">
          <div class="side-head">
            <h3>历史会话</h3>
            <span class="cnt">{{ history.length }}</span>
          </div>
          <div v-if="history.length" class="h-list">
            <div
              class="h-item"
              v-for="h in history"
              :key="h.chatId"
              :class="{ active: answer?.chatId === h.chatId }"
              @click="openHistory(h)"
            >
              <div class="h-q">{{ h.question }}</div>
              <div class="h-meta">
                <span>{{ fmtTime(h.createdAt) }}</span>
                <span v-if="h.responseMs">{{ h.responseMs }} ms</span>
              </div>
            </div>
          </div>
          <el-empty v-else description="还没有提问记录" :image-size="64">
            <div class="empty-tip">点击左侧示例问题即可开始</div>
          </el-empty>
        </div>

        <div class="side-card">
          <div class="side-head">
            <h3>答疑说明</h3>
          </div>
          <ul class="tips">
            <li>回答会结合当前课程的在售资料进行推荐</li>
            <li>会话自动保存，可在上方历史中点击回看</li>
            <li>回答仅作学习参考，请结合教材再核对</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { askAi, getAiHistory, sendFeedback } from '@/api/ai'

const router = useRouter()
const question = ref('')
const currentQuestion = ref('')
const courseId = ref(null)
const loading = ref(false)
const answer = ref(null)
const history = ref([])

const courses = [
  { id: 1, name: '数据结构' },
  { id: 3, name: '操作系统' },
  { id: 4, name: '计算机网络' },
  { id: 5, name: '数据库原理' },
  { id: 6, name: '软件工程' },
  { id: 7, name: '编译原理' },
]

const samples = [
  '时间片轮转和短作业优先有什么区别？',
  '死锁的四个必要条件怎么记？',
  '栈和队列的区别及适用场景？',
  '数据库事务的 ACID 分别指什么？',
]

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(5, 16) : '')
const citeTitle = (t) => String(t).replace(/（¥[\d.]+）$/, '')
const citePrice = (t) => (String(t).match(/¥([\d.]+)/) || [])[1] || ''
const citeId = (t) => {
  const m = String(t).match(/#(\d+)/)
  return m ? m[1] : null
}

function useSample(q) {
  question.value = q
}

function goCite(c) {
  const id = citeId(c)
  router.push(id ? `/materials/${id}` : '/materials')
}

async function loadHistory() {
  try {
    const list = await getAiHistory({ page: 1, size: 20 })
    history.value = Array.isArray(list) ? list : list.records || []
  } catch (e) {
    history.value = []
  }
}

async function ask() {
  const q = question.value.trim()
  if (!q || loading.value) return
  loading.value = true
  currentQuestion.value = q
  try {
    const res = await askAi({ courseId: courseId.value, question: q })
    answer.value = { ...res, feedback: 0 }
    question.value = ''
    await loadHistory()
    await nextTick()
  } catch (e) {
    // 错误提示由 request 拦截器统一弹出；保留输入内容方便重试
  } finally {
    loading.value = false
  }
}

function openHistory(h) {
  let ids = []
  try {
    const parsed = JSON.parse(h.citedMaterials || '[]')
    if (Array.isArray(parsed)) ids = parsed
  } catch (e) {
    ids = []
  }
  currentQuestion.value = h.question
  answer.value = {
    chatId: h.chatId,
    answer: h.answer,
    responseMs: h.responseMs,
    citedMaterials: ids.map((id) => `资料 #${id}`),
    feedback: h.feedback ?? 0,
    demo: String(h.answer || '').startsWith('【演示模式】'),
  }
}

async function feedback(val) {
  if (!answer.value?.chatId || answer.value.feedback === val) return
  try {
    await sendFeedback(answer.value.chatId, val)
    answer.value.feedback = val
    const item = history.value.find((h) => h.chatId === answer.value.chatId)
    if (item) item.feedback = val
    ElMessage.success(val === 1 ? '感谢反馈' : '已记录，我们会继续改进')
  } catch (e) {
    // 错误提示由 request 拦截器统一弹出
  }
}

onMounted(loadHistory)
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
.ai-grid {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 18px;
  align-items: start;
}
.chat-card {
  display: flex;
  flex-direction: column;
  min-height: 600px;
  overflow: hidden;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(31, 45, 61, 0.05);
}
.dialog {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 18px;
  height: calc(100vh - 560px);
  min-height: 300px;
  max-height: 440px;
  overflow-y: auto;
  padding: 22px 24px;
  background: linear-gradient(180deg, #fafcff 0%, #fff 140px);
}

/* 欢迎与示例问题 */
.welcome {
  margin: auto;
  padding: 12px 0 8px;
  text-align: center;
}
.welcome-icon {
  width: 56px;
  height: 56px;
  margin: 0 auto 14px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  background: linear-gradient(135deg, #4f8cff, #2f6bff);
  color: #fff;
  font-size: 24px;
  font-weight: 800;
  box-shadow: 0 10px 22px rgba(47, 107, 255, 0.28);
}
.welcome h3 {
  margin: 0 0 6px;
  font-size: 17px;
  color: #1f2d3d;
}
.welcome p {
  margin: 0 0 20px;
  font-size: 13px;
  color: #7a8aa0;
}
.sample-label {
  margin-bottom: 10px;
  font-size: 12px;
  color: #94a3b8;
}
.chips {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  max-width: 520px;
}
.chip {
  padding: 7px 14px;
  border: 1px solid #dbe6ff;
  border-radius: 999px;
  background: #f4f8ff;
  color: #2f6bff;
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.15s;
}
.chip:hover {
  background: #2f6bff;
  border-color: #2f6bff;
  color: #fff;
}

/* 对话气泡 */
.msg {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}
.msg.user {
  justify-content: flex-end;
}
.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 13px;
  font-weight: 700;
  flex-shrink: 0;
}
.user-avatar {
  background: #dbe8ff;
  color: #2f6bff;
}
.ai-avatar {
  background: linear-gradient(135deg, #4f8cff, #2f6bff);
  color: #fff;
}
.bubble {
  max-width: 82%;
  padding: 12px 16px;
  border-radius: 14px;
  font-size: 14px;
  line-height: 1.8;
}
.user-bubble {
  border-top-right-radius: 4px;
  background: linear-gradient(135deg, #4f8cff, #2f6bff);
  color: #fff;
  white-space: pre-wrap;
  word-break: break-word;
}
.ai-bubble {
  border: 1px solid #e6efff;
  border-top-left-radius: 4px;
  background: #f6f9ff;
  color: #334155;
}
.ai-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 6px;
}
.ai-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
.ai-name {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
}
.ai-meta {
  font-size: 12px;
  color: #94a3b8;
  white-space: nowrap;
}
.ai-content {
  white-space: pre-wrap;
  word-break: break-word;
}
.thinking {
  color: #7a8aa0;
}

/* 推荐资料 */
.cites {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #dbe6ff;
}
.cites-title {
  margin-bottom: 8px;
  font-size: 12px;
  color: #7a8aa0;
}
.cite-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.cite {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid #e3edff;
  border-radius: 10px;
  background: #fff;
  cursor: pointer;
  transition: all 0.15s;
}
.cite:hover {
  border-color: #2f6bff;
  box-shadow: 0 4px 12px rgba(47, 107, 255, 0.12);
}
.cite-name {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
  line-height: 1.5;
}
.cite-price {
  margin-top: 2px;
  font-size: 12px;
  font-weight: 600;
  color: #f56c6c;
}
.cite-go {
  font-size: 12px;
  color: #2f6bff;
  white-space: nowrap;
}

/* 评价 */
.fb {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
}
.fb-label {
  font-size: 12px;
  color: #94a3b8;
}
.fb-btn {
  padding: 3px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 999px;
  background: #fff;
  color: #64748b;
  font-size: 12px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.15s;
}
.fb-btn:hover {
  border-color: #2f6bff;
  color: #2f6bff;
}
.fb-btn.on {
  background: #2f6bff;
  border-color: #2f6bff;
  color: #fff;
}

/* 输入区 */
.composer {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 16px 20px 18px;
  border-top: 1px solid #eef2f8;
  background: #fff;
}
.composer-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.sample-inline {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.mini-chip {
  max-width: 200px;
  padding: 3px 10px;
  overflow: hidden;
  border: 1px solid #e6ecf5;
  border-radius: 999px;
  background: #f8fafd;
  color: #5a6b82;
  font-size: 12px;
  font-family: inherit;
  white-space: nowrap;
  text-overflow: ellipsis;
  cursor: pointer;
}
.mini-chip:hover {
  color: #2f6bff;
  border-color: #c9dcff;
}
.composer :deep(.el-textarea__inner) {
  padding: 10px 12px;
  border: 1px solid #e6ecf5;
  border-radius: 10px;
  background: #f8fafd;
  box-shadow: none;
  font-size: 14px;
  line-height: 1.6;
  font-family: inherit;
}
.composer :deep(.el-textarea__inner:focus) {
  border-color: #2f6bff;
  background: #fff;
}
.composer :deep(.el-input__count) {
  background: transparent;
  color: #94a3b8;
}
.composer-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.hint {
  font-size: 12px;
  color: #94a3b8;
}

/* 右侧栏 */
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
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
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
.cnt {
  padding: 1px 9px;
  border-radius: 999px;
  background: #eef4ff;
  color: #2f6bff;
  font-size: 12px;
}
.h-list {
  max-height: 380px;
  overflow-y: auto;
}
.h-item {
  padding: 10px;
  border-bottom: 1px solid #f2f5fa;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.15s;
}
.h-item:hover {
  background: #f5f9ff;
}
.h-item.active {
  background: #eef4ff;
}
.h-q {
  font-size: 13px;
  line-height: 1.5;
  color: #1f2d3d;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.h-meta {
  display: flex;
  gap: 10px;
  margin-top: 4px;
  font-size: 11.5px;
  color: #94a3b8;
}
.side-card .el-empty {
  padding: 14px 0;
}
.empty-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #94a3b8;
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
  .ai-grid {
    grid-template-columns: 1fr;
  }
  .side {
    flex-direction: row;
  }
  .side-card {
    flex: 1;
  }
}
</style>
