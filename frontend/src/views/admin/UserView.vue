<template>
  <div class="user-container">
    <div class="table-card glass-card">
      <div class="card-header">
        <el-form :inline="true" :model="filterForm">
          <el-form-item label="关键词">
            <el-input v-model="filterForm.keyword" placeholder="用户名/姓名" clearable size="small" />
          </el-form-item>
          <el-form-item label="角色">
            <el-select v-model="filterForm.role" placeholder="全部" clearable size="small">
              <el-option label="普通用户" value="USER" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="small" @click="fetchData">查询</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-table :data="userList" v-loading="loading" stripe>
        <el-table-column prop="userId" label="ID" width="60" />
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="realName" label="姓名" />
        <el-table-column prop="phone" label="手机号" />
        <el-table-column prop="email" label="邮箱" />
        <el-table-column label="角色" width="90">
          <template #default="{ row }">
            <span class="role-badge" :class="row.role === 'ADMIN' ? 'admin' : 'user'">
              {{ row.role === 'ADMIN' ? '管理员' : '用户' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="70">
          <template #default="{ row }">
            <el-switch v-model="row.status" :active-value="1" :inactive-value="0" @change="handleStatusChange(row)" />
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginTime" label="最后登录" width="160" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button type="warning" link size="small" @click="handleResetPassword(row.userId)">重置密码</el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row.userId)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="pagination.total"
          layout="total, prev, pager, next"
          @current-change="fetchData"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { getUserList, updateUserStatus, resetUserPassword, deleteUser } from '@/api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UserInfo } from '@/types'

const loading = ref(false)
const userList = ref<UserInfo[]>([])

const filterForm = reactive({ keyword: '', role: '' })
const pagination = reactive({ page: 1, size: 10, total: 0 })

const fetchData = async () => {
  loading.value = true
  try {
    const { data } = await getUserList({ pageNum: pagination.page, pageSize: pagination.size, ...filterForm })
    userList.value = data.records
    pagination.total = data.total
  } catch { /* handled */ } finally { loading.value = false }
}

const handleStatusChange = async (row: UserInfo) => {
  try {
    await updateUserStatus(row.userId, row.status)
    ElMessage.success('状态修改成功')
  } catch { row.status = row.status === 1 ? 0 : 1 }
}

const handleResetPassword = async (userId: number) => {
  try {
    await ElMessageBox.confirm('确定要重置该用户的密码吗？', '确认重置', { type: 'warning' })
    const { data } = await resetUserPassword(userId)
    ElMessage.success(`重置成功，新密码: ${data.newPassword}`)
  } catch { /* cancelled */ }
}

const handleDelete = async (userId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除该用户吗？', '确认删除', { type: 'warning' })
    await deleteUser(userId)
    ElMessage.success('删除成功')
    fetchData()
  } catch { /* cancelled */ }
}

onMounted(() => fetchData())
</script>

<style scoped lang="scss">
.table-card {
  padding: 16px;
}

.card-header {
  margin-bottom: 16px;
}

.role-badge {
  font-size: 11px;
  padding: 3px 10px;
  border-radius: 20px;
  font-weight: 500;

  &.admin { background: rgba(59, 130, 246, 0.1); color: var(--accent-primary); }
  &.user { background: rgba(148, 163, 184, 0.12); color: var(--text-secondary); }
}

.pagination {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
