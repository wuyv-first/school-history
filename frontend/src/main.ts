import { createApp } from 'vue'
import {
  ElAside,
  ElAvatar,
  ElBreadcrumb,
  ElBreadcrumbItem,
  ElButton,
  ElCard,
  ElCarousel,
  ElCarouselItem,
  ElContainer,
  ElDescriptions,
  ElDescriptionsItem,
  ElDialog,
  ElDropdown,
  ElDropdownItem,
  ElDropdownMenu,
  ElEmpty,
  ElFooter,
  ElForm,
  ElFormItem,
  ElHeader,
  ElImage,
  ElInput,
  ElInputNumber,
  ElLoading,
  ElMain,
  ElMenu,
  ElMenuItem,
  ElOption,
  ElPagination,
  ElRadio,
  ElRadioGroup,
  ElResult,
  ElSelect,
  ElSkeleton,
  ElSubMenu,
  ElSwitch,
  ElTabPane,
  ElTable,
  ElTableColumn,
  ElTabs,
  ElTag,
  ElTree,
  ElUpload
} from 'element-plus'
import App from '@/App.vue'
import router from '@/router'
import { pinia } from '@/stores'
import '@/styles/index.css'

// Element Plus 按需引入：只注册实际用到的组件，并配套引入各自样式，避免整包体积
import 'element-plus/es/components/container/style/css'
import 'element-plus/es/components/header/style/css'
import 'element-plus/es/components/main/style/css'
import 'element-plus/es/components/footer/style/css'
import 'element-plus/es/components/aside/style/css'
import 'element-plus/es/components/button/style/css'
import 'element-plus/es/components/menu/style/css'
import 'element-plus/es/components/menu-item/style/css'
import 'element-plus/es/components/tag/style/css'
import 'element-plus/es/components/card/style/css'
import 'element-plus/es/components/result/style/css'
import 'element-plus/es/components/form/style/css'
import 'element-plus/es/components/form-item/style/css'
import 'element-plus/es/components/input/style/css'
import 'element-plus/es/components/input-number/style/css'
import 'element-plus/es/components/sub-menu/style/css'
import 'element-plus/es/components/breadcrumb/style/css'
import 'element-plus/es/components/breadcrumb-item/style/css'
import 'element-plus/es/components/dropdown/style/css'
import 'element-plus/es/components/dropdown-menu/style/css'
import 'element-plus/es/components/dropdown-item/style/css'
import 'element-plus/es/components/skeleton/style/css'
import 'element-plus/es/components/empty/style/css'
import 'element-plus/es/components/table/style/css'
import 'element-plus/es/components/table-column/style/css'
import 'element-plus/es/components/pagination/style/css'
import 'element-plus/es/components/dialog/style/css'
import 'element-plus/es/components/select/style/css'
import 'element-plus/es/components/option/style/css'
import 'element-plus/es/components/switch/style/css'
import 'element-plus/es/components/upload/style/css'
import 'element-plus/es/components/descriptions/style/css'
import 'element-plus/es/components/descriptions-item/style/css'
import 'element-plus/es/components/image/style/css'
import 'element-plus/es/components/tree/style/css'
import 'element-plus/es/components/radio/style/css'
import 'element-plus/es/components/radio-group/style/css'
import 'element-plus/es/components/loading/style/css'
import 'element-plus/es/components/carousel/style/css'
import 'element-plus/es/components/carousel-item/style/css'
import 'element-plus/es/components/tabs/style/css'
import 'element-plus/es/components/tab-pane/style/css'
import 'element-plus/es/components/avatar/style/css'

const elementComponents = [
  { name: 'ElContainer', component: ElContainer },
  { name: 'ElHeader', component: ElHeader },
  { name: 'ElMain', component: ElMain },
  { name: 'ElFooter', component: ElFooter },
  { name: 'ElAside', component: ElAside },
  { name: 'ElButton', component: ElButton },
  { name: 'ElMenu', component: ElMenu },
  { name: 'ElMenuItem', component: ElMenuItem },
  { name: 'ElSubMenu', component: ElSubMenu },
  { name: 'ElTag', component: ElTag },
  { name: 'ElCard', component: ElCard },
  { name: 'ElResult', component: ElResult },
  { name: 'ElForm', component: ElForm },
  { name: 'ElFormItem', component: ElFormItem },
  { name: 'ElInput', component: ElInput },
  { name: 'ElInputNumber', component: ElInputNumber },
  { name: 'ElBreadcrumb', component: ElBreadcrumb },
  { name: 'ElBreadcrumbItem', component: ElBreadcrumbItem },
  { name: 'ElDropdown', component: ElDropdown },
  { name: 'ElDropdownMenu', component: ElDropdownMenu },
  { name: 'ElDropdownItem', component: ElDropdownItem },
  { name: 'ElSkeleton', component: ElSkeleton },
  { name: 'ElEmpty', component: ElEmpty },
  { name: 'ElTable', component: ElTable },
  { name: 'ElTableColumn', component: ElTableColumn },
  { name: 'ElPagination', component: ElPagination },
  { name: 'ElRadio', component: ElRadio },
  { name: 'ElRadioGroup', component: ElRadioGroup },
  { name: 'ElDialog', component: ElDialog },
  { name: 'ElSelect', component: ElSelect },
  { name: 'ElOption', component: ElOption },
  { name: 'ElSwitch', component: ElSwitch },
  { name: 'ElUpload', component: ElUpload },
  { name: 'ElDescriptions', component: ElDescriptions },
  { name: 'ElDescriptionsItem', component: ElDescriptionsItem },
  { name: 'ElImage', component: ElImage },
  { name: 'ElTree', component: ElTree },
  { name: 'ElCarousel', component: ElCarousel },
  { name: 'ElCarouselItem', component: ElCarouselItem },
  { name: 'ElTabs', component: ElTabs },
  { name: 'ElTabPane', component: ElTabPane },
  { name: 'ElAvatar', component: ElAvatar }
] as const

const app = createApp(App)

elementComponents.forEach(({ name, component }) => {
  app.component(name, component)
})

// v-loading 指令：表格 / 表单加载态统一使用
app.use(ElLoading)

app.use(pinia)
app.use(router)
app.mount('#app')
