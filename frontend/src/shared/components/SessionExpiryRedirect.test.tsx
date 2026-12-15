import { act, render, screen } from '@testing-library/react'
import { AxiosError, type AxiosAdapter } from 'axios'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { afterEach, describe, expect, it } from 'vitest'
import api from '../api/client'
import SessionExpiryRedirect from './SessionExpiryRedirect'

const originalAdapter = api.defaults.adapter

function unauthorizedAdapter(onRequest?: () => void): AxiosAdapter {
  return async (config) => {
    onRequest?.()
    throw new AxiosError('Unauthorized', 'ERR_BAD_REQUEST', config, undefined, {
      status: 401, statusText: 'Unauthorized', config, headers: {}, data: { message: 'Unauthorized' },
    })
  }
}

function Login() {
  const { state } = useLocation()
  return <div>Sign in for {state.from.pathname}</div>
}

describe('session expiry', () => {
  afterEach(() => { api.defaults.adapter = originalAdapter })

  it('clears a rejected token and redirects even from a public page', async () => {
    sessionStorage.setItem('ecommerce.accessToken', 'old-token')
    sessionStorage.setItem('ecommerce.email', 'buyer@example.com')
    sessionStorage.setItem('ecommerce.role', 'CUSTOMER')
    api.defaults.adapter = unauthorizedAdapter()
    render(
      <MemoryRouter initialEntries={['/products']}>
        <SessionExpiryRedirect />
        <Routes>
          <Route path="/products" element={<div>Public catalog</div>} />
          <Route path="/login" element={<Login />} />
        </Routes>
      </MemoryRouter>,
    )
    await act(async () => { await expect(api.get('/products')).rejects.toThrow('Unauthorized') })
    expect(await screen.findByText('Sign in for /products')).toBeInTheDocument()
    expect(sessionStorage.getItem('ecommerce.accessToken')).toBeNull()
    expect(sessionStorage.getItem('ecommerce.email')).toBeNull()
    expect(sessionStorage.getItem('ecommerce.role')).toBeNull()
  })

  it('does not clear a newer session when an old request returns 401', async () => {
    sessionStorage.setItem('ecommerce.accessToken', 'old-token')
    api.defaults.adapter = unauthorizedAdapter(() => sessionStorage.setItem('ecommerce.accessToken', 'new-token'))
    await expect(api.get('/orders')).rejects.toThrow('Unauthorized')
    expect(sessionStorage.getItem('ecommerce.accessToken')).toBe('new-token')
  })
})
