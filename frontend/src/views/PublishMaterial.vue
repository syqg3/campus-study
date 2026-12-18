<template>
  <div class="publish-page">
    <div class="crumb-row">
      <el-breadcrumb separator="/">
        <el-breadcrumb-item :to="{ path: '/materials' }">二手资料</el-breadcrumb-item>
        <el-breadcrumb-item>发布资料</el-breadcrumb-item>
      </el-breadcrumb>
      <el-button link type="primary" @click="router.push('/materials')">← 返回列表</el-button>
    </div>

    <div class="page-head">
      <div>
        <h2>发布二手资料</h2>
        <p class="sub">填写资料信息，提交后进入待审核，审核通过后将在二手资料列表展示</p>
      </div>
    </div>

    <div class="pub-grid">
      <!-- 左侧表单 -->
      <div class="form-card">
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="pub-form">
          <el-form-item label="资料标题" prop="title">
            <el-input
              v-model="form.title"
              maxlength="100"
              show-word-limit
              placeholder="如：数据结构期末复习笔记（含真题解析）"
            />
          </el-form-item>

          <div class="row-3">
            <el-form-item label="资料品类" prop="category">
              <el-select v-model="form.category" placeholder="请选择品类" style="width: 100%">
                <el-option v-for="c in categories" :key="c.value" :label="c.label" :value="c.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="成色" prop="conditionLevel">
              <el-select v-model="form.conditionLevel" placeholder="请选择成色" style="width: 100%">
                <el-option v-for="c in conditions" :key="c.value" :label="c.label" :value="c.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="所属课程" prop="courseId">
              <el-select v-model="form.courseId" placeholder="请选择课程" style="width: 100%">
                <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </div>

          <div class="row-2">
            <el-form-item label="售价（元）" prop="price">
              <el-input-number
                v-model="form.price"
                :min="0.01"
                :max="99999"
                :precision="2"
                :step="1"
                controls-position="right"
                placeholder="0.00"
                style="width: 100%"
              />
            </el-form-item>
            <el-form-item label="原价（元，选填）" prop="originalPrice">
              <el-input-number
                v-model="form.originalPrice"
                :min="0"
                :max="99999"
                :precision="2"
                :step="1"
                controls-position="right"
                placeholder="0.00"
                style="width: 100%"
              />
            </el-form-item>
          </div>

          <el-form-item label="资料描述" prop="description">
            <el-input
              v-model="form.description"
              type="textarea"
              :rows="5"
              maxlength="2000"
              show-word-limit
              resize="none"
              placeholder="写清教材版本、笔记范围、是否含答案等，方便同学判断……"
            />
          </el-form-item>

          <div class="form-foot">
            <span class="foot-tip">提交后资料状态为「待审核」，请耐心等待审核结果。</span>
            <div class="foot-btns">
              <el-button @click="router.push('/materials')">取消</el-button>
              <el-button type="primary" :loading="submitting" @click="submit">提交审核</el-button>
            </div>
          </div>
        </el-form>
      </div>

      <!-- 右侧栏 -->
      <aside class="side">
        <div class="side-card">
          <div class="side-head"><h3>审核流程</h3></div>
          <ol class="steps">
            <li>
              <span class="step-no">1</span>
              <div>
                <div class="step-t">填写并提交资料</div>
                <div class="step-d">信息完整、描述清楚更容易通过</div>
              </div>
            </li>
            <li>
              <span class="step-no">2</span>
              <div>
                <div class="step-t">等待管理员审核</div>
                <div class="step-d">审核期间资料不会在列表中展示</div>
              </div>
            </li>
            <li>
              <span class="step-no">3</span>
              <div>
                <div class="step-t">审核通过后上架在售</div>
                <div class="step-d">同学即可在二手资料中浏览下单</div>
              </div>
            </li>
          </ol>
        </div>

        <div class="side-card">
          <div class="side-head"><h3>填写小贴士</h3></div>
          <ul class="tips">
            <li>标题写清课程名和资料类型，如「数据结构 期末复习笔记」</li>
            <li>成色请如实选择，避免交易时产生分歧</li>
            <li>描述里写明版本、页数与是否含答案</li>
            <li>定价可参考原价，二手资料建议适当折价</li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { publishMaterial } from '@/api/material'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  title: '',
  category: null,
  conditionLevel: null,
  courseId: null,
  price: null,
  originalPrice: null,
  description: '',
})

