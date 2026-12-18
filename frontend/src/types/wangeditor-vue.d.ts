/**
 * wangEditor Vue 组件类型补充声明。
 *
 * <p>@wangeditor/editor-for-vue 5.x 的 package.json 未在 exports 中声明 types，
 * TS 在 node16 解析模式下无法自动找到 dist/src/index.d.ts，
 * 这里按官方组件实现补齐最小可用类型，避免引入 any。</p>
 */
declare module '@wangeditor/editor-for-vue' {
  import type { DefineComponent } from 'vue'
  import type { IDomEditor, IEditorConfig, IToolbarConfig } from '@wangeditor/editor'

  /** 编辑区组件：v-model 绑定 HTML 字符串 */
  export const Editor: DefineComponent<{
    mode?: string
    defaultContent?: unknown[]
    defaultHtml?: string
    defaultConfig?: Partial<IEditorConfig>
    modelValue?: string
    onOnCreated?: (editor: IDomEditor) => void
    onOnChange?: (editor: IDomEditor) => void
  }>

  /** 工具栏组件：需传入编辑器实例 */
  export const Toolbar: DefineComponent<{
    editor?: IDomEditor
    mode?: string
    defaultConfig?: Partial<IToolbarConfig>
  }>
}
