<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { KANBAN_COLUMNS, TASK_STATUS_CHART_COLORS, TASK_STATUS_META } from '@/utils/constants'

/**
 * Doughnut of the task-status distribution.
 * Status colors (validated palette) always ship with a text legend +
 * tooltip + center total — identity is never color alone.
 */
const props = defineProps({
  distribution: { type: Object, required: true }
})

const chartEl = ref(null)
let chart = null
let resizeObserver = null

function total() {
  return KANBAN_COLUMNS.reduce((sum, s) => sum + (Number(props.distribution?.[s]) || 0), 0)
}

function render() {
  if (!chart) return
  chart.setOption(
    {
      tooltip: {
        trigger: 'item',
        formatter: (p) =>
          `<strong>${p.name}</strong><br/>${p.value} task${p.value === 1 ? '' : 's'} (${p.percent}%)`
      },
      title: {
        text: String(total()),
        subtext: total() === 1 ? 'task' : 'tasks',
        left: 'center',
        top: '34%',
        textStyle: { fontSize: 26, fontWeight: 700, color: '#1e293b' },
        subtextStyle: { fontSize: 12, color: '#64748b' }
      },
      legend: {
        bottom: 0,
        icon: 'circle',
        itemWidth: 9,
        itemHeight: 9,
        textStyle: { color: '#475569', fontSize: 12 }
      },
      series: [
        {
          name: 'Task status',
          type: 'pie',
          radius: ['58%', '80%'],
          center: ['50%', '42%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#ffffff', borderWidth: 2, borderRadius: 4 },
          label: { show: false },
          emphasis: {
            label: { show: true, fontSize: 13, fontWeight: 600, color: '#1e293b' },
            labelLine: { show: false }
          },
          data: KANBAN_COLUMNS.map((s) => ({
            name: TASK_STATUS_META[s].label,
            value: Number(props.distribution?.[s]) || 0,
            itemStyle: { color: TASK_STATUS_CHART_COLORS[s] }
          }))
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

watch(() => props.distribution, render, { deep: true })

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  chart?.dispose()
  chart = null
})
</script>

<template>
  <div ref="chartEl" class="doughnut" role="img" aria-label="Task status distribution" />
</template>

<style scoped>
.doughnut {
  width: 100%;
  height: 280px;
}
</style>
