<template>
  <div class="login-page">
    <el-card class="login-card">
      <h2>{{ mode === 'login' ? '登录' : '注册' }}</h2>
      <el-form :model="form" label-width="70px">
        <el-form-item label="用户名">
          <el-input v-model="form.username" placeholder="学号或自定义用户名" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password />
        </el-form-item>
        <el-form-item v-if="mode === 'register'" label="昵称">
          <el-input v-model="form.nickname" />
        </el-form-item>
        <el-button type="primary" style="width: 100%" @click="submit">
          {{ mode === 'login' ? '登录' : '注册并登录' }}
        </el-button>
      </el-form>
      <div class="switch" @click="mode = mode === 'login' ? 'register' : 'login'">
        {{ mode === 'login' ? '没有账号？去注册' : '已有账号？去登录' }}
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const router = useRouter()
const mode = ref('login')
const form = reactive({ username: '', password: '', nickname: '' })

async function submit() {
  if (mode.value === 'login') {
    const data = await request.post('/auth/login', { username: form.username, password: form.password })
    localStorage.setItem('token', data.token)
    localStorage.setItem('userId', data.userId)
    localStorage.setItem('nickname', data.nickname || '')
    router.push('/home')
  } else {
    await request.post('/auth/register', { ...form })
    ElMessage.success('注册成功，请登录')
    mode.value = 'login'
  }
}
</script>

<style scoped>
.login-page { height: 100vh; display: flex; align-items: center; justify-content: center; }
.login-card { width: 380px; }
.switch { margin-top: 12px; text-align: center; color: #409eff; cursor: pointer; font-size: 13px; }
</style>
