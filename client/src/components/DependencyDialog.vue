<template>
  <Teleport to="body">
    <div v-if="visible" class="dialog-overlay" @click.self="handleCancel">
      <div class="dialog-modal">
        <div class="dialog-header">
          <h2>Delete "{{ deletedTitle }}"</h2>
          <p class="dialog-subtitle">
            This task/sub-task is a prerequisite for {{ dependentCount }} dependent sub-task{{ dependentCount > 1 ? 's' : '' }}.
            Choose how to handle them.
          </p>
        </div>

        <div v-if="stage === 'strategy'" class="dialog-body">
          <div class="strategy-option" :class="{ selected: strategy === 'reassign' }" @click="strategy = 'reassign'">
            <div class="option-radio">
              <div class="radio-circle" :class="{ checked: strategy === 'reassign' }"></div>
            </div>
            <div class="option-content">
              <h3>Reassign prerequisites (Recommended)</h3>
              <p>Select new prerequisite sub-tasks for each affected dependent.</p>
            </div>
          </div>

          <div class="strategy-option" :class="{ selected: strategy === 'remove-prereq' }" @click="strategy = 'remove-prereq'">
            <div class="option-radio">
              <div class="radio-circle" :class="{ checked: strategy === 'remove-prereq' }"></div>
            </div>
            <div class="option-content">
              <h3>Remove as prerequisite</h3>
              <p>Remove this sub-task as a prerequisite for all dependents. Dependents with no other prerequisites will become ready.</p>
            </div>
          </div>

          <div class="strategy-option" :class="{ selected: strategy === 'cancel' }" @click="strategy = 'cancel'">
            <div class="option-radio">
              <div class="radio-circle" :class="{ checked: strategy === 'cancel' }"></div>
            </div>
            <div class="option-content">
              <h3>Cancel deletion</h3>
              <p>Keep everything unchanged and cancel the deletion.</p>
            </div>
          </div>
        </div>

        <div v-if="stage === 'reassign'" class="dialog-body">
          <p class="reassign-intro">Select new prerequisites for each dependent sub-task:</p>
          <div v-for="dep in affected" :key="dep.id" class="reassign-item">
            <div class="reassign-item-header">
              <strong>{{ dep.title }}</strong>
              <span class="reassign-parent">(from: {{ dep.parentTaskTitle }})</span>
            </div>
            <div class="reassign-candidates">
              <label
                v-for="candidate in dep.availablePrereqCandidates"
                :key="candidate.id"
                class="candidate-label"
              >
                <input
                  type="checkbox"
                  :value="candidate.id"
                  v-model="reassignments[dep.id]"
                  class="candidate-checkbox"
                />
                {{ candidate.title }}
              </label>
              <p v-if="!dep.availablePrereqCandidates.length" class="no-candidates">
                No available candidates
              </p>
            </div>
          </div>
        </div>

        <div class="dialog-footer">
          <button v-if="stage === 'strategy'" class="btn btn-secondary" @click="handleCancel">
            Cancel
          </button>
          <button v-if="stage === 'strategy' && strategy === 'reassign'" class="btn btn-primary" @click="goToReassign">
            Next
          </button>
          <button v-if="stage === 'strategy' && strategy !== 'reassign'" class="btn btn-primary" @click="confirmStrategy">
            {{ strategy === 'cancel' ? 'Cancel Deletion' : 'Confirm Removal' }}
          </button>
          <button v-if="stage === 'reassign'" class="btn btn-secondary" @click="stage = 'strategy'">
            Back
          </button>
          <button v-if="stage === 'reassign'" class="btn btn-primary" @click="confirmReassign">
            Confirm & Delete
          </button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  affected: { type: Array, default: () => [] },
  deletedTitle: { type: String, default: '' }
})

const emit = defineEmits(['update:modelValue', 'resolve'])

