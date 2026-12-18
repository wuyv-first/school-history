import { describe, expect, it, vi } from 'vitest'
import { defineComponent, h, onMounted } from 'vue'
import { mount } from '@vue/test-utils'
import type { IDomEditor } from '@wangeditor/editor'

/**
 * 富文本编辑器封装测试。
 *
 * <p>wangEditor 依赖真实 DOM 编辑器内核，单元测试中把 Editor / Toolbar 替换为轻量替身，
 * 只验证封装层的行为：v-model 双向同步、创建回调、外部重置、卸载销毁。</p>
 */
const { editorMock } = vi.hoisted(() => ({
  editorMock: {
    html: '<p>新内容</p>',
    destroy: vi.fn(),
    getHtml: () => '<p>新内容</p>'
  }
}))

vi.mock('@wangeditor/editor-for-vue', () => ({
  Toolbar: defineComponent({
    name: 'MockToolbar',
    props: { editor: { type: Object, default: undefined }, defaultConfig: { type: Object, default: undefined }, mode: String },
    setup() {
      return () => h('div', { class: 'mock-toolbar' })
    }
  }),
  Editor: defineComponent({
    name: 'MockEditor',
    props: {
      modelValue: { type: String, default: '' },
      defaultConfig: { type: Object, default: undefined },
      mode: String
    },
    emits: ['update:modelValue', 'on-created', 'on-change'],
    setup(props, { emit }) {
      onMounted(() => {
        emit('on-created', editorMock as unknown as IDomEditor)
      })
      return () =>
        h(
          'div',
          {
            class: 'mock-editor',
            'data-html': props.modelValue,
            onClick: () => emit('on-change', editorMock as unknown as IDomEditor)
          },
          props.modelValue
        )
    }
  })
}))

import RichEditor from '@/components/admin/RichEditor.vue'

describe('RichEditor', () => {
  it('渲染工具栏与编辑区，并按 height 设置编辑区高度', () => {
    const wrapper = mount(RichEditor, { props: { modelValue: '<p>旧内容</p>', height: 240 } })

    expect(wrapper.find('.mock-toolbar').exists()).toBe(true)
    const editor = wrapper.find('.mock-editor')
    expect(editor.exists()).toBe(true)
    expect(editor.text()).toBe('<p>旧内容</p>')
    expect(wrapper.find('.rich-editor__body').attributes('style')).toContain('height: 240px')
  })

  it('未传 height 时使用默认 360px', () => {
    const wrapper = mount(RichEditor, { props: { modelValue: '' } })

    expect(wrapper.find('.rich-editor__body').attributes('style')).toContain('height: 360px')
  })

  it('编辑器内容变化时向上同步 HTML', async () => {
    const wrapper = mount(RichEditor, { props: { modelValue: '' } })

    await wrapper.find('.mock-editor').trigger('click')

    expect(wrapper.emitted('update:modelValue')).toEqual([['<p>新内容</p>']])
  })

  it('外部重置内容时同步到编辑器', async () => {
    const wrapper = mount(RichEditor, { props: { modelValue: '<p>旧内容</p>' } })

    await wrapper.setProps({ modelValue: '<p>重置内容</p>' })

    expect(wrapper.find('.mock-editor').text()).toBe('<p>重置内容</p>')
  })

  it('卸载时销毁编辑器实例，避免内存泄漏', () => {
    const wrapper = mount(RichEditor, { props: { modelValue: '' } })

    wrapper.unmount()

    expect(editorMock.destroy).toHaveBeenCalledTimes(1)
  })
})
