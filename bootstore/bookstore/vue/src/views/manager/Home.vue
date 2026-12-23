<template>
  <div>
    <div class="card" style="margin-bottom: 5px">您好！{{ data.user?.name }}，欢迎使用本系统！</div>

    <div class="card" style="margin-bottom: 10px">
      <div style="height: 400px" id="line"></div>
    </div>

    <div style="display: flex; grid-gap: 10px">
      <div style="flex: 1" class="card">
        <div style="height: 400px" id="bar"></div>
      </div>

      <div style="flex: 1" class="card">
        <div style="height: 400px" id="pie1"></div>
      </div>
    </div>

  </div>
</template>

<script setup>

import {reactive, onMounted } from "vue";
import request from "@/utils/request.js";
import {ElMessage} from "element-plus";
import * as echarts from 'echarts'

const lineOption = {
  title: {
    text: '近30天商品销售额的趋势图',
    left: 'center'
  },
  tooltip: {
    trigger: 'axis'
  },
  legend: {
    left: 'left'
  },
  xAxis: {
    type: 'category',
    data: []
  },
  yAxis: {
    type: 'value'
  },
  series: [
    {
      data: [],
      type: 'line',
      smooth: true,
      areaStyle: {
        opacity: 0.8, // 阴影的透明度
        color: 'rgb(185,190,255)' // 阴影的颜色和透明度
      },
      markPoint: {
        data: [
          { type: 'max', name: 'Max' },
          { type: 'min', name: 'Min' }
        ]
      },
      markLine: {
        data: [{ type: 'average', name: 'Avg' }]
      }
    },
  ]
}

const barOption = {
  title: {
    text: '图书销售额前五名',
    left: 'center'
  },
  tooltip: {
    trigger: 'axis'
  },
  xAxis: {
    type: 'category',
    data: [],
    axisLabel: {
      interval: 0,
      formatter: function (value) {
        return value.length > 5 ? value.substring(0, 5) + '\n' + value.substring(5) : value;
      }
    }
  },
  yAxis: {
    type: 'value',
    name: '销售额'
  },
  series: [
    {
      data: [],
      type: 'bar',
      barWidth: '40%',
    }
  ]
}


const pieOption1 = {
  title: {
    text: '图书分类数量比例图',
    subtext: '比例图',
    left: 'center'
  },
  tooltip: {
    trigger: 'item'
  },
  legend: {
    orient: 'vertical',
    left: 'left'
  },
  series: [
    {
      type: 'pie',
      center: ['50%', '60%'],
      radius: '50%',
      data: [],
      label: {
        show: true,
        formatter(param) {
          return param.name + ' (' + param.percent + '%)';
        }
      },
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowOffsetX: 0,
          shadowColor: 'rgba(0, 0, 0, 0.5)'
        }
      }
    }
  ]
}

const data = reactive({
  user: JSON.parse(localStorage.getItem('bookstore') || '{}'),

})


onMounted(() => {
  // 请求数据  初始化图表
// 折线图
  let lineDom = document.getElementById('line');
  let lineChart = echarts.init(lineDom);

  request.get('/selectLine').then(res => {
    lineOption.xAxis.data = res.data.date || []
    lineOption.series[0].data = res.data.count || []
    lineChart.setOption(lineOption)
  })

  // 柱状图
  let barDom = document.getElementById('bar');
  let barChart = echarts.init(barDom);

  request.get('/selectTop5').then(res => {
    const colors = ['#e96769','#5d6dc6','#f6c95c','#93cd76', '#7dbfde'];

    barOption.xAxis.data = res.data.map(item => item.name)
    barOption.series[0].data = res.data.map((item, index) => ({
      value: item.value,
      itemStyle: { color: colors[index % colors.length] }
    }))
    barChart.setOption(barOption)
  })



  // 饼图2
  let pieDom1 = document.getElementById('pie1');
  let pieChart1 = echarts.init(pieDom1);
  request.get('/selectPie1').then(res => {
    pieOption1.series[0].data = res.data || []
    pieChart1.setOption(pieOption1)
  })

})


</script>