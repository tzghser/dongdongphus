<template>
  <div>
    <div class="card" style="margin-bottom: 5px">
      <el-input v-model="data.orderNo" prefix-icon="Search" style="width: 240px; margin-right: 10px" placeholder="请输入订单编号查询" clearable @keyup.enter="search"></el-input>
      <el-button type="info" plain @click="search" :loading="data.loading">查询</el-button>
      <el-button type="warning" plain style="margin: 0 10px" @click="reset">重置</el-button>
    </div>
    <div class="card" style="margin-bottom: 5px" v-if="data.user.role === 'ADMIN'">
      <el-button type="danger" plain @click="delBatch">批量删除</el-button>
    </div>

    <div class="card" style="margin-bottom: 5px">
      <el-table stripe row-key="id" v-loading="data.loading" :data="data.tableData" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" v-if="data.user.role === 'ADMIN'" />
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
                      <!-- 有折扣 -->
                      <template v-if="scope.row.discount < 1">
                        <!-- 折后价 -->
                        <b style="font-size: 16px; color: red">
                          ￥{{ (scope.row.price * scope.row.discount).toFixed(2) }}
                        </b>
                        <!-- 原价-->
                        <span style="font-size: 14px; color: gray; text-decoration: line-through; margin-left: 8px">
                            ￥{{ scope.row.price.toFixed(2) }}
                          </span>
                      </template>

                      <!-- 无折扣 -->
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
        <el-table-column prop="userName" label="下单人" />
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
            <el-button size="small" type="primary" plain @click="changeStatus(scope.row)" v-if="scope.row.status === '待发货'">发货</el-button>
            <el-button size="small" type="danger" plain @click="del(scope.row.id)" v-if="data.user.role === 'ADMIN'">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div class="card" v-if="data.total">
      <el-pagination background layout="total, sizes, prev, pager, next, jumper"
                     :current-page="data.pageNum" :page-size="data.pageSize"
                     :page-sizes="[10, 20, 50]" :total="data.total"
                     @current-change="changePage" @size-change="changePageSize" />
    </div>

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
  form: {},
  tableData: [],
  pageNum: 1,
  pageSize: 10,
  total: 0,
  orderNo: null,
  appliedOrderNo: null,
  loading: false,
  ids: []
})

let latestRequest = 0
const load = async () => {
  const requestId = ++latestRequest
  data.loading = true
  try {
    const res = await request.get('/orders/selectPage', {
      params: { pageNum: data.pageNum, pageSize: data.pageSize, orderNo: data.appliedOrderNo }
    })
    if (requestId !== latestRequest) return
    if (res.code !== '200') { ElMessage.error(res.msg || '订单加载失败'); return }
    data.total = Number(res.data?.total) || 0
    const lastPage = Math.max(1, Math.ceil(data.total / data.pageSize))
    if (data.pageNum > lastPage) {
      data.pageNum = lastPage
      return load()
    }
    data.tableData = res.data?.list || []
    data.ids = []
  } catch {
    // Network errors are displayed by the shared request interceptor.
  } finally {
    if (requestId === latestRequest) data.loading = false
  }
}
const search = () => {
  data.appliedOrderNo = data.orderNo?.trim() || null
  data.pageNum = 1
  load()
}
const changePage = page => {
  if (page === data.pageNum) return
  data.pageNum = page
  load()
}
const changePageSize = size => {
  data.pageSize = size
  data.pageNum = 1
  load()
}

// const handleAdd = () => {
//   data.form = {}
//   data.formVisible = true
// }
//
// const handleEdit = (row) => {
//   data.form = JSON.parse(JSON.stringify(row))
//   data.formVisible = true
// }

// const add = () => {
//   request.post('/orders/add', data.form).then(res => {
//     if (res.code === '200') {
//       ElMessage.success('操作成功')
//       data.formVisible = false
//       load()
//     } else {
//       ElMessage.error(res.msg)
//     }
//   })
// }

const changeStatus = (row) => {
  ElMessageBox.confirm('您确定发货吗？', '发货确认', { type: 'warning' }).then(res => {
    let form = JSON.parse(JSON.stringify(row))
    form.status = '待收货'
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
//
// const update = () => {
//   request.put('/orders/update', data.form).then(res => {
//     if (res.code === '200') {
//       ElMessage.success('操作成功')
//       data.formVisible = false
//       load()
//     } else {
//       ElMessage.error(res.msg)
//     }
//   })
// }
//
// const save = () => {
//   data.form.id ? update() : add()
// }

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
  search()
}

load()
</script>