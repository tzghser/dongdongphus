<template>
  <div style="background-color: #f7f7ff; min-height: 100vh; padding-bottom: 100px">
    <div style="width: 60%; margin: 0 auto; padding: 20px 0">
      <div class="card" style="padding: 20px; display: flex; grid-gap: 20px">
        <img :src="data.goods.img" alt="" style="width: 350px; height: 500px; align: center">
        <div style="flex: 1">
          <div
              style="background-color: #83a3ed;
              padding-left: 10px;
              height: 30px;
              line-height: 30px;
              color: white;
              font-weight: bold;
              font-size: 18px;
              text-align: center"
          >
            东东弗书店，欢迎您的选购
          </div>

          <el-form
              label-width="100px"
              label-position="right"
              size="default"
              :label-style="{ color: '#336bec', fontWeight: 'bold' }"
              style="margin-top: 10px"
          >
            <el-form-item label="书籍名称：">
              <span style="font-weight: bold; font-size: 20px">{{ data.goods.name }}</span>
            </el-form-item>

            <el-form-item label="书籍简介：">
              <span >{{ data.goods.description }}</span>
            </el-form-item>

            <el-form-item label="作者：">
              <span>{{ data.goods.author }}</span>
            </el-form-item>

            <el-form-item label="出版社：">
              <span>{{ data.goods.publisher }}</span>
            </el-form-item>

            <el-form-item label="单价：">
              <div style="display: flex; align-items: flex-end; gap: 8px">
                <template v-if="data.goods.discount && data.goods.discount<1">
                  <div style="color: red; font-size: 20px; font-weight: bold;">
                    ￥{{ (data.goods.price * (data.goods.discount ?? 1)).toFixed(2) }}
                  </div>
                  <div style="color: #999; font-size: 16px; text-decoration: line-through;">
                    ￥{{ (data.goods.price).toFixed(2) }}
                  </div>
                </template>
                <template v-else>
                  <div style="color: red; font-size: 20px; font-weight: bold;">
                    ￥{{ (data.goods.price).toFixed(2) }}
                  </div>
                </template>
              </div>
            </el-form-item>

            <el-form-item label="购买数量：">
              <div style="display: flex; align-items: center; gap: 10px">
                <el-input-number v-model="data.num" :min="1" :max="Math.min(10000, data.goods.store || 1)" :precision="0" style="height: 40px; width: 120px" />
                <el-button @click="handleBuy" :disabled="data.goods.status !== '上架' || !data.goods.store" style="height: 40px; width: 100px" type="danger">立即购买</el-button>
                <el-button @click="addCart" style="height: 40px; width: 100px" type="danger">加入购物车</el-button>
                <div style="margin-left: 20px; text-align: center; cursor: pointer">
                  <div @click="handleCollect">
                    <el-icon size="18" v-if="data.goods.userCollect"><StarFilled color="red" /></el-icon>
                    <el-icon size="18" v-else><Star /></el-icon>
                  </div>
                  <div @click="handleCollect" style="margin-top: -5px">
                    <span style="color: red; font-size: 12px" v-if="data.goods.userCollect">取消收藏</span>
                    <span style="color: #666; font-size: 12px" v-else>收藏</span>
                  </div>
                </div>
              </div>
            </el-form-item>
          </el-form>

          <div style="margin-top: 20px; color: #666">
            提 示：本店全部书籍支持7天无理由退货，存在质量问题，可联系平台售后
          </div>

        </div>
      </div>

      <div class="card" style="padding: 20px; margin: 20px 0">
        <div style="font-size: 20px; font-weight: bold; margin-bottom: 40px">用户评价（{{ data.total }}）</div>

        <div>
          <div v-for="item in data.commentList" :key="item.id">
            <div style="display: flex; grid-gap: 20px; margin-bottom: 15px">
              <img style="width: 50px; height: 50px; border-radius: 50%" :src="item.userAvatar" alt="">
              <div style="flex: 1; border-bottom: 1px solid #ddd; padding-bottom: 15px;">
                <div style="margin-bottom: 5px">{{ item.userName }}</div>
                <div style="margin-bottom: 10px; color: #888; font-size: 12px">{{ item.time }} · {{ item.goodsName }}</div>
                <div>{{ item.content }}</div>
              </div>
            </div>
          </div>
        </div>

        <div v-if="data.total">
          <el-pagination @current-change="load" layout="total, prev, pager, next" :page-size="data.pageSize" v-model:current-page="data.pageNum" :total="data.total" />
        </div>
      </div>

    </div>


    <el-dialog title="立即购买" v-model="data.formVisible" width="40%" destroy-on-close>
      <div style="padding: 30px; margin-bottom: 50px">
        <div style="margin-bottom: 15px">购买：<b>{{ data.goods.name }} x {{ data.num }}</b></div>
        <div style="display: flex; align-items: center;">
          <div style="width: 100px">收货地址：</div>
          <el-select style="width: 600px" v-model="data.addressId">
            <el-option v-for="item in data.addressList" :key="item.id" :value="item.id"
                       :label="item.name + ' | ' + item.phone + ' | ' + item.address"></el-option>
          </el-select>
        </div>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="data.formVisible = false" :disabled="buying">取 消</el-button>
          <el-button type="primary" @click="buy" :loading="buying">确定购买</el-button>
        </span>
      </template>
    </el-dialog>
  </div>