const rules = {
  title: [
    { required: true, message: '请填写资料标题', trigger: 'blur' },
    { max: 100, message: '标题不能超过 100 字', trigger: 'blur' },
  ],
  category: [{ required: true, message: '请选择资料品类', trigger: 'change' }],
  conditionLevel: [{ required: true, message: '请选择成色', trigger: 'change' }],
  courseId: [{ required: true, message: '请选择所属课程', trigger: 'change' }],
  price: [{ required: true, message: '请填写售价', trigger: 'change' }],
  description: [{ max: 2000, message: '描述不能超过 2000 字', trigger: 'blur' }],
}

const categories = [
  { value: 1, label: '教材' },
  { value: 2, label: '笔记' },
  { value: 3, label: '考研真题' },
  { value: 4, label: '复习 PPT' },
  { value: 5, label: '电子题库' },
]

const conditions = [
  { value: 4, label: '全新' },
  { value: 3, label: '九成新' },
  { value: 2, label: '八成新' },
  { value: 1, label: '七成新及以下' },
]

const courses = [
  { id: 1, name: '数据结构' },
  { id: 3, name: '操作系统' },
  { id: 4, name: '计算机网络' },
  { id: 5, name: '数据库原理' },
  { id: 6, name: '软件工程' },
  { id: 7, name: '编译原理' },
]

async function submit() {
  if (submitting.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await publishMaterial({
      courseId: form.courseId,
      title: form.title.trim(),
      category: form.category,
      conditionLevel: form.conditionLevel,
      price: form.price,
      originalPrice: form.originalPrice ?? null,
      description: form.description.trim() || null,
    })
    ElMessage.success('已提交审核，审核通过后将在二手资料列表展示')
    router.push('/materials')
  } catch (e) {
    // 错误提示由请求拦截器统一弹出
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.publish-page {
  max-width: 1080px;
  margin: 0 auto;
}
.crumb-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}
.page-head {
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
.pub-grid {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 18px;
  align-items: start;
}
.form-card {
  padding: 26px 30px 24px;
  background: #fff;
  border: 1px solid #eef2f8;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(31, 45, 61, 0.05);
}
.row-3 {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}
.row-2 {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}
.pub-form :deep(.el-form-item) {
  margin-bottom: 18px;
}
.pub-form :deep(.el-form-item__label) {
  font-size: 13px;
  font-weight: 600;
  color: #5a6b82;
  margin-bottom: 6px;
  line-height: 1.4;
}
.pub-form :deep(.el-input__wrapper),
.pub-form :deep(.el-select__wrapper),
.pub-form :deep(.el-textarea__inner) {
  border-radius: 8px;
}
.form-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 4px;
  padding-top: 16px;
  border-top: 1px solid #f2f5fa;
}
.foot-tip {
  font-size: 12px;
  color: #94a3b8;
}
.foot-btns {
  display: flex;
  gap: 10px;
}
.foot-btns .el-button {
  height: 40px;
  padding: 0 22px;
  border-radius: 10px;
  margin: 0;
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
.steps {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.steps li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}
.step-no {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  background: #eef4ff;
  color: #2f6bff;
  font-size: 12px;
  font-weight: 700;
}
.step-t {
  font-size: 13px;
  font-weight: 600;
  color: #1f2d3d;
  line-height: 24px;
}
.step-d {
  margin-top: 2px;
  font-size: 12px;
  line-height: 1.6;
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
  .pub-grid {
    grid-template-columns: 1fr;
  }
  .row-3 {
    grid-template-columns: 1fr;
    gap: 0;
  }
  .row-2 {
    grid-template-columns: 1fr;
    gap: 0;
  }
  .form-foot {
    flex-direction: column;
    align-items: stretch;
  }
  .foot-btns {
    justify-content: flex-end;
  }
}
</style>
