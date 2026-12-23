<template>
  <div class="front-layout">
    <div class="front-header">
      <div class="front-header-left">
        <img src="@/assets/imgs/dongdongphus1.png" alt="" style="width: 60px; height: 60px;">
        <div class="title" @click="router.replace('/front/home')">东东弗书店</div>
      </div>
      <div class="front-header-center">
        <el-menu :default-active="router.currentRoute.value.path" router mode="horizontal" style="background: #e9f2ff; flex: 1">
          <el-menu-item index="/front/home">首页</el-menu-item>
          <el-menu-item index="/front/goods">精选图书</el-menu-item>
          <el-menu-item index="/front/cart">购物车</el-menu-item>
          <el-menu-item index="/front/orders">我的订单</el-menu-item>
          <el-menu-item index="/front/notice">系统公告</el-menu-item>
        </el-menu>
        <div style="width: 350px; margin-right: 50px" v-if="router.currentRoute.value.path !== '/front/goods'">
          <el-input clearable style="width: 240px; margin-right: 5px; height: 40px" v-model="data.name" placeholder="请输入名称搜索"></el-input>
          <el-button type="primary" style="height: 40px" @click="router.push('/front/goods?name=' + data.name)">搜 索</el-button>
        </div>
      </div>
      <div class="front-header-right">
        <div v-if="!data.user.id">
          <el-button @click="router.push('/login')">登录</el-button>
          <el-button @click="router.push('/register')">注册</el-button>
        </div>
        <div v-else>
          <el-dropdown style="cursor: pointer; height: 60px">
            <div style="display: flex; align-items: center">
              <img style="width: 40px; height: 40px; border-radius: 50%;" :src="data.user.avatar" alt="">
              <span style="margin-left: 5px;">{{ data.user.name }}</span><el-icon><arrow-down /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/front/userCollect')">我的收藏</el-dropdown-item>
                <el-dropdown-item @click="router.push('/front/userComment')">我的评价</el-dropdown-item>
                <el-dropdown-item @click="router.push('/front/address')">收货地址</el-dropdown-item>
                <el-dropdown-item @click="router.push('/front/person')">个人信息</el-dropdown-item>
                <el-dropdown-item @click="router.push('/front/password')">修改密码</el-dropdown-item>
                <el-dropdown-item @click="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </div>
    <div class="main-body">
      <RouterView @updateUser="updateUser" />
    </div>
    <footer class="front-footer"><div>© {{ new Date().getFullYear() }} 东东弗书店 版权所有</div><div>designed by qinweiyue from team12</div></footer>

  </div>
</template>

<script setup>
  import router from "@/router/index.js";
  import { reactive } from "vue";


  const data = reactive({
    user: JSON.parse(localStorage.getItem('bookstore') || '{}'),
    name: null
  })

  const logout = () => {
    localStorage.removeItem('bookstore')
    router.push('/login')
  }

  const updateUser = () => {
    data.user =  JSON.parse(localStorage.getItem('bookstore') || '{}')
  }

</script>

<style scoped>
@import "@/assets/css/front.css";
.front-layout{min-height:100vh;display:flex;flex-direction:column}
.main-body{flex:1}
.front-header{flex-shrink:0}
.front-footer{padding:22px 16px;text-align:center;color:#68778d;background:#e9f2ff;border-top:1px solid #dbe6f5;font-size:13px;line-height:1.9}

</style>