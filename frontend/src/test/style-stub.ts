/**
 * 测试期样式占位模块。
 *
 * <p>业务源码会按需 import <code>element-plus/es/components/**&#47;style/css</code>，
 * 这些入口再 import 真实 .css 文件；jsdom 不需要样式，若交给 Node 直接解析会报
 * "Unknown file extension .css"。这里统一把它们 alias 到本空模块，等价于 Vitest 的
 * CSS 处理（默认返回空模块），且不必把整个 Element Plus 内联进编译链路。</p>
 */
export {}
