<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { TASK_STATUS_CHART_COLORS, CHART_THEME } from '@/utils/constants'
import { useTheme } from '@/composables/useTheme'

/**
 * Stacked horizontal bars: workload per team member, split by task state.
 * 2px surface-colored gaps between segments; legend + tooltip carry the
 * state names; the Analytics view also renders a companion table
 * (never color alone). Chrome adapts to the selected theme.
 */
const props = defineProps({
  workload: { type: Array, default: () => [] }
})

const { isDark } = useTheme()

const chartEl = ref(null)
let chart = null
let resizeObserver = null

function theme() {
  return CHART_THEME[isDark.value ? 'dark' : 'light']
}

function render() {
  if (!chart) return
  const t = theme()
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
        backgroundColor: t.tooltipBg,
        borderColor: t.tooltipBorder,
        textStyle: { color: t.ink },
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
        textStyle: { color: t.inkSecondary, fontSize: 12 }
      },
      grid: { left: 8, right: 30, top: 34, bottom: 8, containLabel: true },
      xAxis: {
        type: 'value',
        minInterval: 1,
        axisLabel: { color: t.inkSecondary },
        splitLine: { lineStyle: { color: t.grid } }
      },
      yAxis: {
        type: 'category',
        data: rows.map((r) => r.name),
        axisLabel: { color: t.ink },
        axisLine: { lineStyle: { color: t.axis } },
        axisTick: { show: false }
      },
      series: [
        {
          name: 'Completed',
          type: 'bar',
          stack: 'workload',
          barWidth: 18,
          itemStyle: { color: TASK_STATUS_CHART_COLORS.COMPLETED, borderColor: t.segmentGap, borderWidth: 2 },
          data: rows.map((r) => r.completed)
        },
        {
          name: 'In Progress',
          type: 'bar',
          stack: 'workload',
          itemStyle: { color: TASK_STATUS_CHART_COLORS.IN_PROGRESS, borderColor: t.segmentGap, borderWidth: 2 },
          data: rows.map((r) => r.inProgress)
        },
        {
          name: 'To Do',
          type: 'bar',
          stack: 'workload',
          itemStyle: { color: TASK_STATUS_CHART_COLORS.TODO, borderColor: t.segmentGap, borderWidth: 2 },
          data: rows.map((r) => r.todo)
        },
        {
          name: 'Overdue',
          type: 'bar',
          stack: 'workload',
          itemStyle: { color: TASK_STATUS_CHART_COLORS.OVERDUE, borderColor: t.segmentGap, borderWidth: 2 },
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
watch(isDark, render)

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
