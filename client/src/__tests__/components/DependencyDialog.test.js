import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import DependencyDialog from '@/components/DependencyDialog.vue'

const TeleportStub = { template: '<div><slot/></div>' }

const mockAffected = [
  {
    id: 1,
    title: 'Sub-task B',
    parentTaskTitle: 'Parent Task',
    currentPrereqIds: [1],
    availablePrereqCandidates: [
      { id: 3, title: 'Sub-task C' },
      { id: 4, title: 'Sub-task D' }
    ]
  },
  {
    id: 2,
    title: 'Sub-task E',
    parentTaskTitle: 'Another Task',
    currentPrereqIds: [1],
    availablePrereqCandidates: []
  }
]

describe('DependencyDialog', () => {
  function createWrapper(props = {}) {
    return mount(DependencyDialog, {
      props: {
        modelValue: true,
        affected: mockAffected,
        deletedTitle: 'Sub-task A',
        ...props
      },
      global: {
        stubs: { Teleport: TeleportStub }
      }
    })
  }

  it('should not render when modelValue is false', () => {
    const wrapper = mount(DependencyDialog, {
      props: {
        modelValue: false,
        affected: mockAffected,
        deletedTitle: 'Sub-task A'
      },
      global: {
        stubs: { Teleport: TeleportStub }
      }
    })
    expect(wrapper.find('.dialog-overlay').exists()).toBe(false)
  })

  it('should render when modelValue is true', () => {
    const wrapper = createWrapper()
    expect(wrapper.find('.dialog-overlay').exists()).toBe(true)
    expect(wrapper.text()).toContain('Sub-task A')
  })

  it('should show strategy stage with 3 options by default', () => {
    const wrapper = createWrapper()
    expect(wrapper.findAll('.strategy-option')).toHaveLength(3)
  })

  it('should select reassign strategy by default', () => {
    const wrapper = createWrapper()
    const selected = wrapper.find('.strategy-option.selected')
    expect(selected.text()).toContain('重新分配前置条件')
  })

  it('should show dependent count in subtitle', () => {
    const wrapper = createWrapper()
    expect(wrapper.text()).toContain('2 个依赖子任务')
  })

  it('should show singular dependent count', () => {
    const wrapper = createWrapper({ affected: [mockAffected[0]] })
    expect(wrapper.text()).toContain('1 个依赖子任务')
  })

  it('should switch to reassign stage on Next click', async () => {
    const wrapper = createWrapper()
    await wrapper.find('.btn-primary').trigger('click')
    expect(wrapper.text()).toContain('请为每个依赖子任务选择新的前置条件')
    expect(wrapper.findAll('.reassign-item')).toHaveLength(2)
  })

  it('should emit resolve with cancel on Cancel button', async () => {
    const wrapper = createWrapper()
    await wrapper.findAll('button')[0].trigger('click')
    const resolveCalls = wrapper.emitted('resolve')
    expect(resolveCalls).toHaveLength(1)
    expect(resolveCalls[0][0]).toEqual({ strategy: 'cancel' })
  })

  it('should emit resolve with remove-prereq when confirm clicked', async () => {
    const wrapper = createWrapper()
    await wrapper.findAll('.strategy-option')[1].trigger('click')
    await wrapper.findAll('button').filter(w => w.text().includes('确认'))[0].trigger('click')
    const resolveCalls = wrapper.emitted('resolve')
    expect(resolveCalls).toHaveLength(1)
    expect(resolveCalls[0][0]).toEqual({ strategy: 'remove-prereq' })
  })

  it('should go back from reassign to strategy stage', async () => {
    const wrapper = createWrapper()
    await wrapper.find('.btn-primary').trigger('click')
    expect(wrapper.text()).toContain('请为每个依赖子任务选择新的前置条件')
    await wrapper.findAll('button').filter(w => w.text() === '返回')[0].trigger('click')
    expect(wrapper.findAll('.strategy-option')).toHaveLength(3)
  })

  it('should show no candidates message when list is empty', async () => {
    const wrapper = createWrapper()
    await wrapper.find('.btn-primary').trigger('click')
    const items = wrapper.findAll('.reassign-item')
    expect(items[1].text()).toContain('无可用候选项')
  })

  it('should emit reassignments from reassign stage', async () => {
    const wrapper = createWrapper()
    await wrapper.find('.btn-primary').trigger('click')
    const confirmBtn = wrapper.findAll('button').filter(w => w.text() === '确认删除')[0]
    await confirmBtn.trigger('click')
    const resolveCalls = wrapper.emitted('resolve')
    expect(resolveCalls).toHaveLength(1)
    expect(resolveCalls[0][0].strategy).toBe('reassign')
  })
})
