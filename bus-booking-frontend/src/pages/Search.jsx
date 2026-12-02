import React, { useState } from 'react'
import { api } from '../api.js'
import { ErrorText, label, money, useAction, when, go } from '../ui.jsx'

const isoDay = (offset) => {
  const d = new Date()
  d.setDate(d.getDate() + offset)
  return new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)
}

// The only routes offered in the lists. Keep in step with DemoTripTopUp.java in the backend.
const ROUTES = [
  ['Chennai', 'Bengaluru'], ['Bengaluru', 'Chennai'], ['Hyderabad', 'Bengaluru'], ['Bengaluru', 'Hyderabad'],
  ['Coimbatore', 'Chennai'], ['Madurai', 'Coimbatore'], ['Mumbai', 'Pune'],
]
const unique = (cities) => [...new Set(cities)].sort()

const queryParam = (key) => new URLSearchParams(window.location.hash.split('?')[1] || '').get(key) || ''

export default function Search() {
  const [form, setForm] = useState({ source: queryParam('from'), destination: queryParam('to'), date: '' })
  const [trips, setTrips] = useState(null)
  const { busy, error, run } = useAction()
  const sources = unique(ROUTES.map(([from]) => from))
  const reachable = (from) => unique(ROUTES.filter(([f]) => !from || f === from).map(([, to]) => to))
  // Ignore anything (for example from the page address) that is not in the lists.
  const source = sources.includes(form.source) ? form.source : ''
  const destinations = reachable(source)
  const destination = destinations.includes(form.destination) ? form.destination : ''

  const set = (patch) => {
    const next = { ...form, ...patch }
    if (!reachable(next.source).includes(next.destination)) next.destination = ''
    setForm(next)
    setTrips(null)
  }
  const search = (e) => {
    e.preventDefault()
    run(async () => setTrips(await api.get('/trips/search?' +
      new URLSearchParams({ source, destination, date: form.date }))))
  }
  const day = form.date && new Date(form.date + 'T00:00').toLocaleDateString('en-IN', { dateStyle: 'medium' })

  return (
    <section>
      <h1>Book your bus ticket</h1>
      <form className="search card" onSubmit={search}>
        <label><span>Boarding point</span>
          <select value={source} required onChange={(e) => set({ source: e.target.value })}>
            <option value="" disabled>Select boarding point</option>
            {sources.map((s) => <option key={s}>{s}</option>)}
          </select>
        </label>
        <label><span>Destination</span>
          <select value={destination} required onChange={(e) => set({ destination: e.target.value })}>
            <option value="" disabled>Select destination</option>
            {destinations.map((d) => <option key={d}>{d}</option>)}
          </select>
        </label>
        <label><span>Date</span>
          <div className={form.date ? 'date' : 'date empty'}>
            <input type="date" min={isoDay(0)} value={form.date} onChange={(e) => set({ date: e.target.value })} required />
            {!form.date && <em aria-hidden="true">Select travel date</em>}
          </div>
        </label>
        <button disabled={busy || !source || !destination}>Search buses</button>
      </form>
      <ErrorText text={error} />
      {trips && !trips.length && (
        <p className="card" role="status">
          No buses found from {source} to {destination} on {day}. Please try another date.
        </p>
      )}
      {trips?.map((t) => (
        <article key={t.id} className="card trip">
          <div>
            <h3>{t.busName}</h3>
            <p className="muted">{t.airConditioned ? 'AC' : 'Non-AC'} · {label(t.layoutType)}</p>
          </div>
          <div>
            <p><b>{when(t.departureTime)}</b></p>
            <p className="muted">Arrives {when(t.arrivalTime)}</p>
          </div>
          <div>
            <p><b>from {money(t.baseFare)}</b></p>
            <p className="muted">{t.availableSeats} seats left</p>
          </div>
          <button disabled={!t.availableSeats} onClick={() => go('/trip/' + t.id)}>View seats</button>
        </article>
      ))}
    </section>
  )
}
