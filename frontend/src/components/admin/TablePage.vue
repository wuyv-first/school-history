<script setup lang="ts">
/**
 * 后台列表页通用容器：搜索区 + 操作区 + 表格区 + 分页区。
 *
 * <p>统一「搜索 + 表格 + 分页」结构，页面只提供插槽内容：
 * search（搜索表单）、actions（新增等操作）、default（表格主体）。</p>
 */
const props = defineProps<{
  /** 加载中 */
  loading: boolean
  /** 总条数 */
  total: number
  /** 当前页码 */
  pageNum: number
  /** 每页条数 */
  pageSize: number
}>()

const emit = defineEmits<{
  /** 页码 / 每页条数变化 */
  'page-change': [pageNum: number, pageSize: number]
}>()

/**
 * 页码变化。
 *
 * @param page 新页码
 */
function handleCurrentChange(page: number): void {
  emit('page-change', page, props.pageSize)
}

/**
 * 每页条数变化：回到第一页，避免页码越界。
 *
 * @param size 新每页条数
 */
function handleSizeChange(size: number): void {
  emit('page-change', 1, size)
}
</script>

<template>
  <section class="table-page">
    <header class="table-page__search">
      <slot name="search" />
    </header>

    <div class="table-page__toolbar">
      <div class="table-page__actions">
        <slot name="actions" />
      </div>
      <span class="table-page__total">共 {{ total }} 条</span>
    </div>

    <div v-loading="loading" class="table-page__body">
      <slot />
    </div>

    <footer class="table-page__footer">
      <el-pagination
        :current-page="pageNum"
        :page-size="pageSize"
        :page-sizes="[10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="handleCurrentChange"
        @size-change="handleSizeChange"
      />
    </footer>
  </section>
</template>

<style scoped>
.table-page {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 20px;
  background: #fff;
  border-radius: 10px;
}

.table-page__search {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.table-page__toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.table-page__actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.table-page__total {
  color: var(--color-text-secondary);
  font-size: 13px;
}

.table-page__body {
  min-height: 200px;
}

.table-page__footer {
  display: flex;
  justify-content: flex-end;
}
</style>
