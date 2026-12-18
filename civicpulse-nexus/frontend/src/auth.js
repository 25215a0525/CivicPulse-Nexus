import Keycloak from 'keycloak-js'

const url = import.meta.env.VITE_KEYCLOAK_URL || ''
const realm = import.meta.env.VITE_KEYCLOAK_REALM || ''
const clientId = import.meta.env.VITE_KEYCLOAK_CLIENT_ID || ''

export const keycloak = url && realm && clientId
  ? new Keycloak({ url, realm, clientId })
  : null

export function getAccessToken() {
  if (keycloak?.token) return keycloak.token
  return import.meta.env.VITE_ACCESS_TOKEN || ''
}

let tokenRefresh
let loginRedirectStarted = false

export async function getFreshAccessToken() {
  if (!keycloak) return getAccessToken()

  try {
    tokenRefresh ??= keycloak.updateToken(30)
    await tokenRefresh
    return keycloak.token || ''
  } catch {
    if (!loginRedirectStarted) {
      loginRedirectStarted = true
      try {
        await keycloak.login({ redirectUri: window.location.href })
      } catch {
        loginRedirectStarted = false
      }
    }
    throw new Error('Your login session expired. Sign in again.')
  } finally {
    tokenRefresh = undefined
  }
}

function tokenClaims() {
  if (keycloak?.tokenParsed) return keycloak.tokenParsed
  const token = getAccessToken()
  if (!token) return {}
  try {
    const encoded = token.split('.')[1]?.replace(/-/g, '+').replace(/_/g, '/')
    return encoded ? JSON.parse(atob(encoded)) : {}
  } catch {
    return {}
  }
}

export function getRoles() {
  const claims = tokenClaims()
  const realmRoles = claims.realm_access?.roles
  const directRoles = claims.roles || claims.role
  const roles = [
    ...(Array.isArray(realmRoles) ? realmRoles : []),
    ...(Array.isArray(directRoles) ? directRoles : typeof directRoles === 'string' ? [directRoles] : []),
  ]
  return [...new Set(roles.map((role) => String(role).replace(/^ROLE_/i, '').toUpperCase()))]
}

export function getUsername() {
  const claims = tokenClaims()
  return claims.preferred_username || claims.email || claims.sub || ''
}

export async function initAuthentication() {
  if (!keycloak) return { authenticated: false }

  const authenticated = await keycloak.init({
    onLoad: 'login-required',
    pkceMethod: 'S256',
    checkLoginIframe: false,
  })

  if (authenticated) {
    window.setInterval(async () => {
      try {
        await keycloak.updateToken(30)
      } catch {
        await keycloak.login({ redirectUri: window.location.href })
      }
    }, 30000)
  }

  return { authenticated }
}

export function logout() {
  if (keycloak) {
    keycloak.logout({ redirectUri: window.location.origin })
  }
}
