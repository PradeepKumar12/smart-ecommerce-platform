import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import { AuthProvider } from '../../shared/auth/AuthProvider'
import RegisterPage from './RegisterPage'

describe('RegisterPage', () => {
  it('describes the password requirements to the user', () => {
    render(
      <AuthProvider>
        <MemoryRouter>
          <RegisterPage />
        </MemoryRouter>
      </AuthProvider>,
    )

    expect(screen.getByLabelText('Password')).toHaveAccessibleDescription(
      '8 to 72 characters, including an uppercase letter, a lowercase letter, a number, and a symbol.',
    )
  })
})
