<template>
  <div class="login-container">
    <div class="left"></div>
    <div class="right">
      <div class="login-box">
        <div style="font-weight: bold; font-size: 24px; text-align: center; margin-bottom: 30px; color: #4683f6">欢 迎 注 册 东 东 弗 书 店</div>
        <el-form ref="formRef" :model="data.form" :rules="data.rules">
          <el-form-item prop="username">
            <el-input :prefix-icon="User" size="large" v-model="data.form.username" placeholder="请输入账号"></el-input>
          </el-form-item>
          <el-form-item prop="password">
            <el-input show-password :prefix-icon="Lock" size="large" v-model="data.form.password" placeholder="请输入密码"></el-input>
          </el-form-item>
          <el-form-item prop="email"><el-input v-model="data.form.email" placeholder="邮箱（用于找回密码，可稍后在个人资料绑定）" maxlength="100" /></el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input show-password :prefix-icon="Lock" size="large" v-model="data.form.confirmPassword" placeholder="请确认密码"></el-input>
          </el-form-item>
          <el-form-item prop="captchaCode">
            <ImageCaptcha ref="captchaRef" :form="data.form" purpose="register" :disabled="submitting" />
          </el-form-item>
          <el-form-item>
            <el-button size="large" type="primary" style="width: 100%; background-color: #4683f6; border-color: #4683f6" :loading="submitting" :disabled="!captchaRef?.ready" @click="register">注 册</el-button>
          </el-form-item>
          <div style="text-align: right">
            已有账号？请 <a style="color: #1a57cf" href="/login">登录</a>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import ImageCaptcha from "@/components/ImageCaptcha.vue";
import { reactive, ref } from "vue";
import { User, Lock } from "@element-plus/icons-vue";
import request from "@/utils/request.js";
import {ElMessage} from "element-plus";
import router from "@/router/index.js";

const validatePass = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请确认密码'))
  } else {
    if (value !== data.form.password) {
      return callback(new Error("两次输入不一致"))
    }
    callback()
  }
}
const data = reactive({
  form: { },
  rules: {
    captchaCode: [{ required:true, pattern:/^[0-9]{4}$/, message:"请输入图片中的4位数字", trigger:"blur" }],
    username: [
      { required: true, message: '请输入账号', trigger: 'blur' }
    ],
    password: [
      { required: true, min:8, max:64, message: '密码须为8至64位', trigger: 'blur' }
    ],
    email: [{ type:"email", message:"邮箱格式错误", trigger:"blur" }],
    confirmPassword: [
        { validator: validatePass, trigger: 'blur' }
    ]
  }
})

const formRef = ref()
const submitting = ref(false)
const captchaRef = ref()

const register = () => {
  if(submitting.value || !captchaRef.value?.ready)return
  formRef.value.validate(valid => {
    if (valid) { // 表示表单校验通过
      submitting.value=true
      request.post('/register', data.form).then(res => {
        if (res.code === '200') {
          ElMessage.success('注册成功')
          router.push('/login')
        } else {
          ElMessage.error(res.msg)
          captchaRef.value?.refresh()
        }
      }).catch(() => { captchaRef.value?.refresh() }).finally(() => { submitting.value=false })
    }
  })
}
</script>

<style scoped>
.login-container {
  display: flex;
  height: 100vh;
  width: 100%;
  background: url('@/assets/imgs/bg2.png') no-repeat center center;
  background-size: cover;
}
/* 左侧占 60% */
.left {
  flex: 6;
}

/* 右侧占 40%，并让登录框居中 */
.right {
  flex: 4;
  display: flex;
  justify-content: center;
  align-items: center;

}
.login-box {
  width: 350px;
  padding: 30px;
  border-radius: 5px;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.1);
  background-color: rgb(255, 255, 255);
}
</style>