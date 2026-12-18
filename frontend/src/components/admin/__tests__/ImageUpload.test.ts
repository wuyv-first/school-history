import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { ElMessage } from 'element-plus'
import type { UploadRawFile, UploadRequestOptions } from 'element-plus'

/**
 * 单图上传组件测试：预览、双向绑定、上传前校验、上传成功回填。
 */
const { uploadImageApiMock } = vi.hoisted(() => ({ uploadImageApiMock: vi.fn() }))

vi.mock('@/api/admin/content', () => ({
  uploadImageApi: uploadImageApiMock
}))

import ImageUpload from '@/components/admin/ImageUpload.vue'

/** 构造上传文件对象，只关心类型与大小两个字段 */
function buildFile(type: string, size: number): UploadRawFile {
  return { type, size } as UploadRawFile
}

describe('ImageUpload', () => {
  beforeEach(() => {
    uploadImageApiMock.mockReset()
  })

  it('无图时展示占位文案', () => {
    const wrapper = mount(ImageUpload, { props: { modelValue: '' } })

    expect(wrapper.find('.image-upload__placeholder').text()).toBe('暂无图片')
    expect(wrapper.findComponent({ name: 'ElImage' }).exists()).toBe(false)
  })

  it('有图时展示预览、移除按钮与提示文案', () => {
    const wrapper = mount(ImageUpload, { props: { modelValue: 'http://img/1.png', height: 120, tip: '建议 750×420' } })

    expect(wrapper.findComponent({ name: 'ElImage' }).exists()).toBe(true)
    expect(wrapper.text()).toContain('建议 750×420')
    expect(wrapper.find('.image-upload__preview').attributes('style')).toContain('height: 120px')
  })

  it('点击移除按钮清空图片地址', async () => {
    const wrapper = mount(ImageUpload, { props: { modelValue: 'http://img/1.png' } })

    const removeButton = wrapper.findAll('button').find((item) => item.text().includes('移除'))
    await removeButton?.trigger('click')

    expect(wrapper.emitted('update:modelValue')).toEqual([['']])
  })

  it('手动填写图片地址时向上同步', async () => {
    const wrapper = mount(ImageUpload, { props: { modelValue: '' } })

    // el-upload 内部有一个 file 类型 input（不可编程赋值），这里定位手动填写地址的文本框
    await wrapper.find('input[type="text"]').setValue('http://img/manual.png')

    expect(wrapper.emitted('update:modelValue')?.at(-1)).toEqual(['http://img/manual.png'])
  })

  it('上传前校验：仅允许图片且不超过 5MB', () => {
    const wrapper = mount(ImageUpload, { props: { modelValue: '' } })
    const warningSpy = vi.spyOn(ElMessage, 'warning').mockReturnValue({ close: () => undefined } as never)
    const beforeUpload = wrapper.findComponent({ name: 'ElUpload' }).props('beforeUpload') as (
      file: UploadRawFile
    ) => boolean

    expect(beforeUpload(buildFile('image/png', 1024))).toBe(true)
    expect(beforeUpload(buildFile('text/plain', 1024))).toBe(false)
    expect(beforeUpload(buildFile('image/png', 6 * 1024 * 1024))).toBe(false)
    expect(warningSpy).toHaveBeenNthCalledWith(1, '只能上传图片文件')
    expect(warningSpy).toHaveBeenNthCalledWith(2, '图片大小不能超过 5MB')
  })

  it('上传成功回填后端返回的地址', async () => {
    uploadImageApiMock.mockResolvedValue({ url: 'http://img/uploaded.png' })
    const successSpy = vi.spyOn(ElMessage, 'success').mockReturnValue({ close: () => undefined } as never)
    const wrapper = mount(ImageUpload, { props: { modelValue: '' } })
    const httpRequest = wrapper.findComponent({ name: 'ElUpload' }).props('httpRequest') as (
      options: UploadRequestOptions
    ) => Promise<void>

    await httpRequest({ file: buildFile('image/png', 1024) } as UploadRequestOptions)
    await flushPromises()

    expect(uploadImageApiMock).toHaveBeenCalledTimes(1)
    expect(wrapper.emitted('update:modelValue')).toEqual([['http://img/uploaded.png']])
    expect(successSpy).toHaveBeenCalledWith('图片上传成功')
  })

  it('上传失败不修改图片地址（错误提示交给拦截器）', async () => {
    uploadImageApiMock.mockRejectedValue(new Error('对象存储未配置'))
    const wrapper = mount(ImageUpload, { props: { modelValue: '' } })
    const httpRequest = wrapper.findComponent({ name: 'ElUpload' }).props('httpRequest') as (
      options: UploadRequestOptions
    ) => Promise<void>

    await httpRequest({ file: buildFile('image/png', 1024) } as UploadRequestOptions)

    expect(wrapper.emitted('update:modelValue')).toBeUndefined()
  })
})
