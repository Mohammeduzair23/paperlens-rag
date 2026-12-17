/**
 * The JWT lives in sessionStorage: it survives a page reload but is dropped when the tab closes,
 * and (unlike localStorage) is not shared across tabs. Tokens also expire server-side after an hour.
 */
const KEY = 'paperlens.token'

export const getToken = (): string | null => sessionStorage.getItem(KEY)
export const setToken = (token: string): void => sessionStorage.setItem(KEY, token)
export const clearToken = (): void => sessionStorage.removeItem(KEY)