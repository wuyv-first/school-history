<script setup lang="ts">
import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import type { IDomEditor, IEditorConfig, IToolbarConfig } from '@wangeditor/editor'
import '@wangeditor/editor/dist/css/style.css'
import { uploadImageApi } from '@/api/admin/content'

/**
 * 富文本编辑器（wangEditor 5 封装）。
 *
 * <p>用于文章正文：工具栏 + 编辑区，图片菜单改为调用后台统一上传接口，
 * 不再使用默认的 base64 内嵌，避免正文体积膨胀。</p>
 */
const props = defineProps<{
  /** HTML 内容（v-model） */
  modelValue: string
  /** 编辑区高度（px），默认 360 */
  height?: number
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

/** 编辑器实例，必须用 shallowRef，避免 Vue 深度代理导致编辑异常 */
const editorRef = shallowRef<IDomEditor>()

/** 编辑器内部 HTML */
const html = ref<string>(props.modelValue)

/** 编辑器配置：占位文案 + 图片走统一上传接口 */
const editorConfig: Partial<IEditorConfig> = {
  placeholder: '请输入正文内容…',
  MENU_CONF: {
    uploadImage: {
      allowedFileTypes: ['image/*'],
      maxFileSize: 5 * 1024 * 1024,
      customUpload(file: File, insertFn: (url: string, alt?: string, href?: string) => void): void {
        void uploadImageApi(file)
          .then((result) => insertFn(result.url, result.originalName, result.url))
          .catch(() => undefined)
      }
    }
  }
}

/** 工具栏配置：去掉视频与全屏，聚焦图文编辑 */
const toolbarConfig: Partial<IToolbarConfig> = {
  excludeKeys: ['group-video', 'fullScreen']
}

/** 编辑器创建完成后保存实例，供 Toolbar 关联 */
function handleCreated(editor: IDomEditor): void {
  editorRef.value = editor
}

/** 内容变化时同步给父组件 */
function handleChange(editor: IDomEditor): void {
  emit('update:modelValue', editor.getHtml())
}

// 外部重置表单时同步编辑器内容
watch(
  () => props.modelValue,
  (value: string) => {
    if (value !== html.value) {
      html.value = value
    }
  }
)

onBeforeUnmount(() => {
  editorRef.value?.destroy()
  editorRef.value = undefined
})
</script>

<template>
  <div class="rich-editor">
    <Toolbar
      class="rich-editor__toolbar"
      :editor="editorRef"
      :default-config="toolbarConfig"
      mode="default"
    />
    <Editor
      v-model="html"
      class="rich-editor__body"
      :style="{ height: `${height ?? 360}px` }"
      :default-config="editorConfig"
      mode="default"
      @on-created="handleCreated"
      @on-change="handleChange"
    />
  </div>
</template>

<style scoped>
.rich-editor {
  width: 100%;
  border: 1px solid var(--color-border);
  border-radius: 6px;
  overflow: hidden;
}

.rich-editor__toolbar {
  border-bottom: 1px solid var(--color-border);
}

.rich-editor__body {
  overflow-y: auto;
}
</style>
