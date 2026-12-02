import React, { useEffect, useState } from 'react'
import { session } from './api.js'
import { go } from './ui.jsx'
import Logo from './components/Logo.jsx'
import Landing from './pages/Landing.jsx'
import Search from './pages/Search.jsx'
import SelectSeats from './pages/SelectSeats.jsx'
import Checkout from './pages/Checkout.jsx'
import MyBookings from './pages/MyBookings.jsx'
import Login from './pages/Login.jsx'
import Verify from './pages/Verify.jsx'
import Admin from './pages/Admin.jsx'

// A small hash router keeps the project free of extra dependencies.
function useRoute() {
  const read = () => window.location.hash.slice(1) || '/'
  const [path, setPath] = useState(read)
  useEffect(() => {
    const update = () => setPath(read())
    window.addEventListener('hashchange', update)
    return () => window.removeEventListener('hashchange', update)
  }, [])
  return path
}

function Avatar({ user, onSignOut }) {
  const [open, setOpen] = useState(false)
  useEffect(() => {
    const close = (e) => { if (!e.target.closest?.('.avatar-wrap')) setOpen(false) }
    document.addEventListener('click', close)
    return () => document.removeEventListener('click', close)
  }, [])
  const name = (user.name || user.fullName || user.email?.split('@')[0] || 'Account').trim()
  const initial = name.charAt(0).toUpperCase()
  return (
    <div className="avatar-wrap">
      <button type="button" className="avatar" onClick={() => setOpen(!open)} aria-label={'Account menu for ' + name} title={name}>
        <span className="avatar-circle">{initial}</span>
        <span className="avatar-name">{name}</span>
      </button>
      {open && (
        <div className="menu" onClick={() => setOpen(false)}>
          <div className="menu-head"><b>{name}</b><span className="muted">{user.email}</span></div>
          <a href="#/bookings">My bookings</a>
          <button type="button" className="menu-out" onClick={onSignOut}>Logout</button>
        </div>
      )}
    </div>
  )
}

export default function App() {
  const path = useRoute()
  const [auth, setAuth] = useState(session.get)
  useEffect(() => {
    const update = () => setAuth(session.get())
    window.addEventListener('session', update)
    return () => window.removeEventListener('session', update)
  }, [])

  const role = auth?.user.role
  const [, page = '', id] = path.split('?')[0].split('/')
  const needLogin = ['checkout', 'bookings', 'verify', 'admin'].includes(page) && !auth

  const signOut = () => { session.set(null); go('/register') }
  const registered = path.includes('registered=1')

  let view
  if (needLogin) view = <Login mode="login" next={path} />
  else if (page === 'login' || page === 'register') {
    if (auth) view = <Search />
    else view = <Login mode={page} registered={registered} />
  }
  else if (page === 'search') view = <Search />
  else if (page === 'trip') view = <SelectSeats key={id} tripId={id} signedIn={!!auth} />
  else if (page === 'checkout') view = <Checkout key={id} bookingId={id} />
  else if (page === 'bookings') view = <MyBookings />
  else if (page === 'verify' && ['ADMIN', 'CONDUCTOR'].includes(role)) view = <Verify />
  else if (page === 'admin' && role === 'ADMIN') view = <Admin tab={id} />
  else view = <Landing signedIn={!!auth} />

  return (
    <>
      <header>
        <div className="left">
          <a className="brand" href="#/" aria-label="BusGo home"><Logo /></a>
          {auth && <Avatar user={auth.user} onSignOut={signOut} />}
        </div>
        <nav>
          <a href="#/search">Search</a>
          {auth && <a href="#/bookings">My bookings</a>}
          {(role === 'ADMIN' || role === 'CONDUCTOR') && <a href="#/verify">Verify ticket</a>}
          {role === 'ADMIN' && <a href="#/admin">Admin</a>}
          {auth
            ? <button className="ghost" onClick={signOut}>Logout</button>
            : <><a href="#/login">Login</a><a className="button" href="#/register">Register</a></>}
        </nav>
      </header>
      <main>{view}</main>
    </>
  )
}
