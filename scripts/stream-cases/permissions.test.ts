import { describe, expect, it, vi } from 'vitest'
import { grantAndroidPermissions } from './permissions.ts'

describe('grantAndroidPermissions', () => {
  it('grants ACCESS_LOCAL_NETWORK for the current user', () => {
    const adb = vi.fn((args: string[]) => {
      if (args[2] === 'get-current-user') return '10\n'
      return ''
    })

    grantAndroidPermissions(adb, 'com.example.app')

    expect(adb).toHaveBeenNthCalledWith(1, ['shell', 'am', 'get-current-user'])
    expect(adb).toHaveBeenNthCalledWith(2, [
      'shell',
      'pm',
      'grant',
      '--user',
      '10',
      'com.example.app',
      'android.permission.ACCESS_LOCAL_NETWORK'
    ])
  })

  it('omits --user when get-current-user fails', () => {
    const adb = vi.fn((args: string[]) => {
      if (args[2] === 'get-current-user') throw new Error('failed')
      return ''
    })

    grantAndroidPermissions(adb, 'com.example.app')

    expect(adb).toHaveBeenNthCalledWith(2, [
      'shell',
      'pm',
      'grant',
      'com.example.app',
      'android.permission.ACCESS_LOCAL_NETWORK'
    ])
  })

  it.each([
    'Unknown permission: android.permission.ACCESS_LOCAL_NETWORK',
    'Package com.example.app has not requested permission android.permission.ACCESS_LOCAL_NETWORK',
    'Permission android.permission.ACCESS_LOCAL_NETWORK is not a changeable permission type'
  ])('ignores expected pm grant failure: %s', (reason) => {
    const adb = vi.fn((args: string[]) => {
      if (args[2] === 'get-current-user') return '0\n'
      throw new Error(reason)
    })

    expect(() => grantAndroidPermissions(adb, 'com.example.app')).not.toThrow()
  })

  it('rethrows unexpected pm grant errors', () => {
    const adb = vi.fn((args: string[]) => {
      if (args[2] === 'get-current-user') return '0\n'
      throw new Error('device offline')
    })

    expect(() => grantAndroidPermissions(adb, 'com.example.app')).toThrow(
      'device offline'
    )
  })
})
