import type { Adb } from './metro-host.ts'

const ANDROID_RUNTIME_PERMISSIONS = [
  'android.permission.ACCESS_LOCAL_NETWORK'
] as const

const IGNORED_GRANT_ERRORS = [
  'Unknown permission',
  'has not requested permission',
  'not a changeable permission type'
]

function currentAndroidUser(adb: Adb): string[] {
  try {
    const user = adb(['shell', 'am', 'get-current-user']).trim()
    return user ? ['--user', user] : []
  } catch {
    return []
  }
}

export function grantAndroidPermissions(adb: Adb, appId: string): void {
  const userArgs = currentAndroidUser(adb)
  for (const permission of ANDROID_RUNTIME_PERMISSIONS) {
    try {
      adb(['shell', 'pm', 'grant', ...userArgs, appId, permission])
    } catch (error) {
      const message = error instanceof Error ? error.message : String(error)
      if (!IGNORED_GRANT_ERRORS.some((ignored) => message.includes(ignored))) {
        throw error
      }
    }
  }
}
