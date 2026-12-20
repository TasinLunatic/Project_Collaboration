<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { TASK_STATUS_CHART_COLORS } from '@/utils/constants'

/**
 * Stacked horizontal bars: workload per team member, split by task state.
 * 2px white gaps between segments; legend + tooltip carry the state names;
 * the Analytics view also renders a companion table (never color alone).
 */
const props = defineProps({
  workload: { type: Array, default: () => [] }
})

const chartEl = ref(null)
let chart = null
let resizeObserver = null

function render() {
  if (!chart) return
  const rows = (props.workload || []).map((w) => ({
    name: w.fullName,
    completed: w.completed,
    inProgress: w.inProgress,
    todo: w.todo,
    overdue: w.overdue
  }))

  chart.setOption(
    {
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: (params) => {
          const member = params[0]?.name || ''
          const parts = params
            .filter((p) => p.value > 0)
            .map((p) => `${p.marker} ${p.seriesName}: <strong>${p.value}</strong>`)
          const total = params.reduce((sum, p) => sum + Number(p.value || 0), 0)
          return `<strong>${member}</strong><br/>${parts.join('<br/>')}<br/>Total: ${total}`
        }
      },
      legend: {
        top: 0,
        icon: 'roundRect',
        itemWidth: 12,
        itemHeight: 9,
        textStyle: { color: '#475569', fontSize: 12 }
      },
      grid: { left: 8, right: 30, top: 34, bottom: 8, containLabel: true },
      xAxis: {
        type: 'value',
        minInterval: 1,
        axisLabel: { color: '#64748b' },
        splitLine: { lineStyle: { color: '#e7e7e7' } }
      },
      yAxis: {
        type: 'category',
        data: rows.map((r) => r.name),
        axisLabel: { color: '#334155' },
        axisLine: { lineStyle: { color: '#c2c2c2' } },
        axisTick: { show: false }
      },
      series: [
        {
          name: 'Completed',
          type: 'bar',
          stack: 'workload',
          barWidth: 18,
          itemStyle: { color: TASK_STATUS_CHART_COLORS.COMPLETED, borderColor: '#ffffff', borderWidth: 2 },
          data: rows.map((r) => r.completed)
        },
        {
          name: 'In Progress',
          type: 'bar',
          stack: 'workload',
          itemStyle: { color: TASK_STATUS_CHART_COLORS.IN_PROGRESS, borderColor: '#ffffff', borderWidth: 2 },
          data: rows.map((r) => r.inProgress)
        },
        {
          name: 'To Do',
          type: 'bar',
          stack: 'workload',
          itemStyle: { color: TASK_STATUS_CHART_COLORS.TODO, borderColor: '#ffffff', borderWidth: 2 },
          data: rows.map((r) => r.todo)
        },
        {
          name: 'Overdue',
          type: 'bar',
          stack: 'workload',
          itemStyle: { color: TASK_STATUS_CHART_COLORS.OVERDUE, borderColor: '#ffffff', borderWidth: 2 },
          data: rows.map((r) => r.overdue)
        }
      ]
    },
    true
  )
}

onMounted(() => {
  chart = echarts.init(chartEl.value)
  render()
  resizeObserver = new ResizeObserver(() => chart?.resize())
  resizeObserver.observe(chartEl.value)
})

watch(() => props.workload, render, { deep: true })

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  chart?.dispose()
  chart = null
})
</script>

<template>
  <div ref="chartEl" class="workload" role="img" aria-label="Member workload" />
</template>

<style scoped>
.workload {
  width: 100%;
  height: 300px;
}
</style>
