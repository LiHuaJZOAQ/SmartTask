<template>
  <div class="tasks-page">
    <nav class="top-nav">
      <div class="top-nav-brand">SmartTask</div>
      <div class="top-nav-links">
        <router-link to="/">仪表盘</router-link>
        <router-link to="/tasks" class="active">任务</router-link>
        <router-link to="/timeblocks">时间块</router-link>
        <router-link to="/week">周视图</router-link>
        <router-link to="/month">月视图</router-link>
      </div>
      <div class="top-nav-user">
        <span>{{ authStore.user?.username }}</span>
        <button @click="handleLogout" class="btn btn-secondary">退出登录</button>
      </div>
    </nav>

    <main class="tasks-content">
      <div class="tasks-header">
        <h1>任务</h1>
        <button class="btn btn-primary" @click="openCreateForm">+ 新建任务</button>
      </div>

      <div v-if="loading" class="loading">加载中...</div>

      <div v-if="!loading && !tasks.length" class="empty-state">
        <p>暂无任务，创建您的第一个任务开始使用。</p>
      </div>

      <div v-for="task in tasks" :key="task.id" class="task-card" :class="{ expanded: expandedTaskId === task.id }">
        <div class="task-card-header" @click="toggleTask(task.id)">
          <div class="task-card-title-row">
            <h3>{{ task.title }}</h3>
            <span :class="['status-chip', task.status]">{{ task.status }}</span>
          </div>
          <div class="task-card-meta">
            <span>优先级：{{ task.priority }}</span>
            <span>{{ task.estimatedDuration }}min</span>
            <span v-if="task.subTasks">{{ task.subTasks.length }} 个子任务</span>
          </div>
        </div>

        <div v-if="expandedTaskId === task.id" class="task-card-body">
          <p v-if="task.description" class="task-description">{{ task.description }}</p>

          <div class="sub-tasks-section">
            <h4>子任务</h4>
            <div v-for="st in task.subTasks" :key="st.id" class="subtask-row">
              <div class="subtask-info">
                <span :class="['status-chip', st.status]">{{ st.status }}</span>
                <span class="subtask-title">{{ st.title }}</span>
                <span class="subtask-duration">{{ st.estimatedDuration }}min</span>
                <span v-if="st.prerequisiteSubTaskIds?.length" class="subtask-deps">
                  依赖：{{ getPrereqNames(st.prerequisiteSubTaskIds, task.subTasks) }}
                </span>
              </div>
              <div class="subtask-actions">
                <button
                  v-if="st.status !== 'completed'"
                  class="btn btn-sm btn-primary"
                  @click="handleComplete(task.id, st.id)"
                >完成</button>
                <button
                  v-if="st.status === 'completed'"
                  class="btn btn-sm btn-secondary"
                  @click="handleIncomplete(task.id, st.id)"
                >撤销</button>
              </div>
            </div>
          </div>

          <div class="task-card-actions">
            <button class="btn btn-sm btn-secondary" @click="openEditForm(task)">编辑</button>
            <button class="btn btn-sm btn-secondary btn-danger" @click="handleDelete(task)">删除</button>
          </div>
        </div>
      </div>

      <div v-if="showForm" class="form-overlay" @click.self="closeForm">
        <div class="form-modal">
          <h2>{{ editingTask ? '编辑任务' : '新建任务' }}</h2>

          <div class="form-group">
            <label>标题</label>
            <input v-model="form.title" class="text-input" maxlength="200" />
          </div>

          <div class="form-group">
            <label>描述</label>
            <textarea v-model="form.description" class="text-input" rows="3" maxlength="2000"></textarea>
          </div>

          <div class="form-row">
            <div class="form-group">
              <label>时长（分钟）</label>
              <input v-model.number="form.estimatedDuration" type="number" class="text-input" min="1" max="1140" />
            </div>
            <div class="form-group">
              <label>优先级（1-5）</label>
              <input v-model.number="form.priority" type="number" class="text-input" min="1" max="5" />
            </div>
          </div>

          <div class="form-section">
            <div class="form-section-header">
            <h4>子任务</h4>
              <button class="btn btn-sm btn-secondary" @click="addSubTask">+ 添加</button>
            </div>
            <div v-for="(st, i) in form.subTasks" :key="st.tempId" class="subtask-form-row">
              <input v-model="st.title" class="text-input" placeholder="标题" />
              <input v-model.number="st.estimatedDuration" type="number" class="text-input duration-input" placeholder="分钟" min="1" />
              <input v-model.number="st.priority" type="number" class="text-input priority-input" placeholder="P" min="1" max="5" />
              <button class="btn btn-sm btn-danger-icon" @click="removeSubTask(i)">&times;</button>
            </div>
          </div>

          <div class="form-section">
            <div class="form-section-header">
              <h4>依赖关系</h4>
              <button class="btn btn-sm btn-secondary" @click="addDependency">+ 添加</button>
            </div>
            <div v-for="(dep, i) in form.dependencies" :key="i" class="dep-form-row">
              <select v-model="dep.subTaskTempId" class="text-input">
                <option value="">选择子任务...</option>
                <option v-for="st in form.subTasks" :key="st.tempId" :value="st.tempId">{{ st.title }}</option>
              </select>
              <span class="dep-arrow">依赖于</span>
              <select v-model="dep.prereqSubTaskTempId" class="text-input">
                <option value="">选择前置条件...</option>
                <option v-for="st in form.subTasks" :key="st.tempId" :value="st.tempId" :disabled="st.tempId === dep.subTaskTempId">{{ st.title }}</option>
              </select>
              <button class="btn btn-sm btn-danger-icon" @click="form.dependencies.splice(i, 1)">&times;</button>
            </div>
          </div>

          <div v-if="formError" class="error-message">{{ formError }}</div>

          <div class="form-actions">
            <button class="btn btn-secondary" @click="closeForm">取消</button>
            <button class="btn btn-primary" @click="saveTask" :disabled="saving">
              {{ saving ? '保存中...' : editingTask ? '更新任务' : '创建任务' }}
            </button>
          </div>
        </div>
      </div>

      <DependencyDialog
        v-model="showDependencyDialog"
        :affected="affectedDependents"
        :deleted-title="deletingTaskTitle"
        @resolve="onDeleteResolve"
      />
    </main>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/authStore'