const visible = ref(false)
const stage = ref('strategy')
const strategy = ref('reassign')
const reassignments = reactive({})
const dependentCount = computed(() => props.affected.length)

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val) {
    stage.value = 'strategy'
    strategy.value = 'reassign'
    Object.keys(reassignments).forEach(k => delete reassignments[k])
    props.affected.forEach(dep => {
      reassignments[dep.id] = []
    })
  }
})

function goToReassign() {
  stage.value = 'reassign'
}

function confirmStrategy() {
  const result = { strategy: strategy.value }
  emit('resolve', result)
  visible.value = false
  emit('update:modelValue', false)
}

function confirmReassign() {
  const result = {
    strategy: 'reassign',
    reassignments: Object.entries(reassignments).map(([subTaskId, newPrereqIds]) => ({
      subTaskId: Number(subTaskId),
      newPrereqIds
    }))
  }
  emit('resolve', result)
  visible.value = false
  emit('update:modelValue', false)
}

function handleCancel() {
  emit('resolve', { strategy: 'cancel' })
  visible.value = false
  emit('update:modelValue', false)
}
</script>

<style scoped>
.dialog-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 9998;
  padding: var(--spacing-lg);
}

.dialog-modal {
  background: var(--color-canvas);
  border-radius: var(--rounded-xl);
  width: 100%;
  max-width: 600px;
  max-height: 80vh;
  overflow-y: auto;
  box-shadow: var(--shadow-lg);
}

.dialog-header {
  padding: var(--spacing-lg);
  border-bottom: 1px solid var(--color-hairline);
}

.dialog-header h2 {
  font-size: 22px;
  margin-bottom: var(--spacing-xs);
}

.dialog-subtitle {
  color: var(--color-muted);
  font-size: 14px;
}

.dialog-body {
  padding: var(--spacing-lg);
}

.strategy-option {
  display: flex;
  gap: var(--spacing-sm);
  padding: var(--spacing-md);
  border: 1px solid var(--color-hairline);
  border-radius: var(--rounded-md);
  margin-bottom: var(--spacing-sm);
  cursor: pointer;
  transition: all 0.2s ease;
}

.strategy-option:hover,
.strategy-option.selected {
  border-color: var(--color-primary);
  background: rgba(204, 120, 92, 0.05);
}

.option-radio {
  padding-top: 2px;
}

.radio-circle {
  width: 18px;
  height: 18px;
  border: 2px solid var(--color-muted);
  border-radius: 50%;
  position: relative;
}

.radio-circle.checked {
  border-color: var(--color-primary);
}

.radio-circle.checked::after {
  content: '';
  position: absolute;
  inset: 3px;
  background: var(--color-primary);
  border-radius: 50%;
}

.option-content h3 {
  font-size: 15px;
  margin-bottom: 2px;
}

.option-content p {
  font-size: 13px;
  color: var(--color-muted);
}

.reassign-intro {
  color: var(--color-muted);
  margin-bottom: var(--spacing-md);
  font-size: 14px;
}

.reassign-item {
  margin-bottom: var(--spacing-md);
  padding: var(--spacing-sm);
  background: var(--color-surface-card);
  border-radius: var(--rounded-md);
}

.reassign-item-header {
  margin-bottom: var(--spacing-xs);
  font-size: 14px;
}

.reassign-parent {
  color: var(--color-muted);
  font-size: 12px;
}

.reassign-candidates {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-xs);
}

.candidate-label {
  display: flex;
  align-items: center;
  gap: var(--spacing-xxs);
  font-size: 13px;
  padding: 2px var(--spacing-xs);
  background: var(--color-canvas);
  border-radius: var(--rounded-sm);
  cursor: pointer;
}

.candidate-checkbox {
  accent-color: var(--color-primary);
}

.no-candidates {
  color: var(--color-muted);
  font-size: 12px;
  font-style: italic;
}

.dialog-footer {
  padding: var(--spacing-md) var(--spacing-lg);
  border-top: 1px solid var(--color-hairline);
  display: flex;
  justify-content: flex-end;
  gap: var(--spacing-sm);
}
</style>
