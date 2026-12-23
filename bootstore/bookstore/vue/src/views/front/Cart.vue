<template>
  <div style="width: 70%; margin: 20px auto; min-height: 100vh">
    <div  class="card" style="padding: 20px">
      <div style="margin-bottom: 20px">
        收货地址：
        <el-select style="width: 600px" v-model="data.addressId">
          <el-option v-for="item in data.addressList" :key="item.id" :value="item.id"
                     :label="item.name + ' | ' + item.phone + ' | ' + item.address"></el-option>
        </el-select>
      </div>

      <div style="margin-bottom: 20px">
        <el-table :data="data.cartList" stripe  @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" />
          <el-table-column label="商品图片" prop="goodsImg">
            <template #default="scope">
              <el-image @click="router.push('/front/goodsDetail?id=' + scope.row.goodsId)" style="width: 90px; height: 135px; border-radius: 5px" :src="scope.row.goodsImg"
                        :preview-src-list="[scope.row.goodsImg]" preview-teleported></el-image>
            </template>
          </el-table-column>
          <el-table-column label="商品名称" prop="goodsName"></el-table-column>
          <el-table-column label="商品单价">
            <template #default="scope">
              <div>
                <!-- 折后价 -->
                <b style="font-size: 16px; color: red;">
                  ￥{{ (scope.row.goodsPrice * (scope.row.goodsDiscount || 1)).toFixed(2) }}
                </b>
                <!-- 原价，只有打折时显示 -->
                <span v-if="scope.row.goodsDiscount && scope.row.goodsDiscount < 1"
                      style="margin-left: 8px; font-size: 14px; color: #999; text-decoration: line-through;">
                  ￥{{ scope.row.goodsPrice.toFixed(2) }}
                </span>
              </div>
            </template>
          </el-table-column>


          <el-table-column label="商品数量" prop="num">
            <template #default="scope">
              <el-input-number @change="update(scope.row)" :min="1" v-model="scope.row.num" style="width: 130px" ></el-input-number>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" fixed="right">
            <template v-slot="scope">
              <el-button type="danger" circle :icon="Delete" @click="del(scope.row.id)"></el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div style="text-align: right; line-height: 1.8">
        <div>原价：
          <b style="font-size: 16px; color: #999999; min-width: 120px; display: inline-block; text-align: left; text-decoration: line-through;">
            ￥{{ data.totalOrigin }}
          </b>
        </div>
        <div>折后价：
          <b style="font-size: 20px; color: red; min-width: 120px; display: inline-block; text-align: left">
            ￥{{ data.totalDiscount }}
          </b>
        </div>
        <div>总优惠：
          <b style="font-size: 16px; color: #efbe40; min-width: 120px; display: inline-block; text-align: left">
            -￥{{ data.totalSave }}
          </b>
        </div>
        <div style="margin-top: 10px">
          <el-button
              @click="addOrder"
              size="large"
              type="danger"
              style="width: 100px"
              :disabled="Number(data.totalDiscount) === 0"
          >
            立即下单
          </el-button>
        </div>
      </div>



    </div>

  </div>
</template>

<script setup>
import { reactive } from "vue";
import request from "@/utils/request.js";
import {Delete, Edit} from "@element-plus/icons-vue";
import {ElMessage, ElMessageBox} from "element-plus";
import router from "@/router/index.js";

const data = reactive({
  user: JSON.parse(localStorage.getItem('bookstore') || '{}'),
  addressList: [],
  addressId: null,
  cartList: [],
  totalOrigin: 0,      // 总原价
  totalDiscount: 0,    // 总折后价
  totalSave: 0,        // 总优惠金额
  rows: []
})

const addOrder = () => {
  if (!data.addressId) {
    ElMessage.warning('请选择收货地址')
    return
  }
  request.post('/orders/add?addressId=' + data.addressId, data.rows).then(res => {
    if (res.code === '200') {
      ElMessage.success('下单成功')
      // 跳转到订单页面
      router.push('/front/orders')
    } else {
      ElMessage.error(res.msg)
    }
  })
}

// 修改行数量
const update = (row) => {
  request.put('/cart/update', row).then(res => {
    calSum()
  })
}

const del = (id) => {
  ElMessageBox.confirm('您确定删除吗？', '删除确认', { type: 'warning' }).then(res => {
    request.delete('/cart/delete/' + id).then(res => {
      if (res.code === '200') {
        ElMessage.success("删除成功")
        loadCart()
      } else {
        ElMessage.error(res.msg)
      }
    })
  }).catch(err => {
    console.error(err)
  })
}

const handleSelectionChange = (rows) => {  //  rows 表示所有选中的行对象
  data.rows = rows
  calSum()
}

const calSum = () => {
  let origin = 0
  let discountTotal = 0

  data.rows.forEach(item => {
    const discount = item.goodsDiscount || 1
    origin += item.goodsPrice * item.num               // 原价累计
    discountTotal += item.goodsPrice * discount * item.num  // 折后价累计
  })

  data.totalOrigin = origin.toFixed(2)
  data.totalDiscount = discountTotal.toFixed(2)
  data.totalSave = (origin - discountTotal).toFixed(2)
}
const loadCart = () => {
  request.get('/cart/selectAll', {
    params: {
      userId: data.user.id
    }
  }).then(res => {
    data.cartList = res.data
  })
}
loadCart()

request.get('/address/selectAll', {
  params: {
    userId: data.user.id
  }
}).then(res => {
  data.addressList = res.data
  if (!data.addressId && data.addressList.length > 0) {
    data.addressId = data.addressList[0].id
  }
})
</script>