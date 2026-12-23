<template>
  <div class="reset-page"><div class="card reset-card">
    <h2>找回密码</h2><p>普通用户请输入账号及已绑定邮箱，验证码5分钟内有效，模拟验证码会通过弹窗提示。未绑定邮箱请联系管理员。</p>
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="账号" prop="username"><el-input v-model="form.username" maxlength="50" /></el-form-item>
      <el-form-item label="绑定邮箱" prop="email"><el-input v-model="form.email" maxlength="100" /></el-form-item>
      <el-form-item label="验证码" prop="code"><div class="code-row"><el-input v-model="form.code" maxlength="6" /><el-button :loading="sending" :disabled="seconds>0" @click="send">{{ seconds ? seconds+'秒后重发' : '获取验证码' }}</el-button></div></el-form-item>
      <el-form-item label="新密码" prop="newPassword"><el-input v-model="form.newPassword" show-password maxlength="64" placeholder="8至64位" /></el-form-item>
      <el-form-item label="确认密码" prop="confirm"><el-input v-model="form.confirm" show-password maxlength="64" /></el-form-item>
      <el-button type="primary" :loading="saving" @click="reset">重置密码</el-button><el-button @click="router.push('/login')">返回登录</el-button>
    </el-form>
  </div></div>
</template>
<script setup>
import { reactive, ref, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import router from '@/router'
import request from '@/utils/request'
const formRef=ref(), sending=ref(false), saving=ref(false), seconds=ref(0)
const form=reactive({username:'',email:'',code:'',newPassword:'',confirm:''})
const rules={ username:[{required:true,message:'请输入账号',trigger:'blur'}], email:[{required:true,message:'请输入邮箱',trigger:'blur'},{type:'email',message:'邮箱格式错误',trigger:'blur'}],code:[{pattern:/^\d{6}$/,required:true,message:'请输入6位验证码',trigger:'blur'}],newPassword:[{required:true,min:8,max:64,message:'密码长度须为8至64位',trigger:'blur'}],confirm:[{validator:(_,value,cb)=>cb(value===form.newPassword&&value?undefined:new Error('两次密码不一致')),trigger:'blur'}] }
let timer
const send = async () => {
  if (sending.value || seconds.value) return
  try { await formRef.value.validateField(['username', 'email']) } catch { return }
  sending.value = true
  try {
    const r = await request.post('/password-reset/send', { username: form.username, email: form.email })
    if (r.code !== '200') { ElMessage.error(r.msg); return }
    form.code = ''
    seconds.value = 60
    clearInterval(timer)
    timer = setInterval(() => { if (--seconds.value <= 0) clearInterval(timer) }, 1000)
    if (r.data?.simulated) {
      ElMessageBox.alert(`本次模拟验证码为：${r.data.demoCode}，5分钟内有效。请输入验证码后设置新密码。`,
        '模拟邮箱验证码', { confirmButtonText: '知道了', type: 'info' }).catch(() => {})
    } else {
      ElMessage.success('验证码已发送，请查收邮箱')
    }
  } catch {} finally { sending.value = false }
}

const reset=async()=>{if(saving.value)return;try{await formRef.value.validate()}catch{return}saving.value=true;try{const r=await request.post('/password-reset/confirm',form);if(r.code==='200'){localStorage.removeItem('bookstore');ElMessage.success('密码已重置，请重新登录');router.replace('/login')}else ElMessage.error(r.msg)}catch{}finally{saving.value=false}}
onUnmounted(()=>clearInterval(timer))
</script>
<style scoped>
.reset-page{min-height:100vh;display:flex;align-items:center;justify-content:center;background:#e9f2ff;padding:24px}.reset-card{width:420px;padding:30px}.reset-card p{color:#666;line-height:1.7}.code-row{display:flex;gap:10px;width:100%}
</style>
