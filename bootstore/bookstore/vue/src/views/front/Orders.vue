<template>
  <div style="width: 70%; margin: 20px auto; min-height: 100vh">
    <div class="card" style="padding: 20px">

      <div style="margin-bottom: 15px">
        <el-input v-model="data.orderNo" prefix-icon="Search" style="width: 300px; height: 40px; margin-right: 10px" placeholder="请输入订单编号查询"></el-input>
        <el-button type="info" style="height: 40px;" plain @click="load">查询</el-button>
        <el-button type="warning" plain style="margin: 0 10px; height: 40px" @click="reset">重置</el-button>
      </div>

      <div style="margin-bottom: 15px">
        <el-table stripe :data="data.tableData">
          <el-table-column type="expand">
            <template #default="props">
              <div style="padding: 10px">
                <h3>订单详情</h3>
                <el-table border :data="props.row.orderDetailList" strsipe>
                  <el-table-column label="商品图片" prop="goodsImg">
                    <template #default="scope">
                      <el-image @click="router.push('/front/goodsDetail?id=' + scope.row.goodsId)" style="width: 75px; height: 100px; border-radius: 5px" :src="scope.row.goodsImg"
                                :preview-src-list="[scope.row.goodsImg]" preview-teleported></el-image>
                    </template>
                  </el-table-column>
                  <el-table-column label="商品名称" prop="goodsName"></el-table-column>
                  <el-table-column label="价格" >
                    <template #default="scope">
                      <div>
                        <template v-if="scope.row.discount < 1">
                          <b style="font-size: 16px; color: red">
                            ￥{{ (scope.row.price * scope.row.discount).toFixed(2) }}
                          </b>
                          <span style="font-size: 14px; color: gray; text-decoration: line-through; margin-left: 8px">
                            ￥{{ scope.row.price.toFixed(2) }}
                          </span>
                        </template>
                        <template v-else>
                          <b style="font-size: 16px; color: red">
                            ￥{{ scope.row.price.toFixed(2) }}
                          </b>
                        </template>
                      </div>
                    </template>
                  </el-table-column>

                  <el-table-column label="商品数量" prop="num">
                    <template #default="scope">
                     x {{ scope.row.num }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="100" fixed="right">
                    <template v-slot="scope">
                      <el-button size="small" type="primary" plain @click="handelComment(scope.row)" v-if="props.row.status === '已完成'">评价</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>

            </template>
          </el-table-column>
          <el-table-column prop="name" label="名称" show-overflow-tooltip />
          <el-table-column prop="orderNo" label="订单编号"show-overflow-tooltip />
          <el-table-column prop="total" label="总价格">
            <template #default="scope">
              <b style="color: red">￥{{ scope.row.total }}</b>
            </template>
          </el-table-column>
          <el-table-column prop="time" label="下单时间" width="180" />
          <el-table-column label="收货信息" show-overflow-tooltip>
            <template #default="scope">
              {{ scope.row.addressName }} | {{ scope.row.addressPhone }} | {{ scope.row.address }}
            </template>
          </el-table-column>
          <el-table-column label="订单状态">
            <template #default="scope">
              <el-tag type="danger" v-if="scope.row.status === '已取消'">已取消</el-tag>
              <el-tag type="warning" v-if="scope.row.status === '待支付'">待支付</el-tag>
              <el-tag type="primary" v-if="scope.row.status === '待发货'">待发货</el-tag>
              <el-tag type="info" v-if="scope.row.status === '待收货'">待收货</el-tag>
              <el-tag type="success" v-if="scope.row.status === '已完成'">已完成</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template v-slot="scope">
              <el-button size="small" type="primary" plain @click="handlePay(scope.row.id)" v-if="scope.row.status === '待支付'">支付</el-button>
              <el-button size="small" type="danger" plain @click="cancel(scope.row)" v-if="scope.row.status === '待支付'">取消</el-button>
              <el-button size="small" type="info" plain @click="changeStatus(scope.row)" v-if="scope.row.status === '待收货'">确认收货</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div v-if="data.total">
        <el-pagination @current-change="load" layout="total, prev, pager, next" :page-size="data.pageSize" v-model:current-page="data.pageNum" :total="data.total" />
      </div>
    </div>

    <el-dialog title="支付" v-model="data.formVisible" width="30%" destroy-on-close>
      <div style="text-align: center; padding: 50px 0;">
        <el-radio-group v-model="data.payType">
          <el-radio value="zfb">
            <div style="display: flex; align-items: center;"><img src="@/assets/imgs/zfb.png" alt="" style="width: 50px; height: 50px">
              <span style="font-size: 20px; margin-left: 10px">支付宝</span>
            </div>
          </el-radio>
          <el-radio value="wx">
            <div style="display: flex; align-items: center;"><img src="@/assets/imgs/wx.png" alt="" style="width: 50px; height: 50px">
              <span style="font-size: 20px; margin-left: 10px">微信支付</span>
            </div>
          </el-radio>
        </el-radio-group>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="data.formVisible = false">取 消</el-button>
          <el-button type="primary" @click="pay">确定支付</el-button>
        </span>
      </template>
    </el-dialog>

    <el-dialog title="商品评价" v-model="data.formVisible1" width="40%" destroy-on-close>
      <el-form ref="form" :model="data.form1" label-width="70px" style="padding: 20px">
        <el-form-item prop="content" label="评价内容">
          <el-input type="textarea" :rows="5" v-model="data.form1.content" placeholder="请输入评价内容"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="data.formVisible1 = false">取 消</el-button>
          <el-button type="primary" @click="saveComment">确 定</el-button>
        </span>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>

import {reactive} from "vue";
import request from "@/utils/request.js";
import {ElMessage, ElMessageBox} from "element-plus";
import {Delete, Edit} from "@element-plus/icons-vue";
import router from "@/router/index.js";


const data = reactive({
  user: JSON.parse(localStorage.getItem('bookstore') || '{}'),
  formVisible: false,
  formVisible1: false,
  form: {},
  form1: {},
  tableData: [],
  pageNum: 1,
  pageSize: 10,
  total: 0,
  orderNo: null,
  ids: [],
  orderId: null,
  payType: 'zfb'
})

const handelComment = (row) => {
  data.formVisible1 = true
  data.form1 = { userId: data.user.id, goodsId: row.goodsId }
}

const saveComment = () => {
  if (!data.form1.content) {
    ElMessage.warning('请输入评价内容')
    return
  }
  request.post('/comment/add', data.form1).then(res => {
    if (res.code === '200') {
      ElMessage.success('评价成功')
      data.formVisible1 = false
    } else {
      ElMessage.error(res.msg)
    }
  })
}

const handlePay = (orderId) => {
  data.orderId = orderId
  data.formVisible = true
}

const pay = () => {
  request.put('/orders/pay/' + data.orderId).then(res => {
    if (res.code === '200') {
      ElMessage.success('支付成功')
      data.formVisible = false
      load()
    } else {
      ElMessage.error(res.msg)
    }
  })
}

const load = () => {
  request.get('/orders/selectPage', {
    params: {
      pageNum: data.pageNum,
      pageSize: data.pageSize,
      orderNo: data.orderNo,
      userId: data.user.id
    }
  }).then(res => {
    if (res.code === '200') {
      data.tableData = res.data?.list || []
      data.total = res.data?.total
    } else {
      ElMessage.error(res.msg)
    }
  })
}

const add = () => {
  request.post('/orders/add', data.form).then(res => {
    if (res.code === '200') {
      ElMessage.success('操作成功')
      data.formVisible = false
      load()
    } else {
      ElMessage.error(res.msg)
    }
  })
}

const changeStatus = (row) => {
  ElMessageBox.confirm('您确定收到货品了吗？', '收货确认', { type: 'warning' }).then(res => {
    let form = JSON.parse(JSON.stringify(row))
    form.status = '已完成'
    request.put('/orders/update', form).then(res => {
      if (res.code === '200') {
        ElMessage.success('操作成功')
        load()
      } else {
        ElMessage.error(res.msg)
      }
    })
  }).catch()
}

const cancel = (row) => {
  ElMessageBox.confirm('您确定取消支付吗？', '取消确认', { type: 'warning' }).then(res => {
    let form = JSON.parse(JSON.stringify(row))
    form.status = '已取消'
    request.put('/orders/update', form).then(res => {
      if (res.code === '200') {
        ElMessage.success('操作成功')
        load()
      } else {
        ElMessage.error(res.msg)
      }
    })
  }).catch()
}

const save = () => {
  data.form.id ? update() : add()
}

const del = (id) => {
  ElMessageBox.confirm('删除后数据无法恢复，您确定删除吗？', '删除确认', { type: 'warning' }).then(res => {
    request.delete('/orders/delete/' + id).then(res => {
      if (res.code === '200') {
        ElMessage.success("删除成功")
        load()
      } else {
        ElMessage.error(res.msg)
      }
    })
  }).catch(err => {
    console.error(err)
  })
}
const delBatch = () => {
  if (!data.ids.length) {
    ElMessage.warning("请选择数据")
    return
  }
  ElMessageBox.confirm('删除后数据无法恢复，您确定删除吗？', '删除确认', { type: 'warning' }).then(res => {
    request.delete("/orders/delete/batch", {data: data.ids}).then(res => {
      if (res.code === '200') {
        ElMessage.success('操作成功')
        load()
      } else {
        ElMessage.error(res.msg)
      }
    })
  }).catch(err => {
    console.error(err)
  })
}
const handleSelectionChange = (rows) => {
  data.ids = rows.map(v => v.id)
}

const reset = () => {
  data.orderNo = null
  load()
}

load()
</script>