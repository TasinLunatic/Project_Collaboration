import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { nextTick } from 'vue'
import ElementPlus from 'element-plus'
import UserAvatar from '@/components/common/UserAvatar.vue'
import { avatarUrl, bumpAvatarVersion } from '@/utils/avatar'

describe('UserAvatar', () => {
  it('shows the initial when there is no user id', () => {
    const wrapper = mount(UserAvatar, {
      props: { name: 'Alice Rahman', userId: null },
      global: { plugins: [ElementPlus] }
    })
    expect(wrapper.text()).toBe('A')
  })

  it('points at the avatar endpoint when a user id is given', () => {
    const wrapper = mount(UserAvatar, {
      props: { name: 'Alice Rahman', userId: 42 },
      global: { plugins: [ElementPlus] }
    })
    const el = wrapper.find('.el-avatar')
    expect(el.exists()).toBe(true)
    // Element Plus renders the src either as an <img> or a background-image;
    // the avatar URL must appear in the markup either way.
    expect(wrapper.html()).toContain('users/42/avatar')
  })

  it('builds cache-busting URLs when a version is passed', () => {
    expect(avatarUrl(7)).toBe('/api/v1/users/7/avatar')
    expect(avatarUrl(7, 3)).toBe('/api/v1/users/7/avatar?v=3')
  })

  it('reloads after a global avatar-version bump (upload anywhere in the app)', async () => {
    const wrapper = mount(UserAvatar, {
      props: { name: 'Alice Rahman', userId: 42 },
      global: { plugins: [ElementPlus] }
    })
    expect(wrapper.html()).toContain('users/42/avatar')
    expect(wrapper.html()).not.toContain('?v=')

    bumpAvatarVersion()
    await nextTick()

    // every mounted avatar now uses a cache-busting URL
    expect(wrapper.html()).toContain('users/42/avatar?v=1')
  })
})
