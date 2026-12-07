// 登录态与权限工具：token / 用户信息 / 权限码都存 localStorage
const TOKEN_KEY = 'goods_token'
const USER_KEY = 'goods_user'
const PERMS_KEY = 'goods_perms'

export function getToken() { return localStorage.getItem(TOKEN_KEY) }
export function setToken(t) { localStorage.setItem(TOKEN_KEY, t) }

export function getUser() {
  try { return JSON.parse(localStorage.getItem(USER_KEY)) } catch (e) { return null }
}
export function setUser(u) { localStorage.setItem(USER_KEY, JSON.stringify(u)) }

export function getPerms() {
  try { return JSON.parse(localStorage.getItem(PERMS_KEY)) || [] } catch (e) { return [] }
}
export function setPerms(p) { localStorage.setItem(PERMS_KEY, JSON.stringify(p)) }

export function hasPerm(perm) {
  const perms = getPerms()
  return perms.includes(perm) || perms.includes('*')
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem(PERMS_KEY)
}

export function isLoggedIn() { return !!getToken() }
