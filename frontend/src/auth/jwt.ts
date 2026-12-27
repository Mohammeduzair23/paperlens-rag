export interface JwtClaims {
  /** The user's immutable id (a UUID). */
  sub: string
  /** The user's email, for display. */
  email: string
  /** Expiry as seconds since the epoch. */
  exp: number
}

/** Reads the claims of a JWT without verifying it (the server does that); only used for display and expiry. */
export function parseJwt(token: string): JwtClaims | null {
  try {
    const payload = token.split('.')[1]
    if (!payload) {
      return null
    }
    const binary = atob(payload.replace(/-/g, '+').replace(/_/g, '/'))
    const json = new TextDecoder().decode(Uint8Array.from(binary, (char) => char.charCodeAt(0)))
    const claims = JSON.parse(json) as Partial<JwtClaims>
    return typeof claims.sub === 'string' && typeof claims.email === 'string' && typeof claims.exp === 'number'
      ? { sub: claims.sub, email: claims.email, exp: claims.exp }
      : null
  } catch {
    return null
  }
}