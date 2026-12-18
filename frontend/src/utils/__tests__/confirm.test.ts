import { beforeEach, describe, expect, it, vi } from 'vitest'

/**
 * ElMessageBox 确认框封装测试：只关心「确认 / 取消」到布尔值的映射。
 */
const { confirmMock } = vi.hoisted(() => ({ confirmMock: vi.fn() }))

vi.mock('element-plus', () => ({
  ElMessageBox: { confirm: confirmMock }
}))

import { confirmAction } from '@/utils/confirm'

describe('utils/confirm', () => {
  beforeEach(() => {
    confirmMock.mockReset()
  })

  it('点击确定返回 true，并透传文案与标题', async () => {
    confirmMock.mockResolvedValue('confirm')
    await expect(confirmAction('确定删除吗？', '删除确认')).resolves.toBe(true)
    expect(confirmMock).toHaveBeenCalledWith(
      '确定删除吗？',
      '删除确认',
      expect.objectContaining({ type: 'warning', confirmButtonText: '确定', cancelButtonText: '取消' })
    )
  })

  it('标题缺省为「操作确认」', async () => {
    confirmMock.mockResolvedValue('confirm')
    await confirmAction('确定吗？')
    expect(confirmMock).toHaveBeenCalledWith('确定吗？', '操作确认', expect.any(Object))
  })

  it('取消 / 关闭弹窗返回 false', async () => {
    confirmMock.mockRejectedValue('cancel')
    await expect(confirmAction('确定删除吗？')).resolves.toBe(false)
  })
})
