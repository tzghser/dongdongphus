<template>
  <div class="captcha-row">
    <el-input v-model="form.captchaCode" size="large" maxlength="4" inputmode="numeric"
              autocomplete="off" placeholder="图片中的4位数字" aria-label="图片验证码"
              :disabled="loading || disabled" @input="digitsOnly" />
    <button type="button" class="captcha-image" :disabled="loading || disabled"
            title="看不清？点击刷新验证码" aria-label="刷新图片验证码" @click="refresh">
      <img v-if="image && !loading" :src="image" alt="4位数字验证码，点击可刷新" />
      <span v-else>{{ loading ? '加载中…' : '点击重试' }}</span>
    </button>
  </div>
  <div class="captcha-help" role="status">{{ error || '看不清可点击图片刷新，2分钟内有效' }}</div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import request from '@/utils/request'

const props = defineProps({
  form: { type: Object, required: true },
  purpose: { type: String, required: true },
  disabled: Boolean
})
const image = ref(''), loading = ref(false), error = ref(''), ready = ref(false)
let timer, disposed = false

const digitsOnly = value => { props.form.captchaCode = value.replace(/[^0-9]/g, '').slice(0, 4) }
const refresh = async () => {
  if (loading.value) return
  clearTimeout(timer)
  loading.value = true
  ready.value = false
  error.value = ''
  image.value = ''
  const previousId = props.form.captchaId
  props.form.captchaCode = ''
  props.form.captchaId = ''
  try {
    const res = await request.get('/captcha', { params: { purpose: props.purpose, previousId } })
    if (disposed) return
    if (res.code !== '200' || !res.data?.image || !res.data?.captchaId) {
      error.value = res.msg || '验证码加载失败，请点击重试'
      return
    }
    image.value = res.data.image
    props.form.captchaId = res.data.captchaId
    ready.value = true
    timer = setTimeout(() => {
      ready.value = false
      props.form.captchaCode = ''
      error.value = '验证码已过期，请点击图片刷新'
    }, res.data.expiresIn * 1000)
  } catch {
    if (!disposed) error.value = '验证码加载失败，请检查网络后点击重试'
  } finally {
    loading.value = false
  }
}
defineExpose({ refresh, ready })
onMounted(refresh)
onUnmounted(() => { disposed = true; clearTimeout(timer) })
</script>

<style scoped>
.captcha-row{display:flex;gap:10px;align-items:center;width:100%}
.captcha-row .el-input{flex:1;min-width:0}
.captcha-image{padding:0;flex:0 0 130px;height:44px;border:1px solid #dce7f5;border-radius:4px;overflow:hidden;background:#edf5ff;color:#46658b;cursor:pointer}
.captcha-image img{display:block;width:100%;height:100%}
.captcha-image:focus-visible{outline:2px solid #4683f6;outline-offset:2px}
.captcha-image:disabled{cursor:wait;opacity:.7}
.captcha-help{font-size:12px;line-height:1.5;color:#738399;margin-top:5px}
</style>
