import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { ElMessage } from 'element-plus'
import type { CategoryItem } from '@/types/content'

/**
 * 后台栏目管理页测试：列表渲染、空数据、弹窗表单校验与提交、搜索重置。
 *
 * <p>接口与二次确认框使用替身，只验证页面自身的渲染与交互逻辑。</p>
 */
const { getCategoryListApiMock, createCategoryApiMock, updateCategoryApiMock, deleteCategoryApiMock, confirmMock } =
  vi.hoisted(() => ({
    getCategoryListApiMock: vi.fn(),
    createCategoryApiMock: vi.fn(),
    updateCategoryApiMock: vi.fn(),
    deleteCategoryApiMock: vi.fn(),
    confirmMock: vi.fn()
  }))

vi.mock('@/api/admin/content', () => ({
  getCategoryListApi: getCategoryListApiMock,
  createCategoryApi: createCategoryApiMock,
  updateCategoryApi: updateCategoryApiMock,
  deleteCategoryApi: deleteCategoryApiMock
}))

vi.mock('@/utils/confirm', () => ({
  confirmAction: confirmMock
}))

import CategoryList from '@/views/admin/content/CategoryList.vue'

/** 两个栏目，用于校验渲染与分页 */
const categories: CategoryItem[] = [
  { id: '1', name: '校史沿革', description: '学校发展历程', sort: 1, status: 1, articleCount: 3 },
  { id: '2', name: '校园风光', description: null, sort: 2, status: 0, articleCount: null }
]

/** 等待表单校验 / 接口回调完成（el-form-item 错误态有 100ms 防抖） */
async function settle(): Promise<void> {
  await flushPromises()
  await new Promise((resolve) => {
    setTimeout(resolve, 150)
  })
  await flushPromises()
}

/**
 * 在挂载结果与弹窗中查找指定文案的按钮。
 *
 * @param text 按钮文案
 */
function findButton(text: string): HTMLButtonElement | undefined {
  return Array.from(document.body.querySelectorAll('button')).find((button) =>
    button.textContent?.includes(text)
  ) as HTMLButtonElement | undefined
}

describe('views/admin/content/CategoryList', () => {
  const mountedWrappers: Array<{ unmount: () => void }> = []

  /**
   * 挂载页面并登记，便于用例结束后统一卸载（弹窗会 teleport 到 body）。
   */
  function mountPage() {
    const wrapper = mount(CategoryList, { attachTo: document.body })
    mountedWrappers.push(wrapper)
    return wrapper
  }

  beforeEach(() => {
    localStorage.clear()
    getCategoryListApiMock.mockReset()
    createCategoryApiMock.mockReset()
    updateCategoryApiMock.mockReset()
    deleteCategoryApiMock.mockReset()
    confirmMock.mockReset()
    getCategoryListApiMock.mockResolvedValue(categories)
  })

  afterEach(() => {
    mountedWrappers.splice(0).forEach((wrapper) => {
      wrapper.unmount()
    })
    document.body.innerHTML = ''
  })

  it('挂载后加载并渲染栏目列表', async () => {
    const wrapper = mountPage()
    await settle()

    expect(getCategoryListApiMock).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('校史沿革')
    expect(wrapper.text()).toContain('校园风光')
    expect(wrapper.text()).toContain('共 2 条')
  })

  it('空数据时展示空态', async () => {
    getCategoryListApiMock.mockResolvedValue([])
    const wrapper = mountPage()
    await settle()

    expect(wrapper.text()).toContain('暂无栏目数据')
  })

  it('查询与重置按钮按关键字重新请求', async () => {
    const wrapper = mountPage()
    await settle()

    await wrapper.find('input').setValue(' 校史 ')
    const searchButton = wrapper.findAll('button').find((button) => button.text() === '查询')
    await searchButton?.trigger('click')
    await settle()
    expect(getCategoryListApiMock).toHaveBeenLastCalledWith({ keyword: '校史' })

    const resetButton = wrapper.findAll('button').find((button) => button.text() === '重置')
    await resetButton?.trigger('click')
    await settle()
    expect(getCategoryListApiMock).toHaveBeenLastCalledWith(undefined)
  })

  it('新增弹窗空提交时校验失败，不调用新增接口', async () => {
    const wrapper = mountPage()
    await settle()

    const createButton = wrapper.findAll('button').find((button) => button.text() === '新增栏目')
    await createButton?.trigger('click')
    await settle()
    expect(document.body.textContent).toContain('新增栏目')

    findButton('保存')?.click()
    await settle()

    expect(document.body.textContent).toContain('请输入栏目名称')
    expect(createCategoryApiMock).not.toHaveBeenCalled()
  })

  it('填写栏目名称后保存成功并刷新列表', async () => {
    const createCategoryApiMockResolved = createCategoryApiMock.mockResolvedValue('10')
    const successSpy = vi.spyOn(ElMessage, 'success').mockReturnValue({ close: () => undefined } as never)
    const wrapper = mountPage()
    await settle()

    const createButton = wrapper.findAll('button').find((button) => button.text() === '新增栏目')
    await createButton?.trigger('click')
    await settle()

    const nameInput = document.body.querySelector('.el-dialog input') as HTMLInputElement
    nameInput.value = '校史沿革'
    nameInput.dispatchEvent(new Event('input'))
    await settle()

    findButton('保存')?.click()
    await settle()

    expect(createCategoryApiMockResolved).toHaveBeenCalledWith(
      expect.objectContaining({ name: '校史沿革', sort: 0, status: 1 })
    )
    expect(successSpy).toHaveBeenCalledWith('新增成功')
    // 提交成功后关闭弹窗并重新拉取列表
    expect(getCategoryListApiMock).toHaveBeenCalledTimes(2)
  })

  it('编辑弹窗回填数据后提交走更新接口', async () => {
    updateCategoryApiMock.mockResolvedValue(undefined)
    const wrapper = mountPage()
    await settle()

    const editButton = wrapper.findAll('button').find((button) => button.text() === '编辑')
    await editButton?.trigger('click')
    await settle()
    expect(document.body.textContent).toContain('编辑栏目')

    findButton('保存')?.click()
    await settle()

    expect(updateCategoryApiMock).toHaveBeenCalledWith(
      '1',
      expect.objectContaining({ name: '校史沿革', sort: 1, status: 1 })
    )
  })

  it('删除需二次确认，取消时不调用删除接口', async () => {
    confirmMock.mockResolvedValue(false)
    const wrapper = mountPage()
    await settle()

    const deleteButton = wrapper.findAll('button').find((button) => button.text() === '删除')
    await deleteButton?.trigger('click')
    await settle()

    expect(confirmMock).toHaveBeenCalled()
    expect(deleteCategoryApiMock).not.toHaveBeenCalled()
  })

  it('确认后删除并刷新列表', async () => {
    confirmMock.mockResolvedValue(true)
    deleteCategoryApiMock.mockResolvedValue(undefined)
    const wrapper = mountPage()
    await settle()

    const deleteButton = wrapper.findAll('button').find((button) => button.text() === '删除')
    await deleteButton?.trigger('click')
    await settle()

    expect(deleteCategoryApiMock).toHaveBeenCalledWith('1')
    expect(getCategoryListApiMock).toHaveBeenCalledTimes(2)
  })
})