import { useTaskStore } from '@/stores/taskStore'
import { useNotificationStore } from '@/stores/notificationStore'
import DependencyDialog from '@/components/DependencyDialog.vue'

const router = useRouter()
const authStore = useAuthStore()
const taskStore = useTaskStore()
const notificationStore = useNotificationStore()

const tasks = computed(() => taskStore.tasks)
const loading = ref(false)
const expandedTaskId = ref(null)
const showForm = ref(false)
const editingTask = ref(null)
const saving = ref(false)
const formError = ref('')

const showDependencyDialog = ref(false)
const affectedDependents = ref([])
const deletingTaskTitle = ref('')
const pendingDeleteTask = ref(null)

const form = reactive({
  title: '',
  description: '',
  estimatedDuration: 60,
  priority: 3,
  subTasks: [],
  dependencies: []
})

onMounted(async () => {
  loading.value = true
  try {
    await taskStore.fetchTasks()
  } catch {
    router.push('/login')
  } finally {
    loading.value = false
  }
})

function toggleTask(id) {
  expandedTaskId.value = expandedTaskId.value === id ? null : id
}

function generateTempId() {
  return 'tmp_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8)
}

function addSubTask() {
  form.subTasks.push({
    title: '',
    estimatedDuration: 30,
    priority: form.priority,
    tempId: generateTempId()
  })
}

function removeSubTask(index) {
  const removed = form.subTasks[index]
  form.subTasks.splice(index, 1)
  form.dependencies = form.dependencies.filter(
    d => d.subTaskTempId !== removed.tempId && d.prereqSubTaskTempId !== removed.tempId
  )
}

function addDependency() {
  if (form.subTasks.length < 2) return
  form.dependencies.push({
    subTaskTempId: '',
    prereqSubTaskTempId: ''
  })
}

function openCreateForm() {
  editingTask.value = null
  form.title = ''
  form.description = ''
  form.estimatedDuration = 60
  form.priority = 3
  form.subTasks = []
  form.dependencies = []
  formError.value = ''
  addSubTask()
  showForm.value = true
}

