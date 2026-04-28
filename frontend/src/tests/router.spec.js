import { describe, it, expect } from 'vitest'
import { router } from '../router'

describe('router shell', () => {
  it('contains login, optimize, and history routes', () => {
    const names = router.getRoutes().map(route => route.name)
    expect(names).toContain('login')
    expect(names).toContain('optimize')
    expect(names).toContain('history')
  })
})
