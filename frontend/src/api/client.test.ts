import { describe, expect, it } from 'vitest'
import { unwrapApiResponse } from './client'

describe('unwrapApiResponse', () => {
  it('returns the data from a successful API envelope', () => {
    const data = { id: 17, name: 'Field Notes Lamp' }

    expect(unwrapApiResponse({
      success: true,
      timestamp: '2026-01-01T10:00:00Z',
      data,
    })).toEqual(data)
  })

  it('leaves error and legacy payloads unchanged', () => {
    const error = { status: 400, message: 'Validation failed' }
    const legacy = { status: 'UP' }

    expect(unwrapApiResponse(error)).toBe(error)
    expect(unwrapApiResponse(legacy)).toBe(legacy)
  })
})
