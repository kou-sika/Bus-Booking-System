import React, { useCallback, useEffect, useState } from 'react'

export const money = (n) => '₹' + Number(n).toLocaleString('en-IN', { maximumFractionDigits: 2 })
export const when = (s) => new Date(s).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })
export const label = (s) => String(s).replaceAll('_', ' ')
export const go = (path) => { window.location.hash = '#' + path }

/** Loads data and exposes reload(). Ignores responses that arrive after a newer request. */
export function useLoad(loader, deps = []) {
  const [state, setState] = useState({ data: null, error: '' })
  const [version, setVersion] = useState(0)
  useEffect(() => {
    let current = true
    loader()
      .then((data) => current && setState({ data, error: '' }))
      .catch((e) => current && setState((s) => ({ data: s.data, error: e.message })))
    return () => { current = false }
  }, [...deps, version])
  const reload = useCallback(() => setVersion((v) => v + 1), [])
  return { ...state, reload }
}

/** Runs an action with busy and error state, preventing double clicks. */
export function useAction() {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const run = async (action) => {
    setBusy(true)
    setError('')
    try { await action() } catch (e) { setError(e.message) } finally { setBusy(false) }
  }
  return { busy, error, run }
}

export const ErrorText = ({ text }) => (text ? <p className="error" role="alert">{text}</p> : null)
export const Badge = ({ value }) => <span className={'badge ' + String(value).toLowerCase()}>{label(value)}</span>

export function Table({ columns, rows, empty = 'Nothing here yet.' }) {
  if (!rows) return <p>Loading…</p>
  if (!rows.length) return <p className="muted">{empty}</p>
  return (
    <div className="table">
      <table>
        <thead><tr>{columns.map(([title]) => <th key={title}>{title}</th>)}</tr></thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id ?? row.trip.id}>
              {columns.map(([title, cell]) => <td key={title}>{cell(row)}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}

/** Password input with a show/hide eye button. */
export function PasswordInput({ value, onChange, placeholder, autoComplete = 'new-password', required = true, ...rest }) {
  const [shown, setShown] = useState(false)
  return (
    <div className="pw">
      <input type={shown ? 'text' : 'password'} value={value} placeholder={placeholder}
        autoComplete={autoComplete} required={required} onChange={onChange} {...rest} />
      <button type="button" className="eye" onClick={() => setShown(!shown)}
        aria-label={shown ? 'Hide password' : 'Show password'} title={shown ? 'Hide password' : 'Show password'}>
        {shown ? (
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/><line x1="1" y1="1" x2="23" y2="23"/></svg>
        ) : (
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
        )}
      </button>
    </div>
  )
}

/** fields: [name, label, type, options, placeholder]. type is text | number | date | datetime-local | checkbox | select. */
export function Form({ fields, initial, onSubmit, submit = 'Save', onCancel, noAutofill = false }) {
  // Browsers skip read-only inputs when autofilling; the field unlocks as soon as it is used.
  const unlock = (e) => { e.target.readOnly = false }
  const guard = noAutofill ? { readOnly: true, onFocus: unlock, onPointerDown: unlock } : {}
  const blank = () => Object.fromEntries(fields.map(([name, , type, options]) =>
    [name, initial?.[name] ?? (type === 'checkbox' ? true : type === 'select' ? options?.[0]?.[0] ?? '' : '')]))
  const [values, setValues] = useState(blank)
  const { busy, error, run } = useAction()
  const set = (name, value) => setValues((v) => ({ ...v, [name]: value }))

  const send = (e) => {
    e.preventDefault()
    run(async () => {
      const body = { ...values }
      fields.forEach(([name, , type, options]) => {
        if (type === 'number') body[name] = Number(body[name])
        // Select options may have loaded after the form mounted.
        if (type === 'select' && body[name] === '') body[name] = options?.[0]?.[0]
      })
      await onSubmit(body)
      if (!initial) setValues(blank())
    })
  }

  return (
    <form className="form card" onSubmit={send}>
      {fields.map(([name, text, type = 'text', options, placeholder]) => (
        <label key={name} className={type === 'checkbox' ? 'check' : ''}>
          <span>{text}</span>
          {type === 'select' ? (
            <select value={values[name]} onChange={(e) => set(name, e.target.value)}>
              {(options || []).map(([value, title]) => <option key={value} value={value}>{title}</option>)}
            </select>
          ) : type === 'checkbox' ? (
            <input type="checkbox" checked={values[name]} onChange={(e) => set(name, e.target.checked)} />
          ) : type === 'password' ? (
            <PasswordInput {...guard} value={values[name]} placeholder={placeholder || 'Enter ' + text.toLowerCase()}
              onChange={(e) => set(name, e.target.value)} />
          ) : (
            <input {...guard} type={type} value={values[name]} required={name !== 'address'} autoComplete="off"
              placeholder={placeholder || (type === 'date' || type === 'datetime-local' ? undefined : 'Enter ' + text.toLowerCase())}
              min={type === 'number' ? 0 : undefined} step={type === 'number' ? 'any' : undefined} onChange={(e) => set(name, e.target.value)} />
          )}
        </label>
      ))}
      <div className="actions">
        <button disabled={busy}>{submit}</button>
        {onCancel && <button type="button" className="ghost" onClick={onCancel}>Cancel</button>}
      </div>
      <ErrorText text={error} />
    </form>
  )
}
