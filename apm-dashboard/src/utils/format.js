/**
 * 格式化日期时间为中文格式
 * @param {string|Date} val - 日期值
 * @returns {string} 格式化后的字符串，无效值返回 '-'
 */
export function formatTime(val) {
  if (!val) return '-'
  return new Date(val).toLocaleString('zh-CN', {
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', second: '2-digit'
  })
}
