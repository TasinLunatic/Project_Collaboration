<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { KANBAN_COLUMNS, TASK_STATUS_CHART_COLORS, TASK_STATUS_META, CHART_THEME } from '@/utils/constants'
import { useTheme } from '@/composables/useTheme'

/**
 * Doughnut of the task-status distribution.
 * Status colors (validated palette) always ship with a text legend +
 * tooltip + center total — identity is never color alone. Chrome colors
 * adapt to the selected theme; status fills stay constant.
 */
const props = defineProps({
  distribution: { type: Object, required: true }
})

const { isDark } = useTheme()

const chartEl = ref(null)
let chart = null
let resizeObserver = null

function theme() {
  return CHART_THEME[isDark.value ? 'dark' : 'light']
}

function total() {
  return KANBAN_COLUMNS.reduce((sum, s) => sum + (Number(props.distribution?.[s]) || 0), 0)
}

function render() {
  if (!chart) return
  const t = theme()
  chart.setOption(
    {
      tooltip: {
        trigger: 'item',
        backgroundColor: t.tooltipBg,
        borderColor: t.tooltipBorder,
        textStyle: { color: t.ink },
        formatter: (p) =>
          `<strong>${p.name}</strong><br/>${p.value} task${p.value === 1 ? '' : 's'} (${p.percent}%)`
      },
      title: {
        text: String(total()),
        subtext: total() === 1 ? 'task' : 'tasks',
        left: 'center',
        top: '34%',
        textStyle: { fontSize: 26, fontWeight: 700, color: t.ink },
        subtextStyle: { fontSize: 12, color: t.inkSecondary }
      },
      legend: {
        bottom: 0,
        icon: 'circle',
        itemWidth: 9,
        itemHeight: 9,
        textStyle: { color: t.inkSecondary, fontSize: 12 }
      },
      series: [
        {
          name: 'Task status',
          type: 'pie',
          radius: ['58%', '80%'],
          center: ['50%', '42%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: t.segmentGap, borderWidth: 2, borderRadius: 4 },
          label: { show: false },
          emphasis: {
            label: { show: true, fontSize: 13, fontWeight: 600, color: t.ink },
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
watch(isDark, render)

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
