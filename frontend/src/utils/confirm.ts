import { ElMessageBox } from 'element-plus'
import 'element-plus/es/components/message-box/style/css'

/**
 * 二次确认工具。
 *
 * <p>Element Plus 的 MessageBox 为函数式调用，需单独引入样式；
 * 统一封装后各页面只关心「确认结果」，避免重复引入样式与 try/catch。</p>
 */

/**
 * 弹出确认框。
 *
 * @param message 提示文案
 * @param title   标题，默认「操作确认」
 * @returns 用户点击确定为 true，取消或关闭为 false
 */
export async function confirmAction(message: string, title = '操作确认'): Promise<boolean> {
  try {
    await ElMessageBox.confirm(message, title, {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消'
    })
    return true
  } catch {
    return false
  }
}
