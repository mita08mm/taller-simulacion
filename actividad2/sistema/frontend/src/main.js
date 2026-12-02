import { createApp } from 'vue'
import naive from 'naive-ui'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, PieChart, HeatmapChart, RadarChart, LineChart, ScatterChart } from 'echarts/charts'
import {
  GridComponent, TooltipComponent, LegendComponent, VisualMapComponent, TitleComponent, MarkLineComponent, ToolboxComponent,
} from 'echarts/components'
import './style.css'
import App from './App.vue'

use([
  CanvasRenderer, BarChart, PieChart, HeatmapChart, RadarChart, LineChart, ScatterChart,
  GridComponent, TooltipComponent, LegendComponent, VisualMapComponent, TitleComponent, MarkLineComponent, ToolboxComponent,
])

createApp(App).use(naive).mount('#app')
