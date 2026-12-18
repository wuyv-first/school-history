<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { UploadRawFile, UploadRequestOptions } from 'element-plus'
import { uploadImageApi } from '@/api/admin/content'

/**
 * 单图上传组件。
 *
 * <p>基于 el-upload 自定义上传，复用后台统一上传接口；上传成功后回填对象存储地址。
 * 同时保留「手动填写图片地址」输入框，便于未配置对象存储的环境录入演示图片。</p>
 */
const props = defineProps<{
  /** 图片地址（v-model） */
  modelValue: string
  /** 预览高度（px），默认 100 */
  height?: number
  /** 补充提示文案 */
  tip?: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

/** 上传中标记，用于按钮 loading */
const uploading = ref<boolean>(false)

/** 预览区高度 */
const previewHeight = computed<string>(() => `${props.height ?? 100}px`)

/** 图片地址双向绑定 */
const imageUrl = computed<string>({
  get: () => props.modelValue,
  set: (value: string) => emit('update:modelValue', value)
})

/**
 * 上传前校验：仅图片、且不超过 5MB。
 *
 * @returns 是否允许上传
 */
function beforeUpload(file: UploadRawFile): boolean {
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('只能上传图片文件')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return false
  }
  return true
}

/**
 * 自定义上传：调用后台单图接口，成功后回填地址。
 *
 * @param options el-upload 提供的上传参数
 */
async function handleUpload(options: UploadRequestOptions): Promise<void> {
  uploading.value = true
  try {
    const result = await uploadImageApi(options.file)
    emit('update:modelValue', result.url)
    ElMessage.success('图片上传成功')
  } catch {
    // 失败提示由 Axios 响应拦截器统一处理（如未配置对象存储）
  } finally {
    uploading.value = false
  }
}

/** 清空图片 */
function clearImage(): void {
  emit('update:modelValue', '')
}
</script>

<template>
  <div class="image-upload">
    <div class="image-upload__preview" :style="{ height: previewHeight }">
      <el-image v-if="modelValue" :src="modelValue" fit="cover" class="image-upload__img">
        <template #error>
          <span class="image-upload__placeholder">图片加载失败</span>
        </template>
      </el-image>
      <span v-else class="image-upload__placeholder">暂无图片</span>
    </div>

    <div class="image-upload__ops">
      <el-upload
        :show-file-list="false"
        :before-upload="beforeUpload"
        :http-request="handleUpload"
        accept="image/*"
      >
        <el-button size="small" :loading="uploading">上传图片</el-button>
      </el-upload>
      <el-button v-if="modelValue" size="small" text type="danger" @click="clearImage">移除</el-button>
    </div>

    <el-input v-model="imageUrl" size="small" clearable placeholder="图片地址：上传后自动填充，也可手动填写" />
    <p v-if="tip" class="image-upload__tip">{{ tip }}</p>
  </div>
</template>

<style scoped>
.image-upload {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.image-upload__preview {
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border: 1px dashed var(--color-border);
  border-radius: 6px;
  background: #faf8f5;
}

.image-upload__img {
  width: 100%;
  height: 100%;
}

.image-upload__placeholder {
  color: #9a9a9a;
  font-size: 12px;
}

.image-upload__ops {
  display: flex;
  align-items: center;
  gap: 8px;
}

.image-upload__tip {
  margin: 0;
  color: #9a9a9a;
  font-size: 12px;
}
</style>