</template>

<script setup>
import { reactive } from "vue";
import { useSubmission } from "@/utils/submission";
import router from "@/router/index.js";
import request from "@/utils/request.js";
import {ElMessage} from "element-plus";

const data = reactive({
  user: JSON.parse(localStorage.getItem('bookstore') || '{}'),
  id: router.currentRoute.value.query.id,
  goods: {
    img: '',
    name: '',
    description: '',
    author: '',
    publisher: '',
    price: 0,
    discount: 1,
    userCollect: false
  },
  num: 1,
  formVisible: false,
  addressId: null,
  addressList: [],
  total: 0,
  pageNum: 1,
  pageSize: 10,
  commentList: []
})

const loadComment = () => {
  request.get('/comment/selectPage', {
    params: {
      pageNum: data.pageNum,
      pageSize: data.pageSize,
      goodsId: data.id
    }
  }).then(res => {
    if (res.code === '200') {
      data.commentList = res.data?.list || []
      data.total = res.data?.total
    }
  })
}
loadComment()

request.get('/address/selectAll', {
  params: { userId: data.user.id }
}).then(res => {
  data.addressList = res.code === '200' && Array.isArray(res.data) ? res.data : []
  if (data.addressList.length > 0) {
    data.addressId = data.addressList[0].id;
  }
})

const { submit: buy, busy: buying } = useSubmission(async () => {
  if (!data.addressId) {
    ElMessage.warning('请选择收货地址')
    return
  }
  if (!Number.isInteger(data.num) || data.num < 1 || data.num > 10000) {
    ElMessage.warning('请输入1至10000的整数数量'); return
  }
  return request.post('/orders/buy-now', { addressId: data.addressId, goodsId: Number(data.id), num: data.num }).then(res => {
    if (res.code === '200') {
      ElMessage.success('下单成功')
      data.formVisible = false
      // 跳转到订单页面
      router.push('/front/orders')
    } else {
      ElMessage.error(res.msg)
    }
  })
})

const handleBuy = () => {
  if (!data.user.token || data.user.role !== 'USER') {
    ElMessage.warning('请使用普通用户账号登录后购买'); router.push('/login'); return
  }
  if (!data.addressList.length) {
    ElMessage.warning('请先添加收货地址'); router.push('/front/address'); return
  }
  data.formVisible = true
  //data.addressId = null
}

const addCart = () => {
  request.post('/cart/add', { goodsId: data.id, userId: data.user.id, num: data.num }).then(res => {
    if (res.code === '200') {
      ElMessage.success('加入购物车成功')
    } else {
      ElMessage.error('操作失败')
    }
  })
}

// 收藏 / 取消收藏
const handleCollect = () => {
  request.post('/collect/add', { userId: data.user.id, goodsId: data.id }).then(res => {
    if (res.code === '200') {
      ElMessage.success('操作成功')

      load()
    } else {
      ElMessage.error('操作失败')
    }
  })
}

const load = () => {
  request.get('/goods/selectById/' + data.id).then(res => {
    data.goods = res.data
  })
}
load()
</script>