function openEditForm(task) {
  editingTask.value = task
  form.title = task.title
  form.description = task.description || ''
  form.estimatedDuration = task.estimatedDuration
  form.priority = task.priority
  form.subTasks = (task.subTasks || []).map(st => ({
    id: st.id,
    title: st.title,
    estimatedDuration: st.estimatedDuration,
    priority: st.priority,
    tempId: generateTempId()
  }))
  form.dependencies = []
  formError.value = ''
  showForm.value = true
}

function closeForm() {
  showForm.value = false
  editingTask.value = null
}

async function saveTask() {
  if (!form.title.trim()) {
    formError.value = '请输入标题'
    return
  }
  if (!form.subTasks.length) {
    formError.value = '至少需要一个子任务'
    return
  }
  for (const st of form.subTasks) {
    if (!st.title.trim()) {
      formError.value = '所有子任务都必须有标题'
      return
    }
  }

  saving.value = true
  formError.value = ''

  try {
    const payload = {
      title: form.title,
      description: form.description,
      estimatedDuration: form.estimatedDuration,
      priority: form.priority,
      subTasks: form.subTasks.map(st => ({
        title: st.title,
        estimatedDuration: st.estimatedDuration,
        priority: st.priority || form.priority,
        tempId: st.tempId
      })),
      dependencies: form.dependencies.filter(d => d.subTaskTempId && d.prereqSubTaskTempId).map(d => ({
        subTaskTempId: d.subTaskTempId,
        prereqSubTaskTempId: d.prereqSubTaskTempId
      }))
    }

    if (editingTask.value) {
      await taskStore.updateTask(editingTask.value.id, payload)
      notificationStore.show('任务更新成功', 'success')
    } else {
      await taskStore.createTask(payload)
      notificationStore.show('任务创建成功', 'success')
    }
    closeForm()
  } catch (err) {
    formError.value = err.response?.data?.message || '保存任务失败'
  } finally {
    saving.value = false
  }
}

function handleDelete(task) {
  const deps = task.subTasks?.filter(st => st.dependentSubTaskIds?.length)
  if (deps?.length) {
    affectedDependents.value = deps.map(st => ({
      id: st.id,
      title: st.title,
      parentTaskTitle: task.title,
      currentPrereqIds: st.prerequisiteSubTaskIds || [],
      availablePrereqCandidates: (task.subTasks || [])
        .filter(s => s.id !== st.id)
        .map(s => ({ id: s.id, title: s.title }))
    }))
    deletingTaskTitle.value = task.title
    pendingDeleteTask.value = task
    showDependencyDialog.value = true
  } else {
    confirmDelete(task)
  }
}

async function onDeleteResolve(resolution) {
  if (resolution.strategy === 'cancel') {
    pendingDeleteTask.value = null
    return
  }
  if (pendingDeleteTask.value) {
    await confirmDelete(pendingDeleteTask.value, resolution)
    pendingDeleteTask.value = null
  }
}

async function confirmDelete(task, options) {
  try {
    await taskStore.deleteTask(task.id)
    notificationStore.show('任务删除成功', 'success')
    expandedTaskId.value = null
  } catch (err) {
    notificationStore.show(err.response?.data?.message || '删除任务失败', 'error')
  }
}

async function handleComplete(taskId, subTaskId) {
  try {
    await taskStore.markSubTaskCompleted(taskId, subTaskId)
    notificationStore.show('子任务已完成', 'success')
  } catch (err) {
    notificationStore.show(err.response?.data?.message || '子任务完成失败', 'error')
  }
}

async function handleIncomplete(taskId, subTaskId) {
  try {
    await taskStore.markSubTaskIncomplete(taskId, subTaskId)
    notificationStore.show('子任务已恢复为待处理', 'info')
  } catch (err) {
    notificationStore.show(err.response?.data?.message || '子任务恢复失败', 'error')
  }
}

function getPrereqNames(ids, subTasks) {
  return ids.map(id => {
    const st = subTasks.find(s => s.id === id)
    return st ? st.title : id
  }).join(', ')
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

<style scoped>
.tasks-page {
  min-height: 100vh;
  background: var(--color-canvas);
}

.top-nav-links a.active {
  color: var(--color-primary);
}

.tasks-content {
  max-width: 900px;
  margin: 0 auto;
  padding: var(--spacing-xl);
}

.tasks-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-lg);
}

.tasks-header h1 {
  font-size: 32px;
}

