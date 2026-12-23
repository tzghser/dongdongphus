<template>
  <div style="background-color: #f7f7ff; min-height: 100vh; padding-bottom: 100px">
    <div style="width: 70%; margin: 0 auto">
      <el-carousel height="500px" style="margin-bottom: 30px">
        <el-carousel-item v-for="item in data.banners" :key="item">
          <img :src="item.img" alt="" style="width: 100%; cursor: pointer" @click="router.push('/front/goodsDetail?id=' + item.goodsId)">
        </el-carousel-item>
      </el-carousel>

      <div style="margin-bottom: 30px">
        <div style="color: #2660c1; font-size: 26px; font-weight: bold; margin-bottom: 20px">热销图书</div>
        <div>
          <el-row :gutter="20">
           <el-col :span="6" v-for="item in data.hotGoodsList" :key="item.id">
             <div style="cursor: pointer" @click="router.push('/front/goodsDetail?id=' + item.id)" class="goods-item">
               <img :src="item.img" alt="" style="width: 260px; height: 375px; border-radius: 5px">
               <div style="font-size: 18px; margin: 10px 0" class="line1">{{ item.name }}</div>
               <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 8px;">
                 <div style="display: flex; align-items: center; gap: 8px;">
                   <template v-if="item.discount && item.discount < 1">
                     <div style="color: red; font-size: 20px; font-weight: bold">
                       ￥{{ (item.price * item.discount).toFixed(2) }}
                     </div>
                     <div style="color: #999; text-decoration: line-through; font-size: 16px">
                       ￥{{ item.price.toFixed(2) }}
                     </div>
                   </template>
                   <template v-else>
                     <div style="color: red; font-size: 20px; font-weight: bold">
                       ￥{{ item.price.toFixed(2) }}
                     </div>
                   </template>
                 </div>
                 <div style="color: #666">
                   {{ item.saleCount }}人购买
                 </div>
               </div>
             </div>
           </el-col>
          </el-row>
        </div>
      </div>

      <div style="margin-top: 60px">
        <div style="display: flex; align-items: center">
          <div style="color: #2660c1; font-size: 26px; font-weight: bold; margin-bottom: 20px; flex: 1">精选图书</div>
          <div style="cursor: pointer; font-size: 20px; color: #265fbf" @click="router.push('/front/goods')"> >>全部图书</div>
        </div>

        <div>
          <el-row :gutter="20">
            <el-col :span="6" v-for="item in data.goodsList" :key="item.id">
              <div style="cursor: pointer; margin-bottom: 20px" @click="router.push('/front/goodsDetail?id=' + item.id)"  class="goods-item">
                <img :src="item.img" alt="" style="width: 260px; height: 375px; border-radius: 5px">
                <div style="font-size: 18px; margin: 10px 0" class="line1">{{ item.name }}</div>
                <div style="display: flex; justify-content: space-between; align-items: center; margin-top: 8px;">
                  <div style="display: flex; align-items: center; gap: 8px;">
                    <template v-if="item.discount && item.discount < 1">
                      <div style="color: red; font-size: 20px; font-weight: bold">
                        ￥{{ (item.price * item.discount).toFixed(2) }}
                      </div>
                      <div style="color: #999; text-decoration: line-through; font-size: 16px">
                        ￥{{ item.price.toFixed(2) }}
                      </div>
                    </template>
                    <template v-else>
                      <div style="color: red; font-size: 20px; font-weight: bold">
                        ￥{{ item.price.toFixed(2) }}
                      </div>
                    </template>
                  </div>
                  <div style="color: #666">
                    {{ item.saleCount }}人购买
                  </div>
                </div>
              </div>
            </el-col>
          </el-row>
        </div>

      </div>

    </div>

  </div>
</template>

<script setup>
import { reactive } from "vue";
import request from "@/utils/request.js";
import router from "@/router/index.js";

const data = reactive({
  banners: [],
  hotGoodsList: [],
  goodsList: []
})

request.get('/banner/selectAll').then(res => {
  data.banners = res.data
})

request.get('/goods/selectHot').then(res => {
  data.hotGoodsList = res.data
})

request.get('/goods/selectPage', {
  params: {
    pageNum: 1,
    pageSize: 8,
    status: '上架'
  }
}).then(res => {
  data.goodsList = res.data.list
})
</script>

<style>
.goods-item img{
  transition: all 0.5s;
}
.goods-item:hover img{
  scale: 1.05;
}
</style>