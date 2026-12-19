import { mount } from '@vue/test-utils'
import { describe, expect, it } from 'vitest'
import ResizableSplit from '@/components/workspace/ResizableSplit.vue'

function mountSplit() {
  return mount(ResizableSplit, {
    props: {
      storageKey: 'split-spec',
      initialSize: 400,
      minSize: 240,
      minOtherSize: 300,
      dividerLabel: '调整测试区域宽度',
    },
    slots: {
      first: '<div data-testid="first">第一块</div>',
      second: '<div data-testid="second">第二块</div>',
    },
  })
}

describe('NFR-12 可调整分栏', () => {
  it('NFR-12 键盘调整后的尺寸在重新进入页面时仍然保留', async () => {
    localStorage.clear()
    const firstMount = mountSplit()
    await firstMount.get('[role="separator"]').trigger('keydown', { key: 'ArrowRight' })

    expect(firstMount.get('[role="separator"]').attributes('aria-valuenow')).toBe('412')
    expect(localStorage.getItem('iam.workspace.split-spec.split')).toBe('412')
    firstMount.unmount()

    const secondMount = mountSplit()
    await secondMount.vm.$nextTick()
    expect(secondMount.get('[role="separator"]').attributes('aria-valuenow')).toBe('412')
  })

  it('NFR-12 指针拖动分隔线时按移动距离更新分栏尺寸', async () => {
    localStorage.clear()
    const wrapper = mountSplit()
    const separator = wrapper.get('[role="separator"]')

    await separator.trigger('pointerdown', { button: 0, clientX: 100, pointerId: 1 })
    await separator.trigger('pointermove', { clientX: 164, pointerId: 1 })
    await separator.trigger('pointerup', { clientX: 164, pointerId: 1 })

    expect(wrapper.get('[role="separator"]').attributes('aria-valuenow')).toBe('464')
  })
})
