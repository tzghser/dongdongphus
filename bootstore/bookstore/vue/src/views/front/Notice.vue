<template>
  <div style="width: 50%; margin:  0 auto; padding: 20px 0; min-height: 70vh">
    <div class="card" style="padding: 20px">
      <div style="margin-bottom: 50px; font-size: 20px; font-weight: bold">系统公告</div>
      <div>
        <el-timeline style="max-width: 600px">
          <el-timeline-item
              color="#0066bc"
              v-for="(item, index) in data.noticeData"
              :key="index"
              :timestamp="item.time"
              placement="top"
          >
            <div style="font-weight: bold; font-size: 16px; margin-bottom: 10px">{{ item.title }}</div>
            <div style="color: #666">{{ item.content }}</div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </div>


  </div>
</template>

<script setup>

import {reactive} from "vue";
import request from "@/utils/request.js";
import {ElMessage} from "element-plus";

const data = reactive({
  user: JSON.parse(localStorage.getItem('bookstore') || '{}'),
  noticeData: []
})

const loadNotice = () => {
  request.get('/notice/selectAll').then(res => {
    if (res.code === '200') {
      data.noticeData = res.data
    } else {
      ElMessage.error(res.msg)
    }
  })
}
loadNotice()
</script>