.loading {
  text-align: center;
  padding: var(--spacing-xxl);
  color: var(--color-muted);
}

.empty-state {
  text-align: center;
  padding: var(--spacing-xxl);
  color: var(--color-muted);
}

.task-card {
  background: var(--color-surface-card);
  border-radius: var(--rounded-lg);
  margin-bottom: var(--spacing-sm);
  overflow: hidden;
}

.task-card-header {
  padding: var(--spacing-md);
  cursor: pointer;
  transition: background 0.2s;
}

.task-card-header:hover {
  background: rgba(0,0,0,0.02);
}

.task-card-title-row {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  margin-bottom: var(--spacing-xs);
}

.task-card-title-row h3 {
  font-size: 18px;
  flex: 1;
}

.task-card-meta {
  display: flex;
  gap: var(--spacing-md);
  font-size: 13px;
  color: var(--color-muted);
}

.task-card-body {
  padding: 0 var(--spacing-md) var(--spacing-md);
}

.task-description {
  color: var(--color-body);
  font-size: 14px;
  margin-bottom: var(--spacing-md);
  padding: var(--spacing-sm);
  background: var(--color-canvas);
  border-radius: var(--rounded-sm);
}

.sub-tasks-section h4 {
  font-size: 14px;
  margin-bottom: var(--spacing-xs);
  color: var(--color-muted);
}

.subtask-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--spacing-xs) var(--spacing-sm);
  background: var(--color-canvas);
  border-radius: var(--rounded-sm);
  margin-bottom: 2px;
}

.subtask-info {
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
  flex: 1;
  font-size: 14px;
}

.subtask-duration {
  color: var(--color-muted);
  font-size: 12px;
}

.subtask-deps {
  color: var(--color-muted);
  font-size: 11px;
}

.subtask-actions {
  display: flex;
  gap: 4px;
}

.btn-sm {
  height: 30px;
  padding: 0 var(--spacing-sm);
  font-size: 12px;
}

.btn-danger {
  color: var(--color-error);
}

.btn-danger:hover {
  background: rgba(198, 69, 69, 0.1);
}

.btn-danger-icon {
  background: none;
  border: none;
  color: var(--color-error);
  font-size: 18px;
  cursor: pointer;
  padding: 0 4px;
}

.task-card-actions {
  display: flex;
  gap: var(--spacing-xs);
  margin-top: var(--spacing-md);
  padding-top: var(--spacing-sm);
  border-top: 1px solid var(--color-hairline);
}

.form-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0,0,0,0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9997;
  padding: var(--spacing-lg);
}

.form-modal {
  background: var(--color-canvas);
  border-radius: var(--rounded-xl);
  padding: var(--spacing-xl);
  width: 100%;
  max-width: 650px;
  max-height: 85vh;
  overflow-y: auto;
  box-shadow: var(--shadow-lg);
}

.form-modal h2 {
  font-size: 24px;
  margin-bottom: var(--spacing-lg);
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: var(--spacing-sm);
}

.form-group label {
  font-size: 13px;
  font-weight: 500;
  color: var(--color-body);
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--spacing-sm);
}

.form-section {
  margin-top: var(--spacing-md);
}

.form-section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-xs);
}

.form-section-header h4 {
  font-size: 15px;
}

.subtask-form-row {
  display: flex;
  gap: var(--spacing-xs);
  margin-bottom: var(--spacing-xs);
  align-items: center;
}

.subtask-form-row .text-input {
  height: 34px;
  font-size: 13px;
}

.duration-input {
  width: 70px;
}

.priority-input {
  width: 50px;
}

.dep-form-row {
  display: flex;
  gap: var(--spacing-xs);
  align-items: center;
  margin-bottom: var(--spacing-xs);
}

.dep-form-row .text-input {
  height: 34px;
  font-size: 13px;
}

.dep-arrow {
  font-size: 12px;
  color: var(--color-muted);
  white-space: nowrap;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--spacing-sm);
  margin-top: var(--spacing-lg);
}

.error-message {
  color: var(--color-error);
  font-size: 14px;
  padding: var(--spacing-xs);
  background: rgba(198,69,69,0.1);
  border-radius: var(--rounded-sm);
  margin-top: var(--spacing-sm);
}

textarea.text-input {
  resize: vertical;
  min-height: 60px;
}
</style>
