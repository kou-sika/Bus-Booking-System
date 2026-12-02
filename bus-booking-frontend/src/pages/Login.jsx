import React from 'react'
import { api, session } from '../api.js'
import { Form, go } from '../ui.jsx'
import Logo from '../components/Logo.jsx'

const loginFields = [
  ['email', 'Email', 'email', null, 'Enter your email'],
  ['password', 'Password', 'password', null, 'Enter your password'],
]
const registerFields = [
  ['name', 'Full name', 'text', null, 'Enter your full name'],
  ['email', 'Email', 'email', null, 'Enter your email'],
  ['phone', 'Mobile number', 'tel', null, 'Enter your mobile number'],
  ['password', 'Password', 'password', null, 'Create a password (min 8 characters)'],
]

export default function Login({ mode = 'login', next = '/', registered = false }) {
  const register = mode === 'register'

  const submit = async (body) => {
    if (register) {
      // Create the account, then send the person to Login (no automatic login).
      await api.post('/auth/register', body)
      session.set(null)
      go('/login?registered=1')
    } else {
      session.set(await api.post('/auth/login', body))
      go(next === '/login' || next === '/register' ? '/search' : next)
    }
  }

  return (
    <section className="auth">
      <div className="auth-side">
        <h2><Logo /></h2>
        <p>Book comfortable bus tickets across India in a few taps.</p>
      </div>
      <div className="auth-main">
        <h1>{register ? 'Create account' : 'Welcome back'}</h1>
        <p className="muted">{register ? 'Fill in your details to get started.' : 'Login to book and manage your tickets.'}</p>
        {registered && !register && <p className="notice">Account created successfully. Please login.</p>}
        <Form key={mode} noAutofill fields={register ? registerFields : loginFields} onSubmit={submit}
          submit={register ? 'Register' : 'Login'} />
        <p className="switch">
          {register
            ? <>Already have an account? <a href="#/login">Login</a></>
            : <>New here? <a href="#/register">Create an account</a></>}
        </p>
      </div>
    </section>
  )
}
