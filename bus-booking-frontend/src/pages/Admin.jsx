import React, { useState } from 'react'
import { api } from '../api.js'
import SeatMap from '../components/SeatMap.jsx'
import { Badge, ErrorText, Form, Table, label, money, useAction, useLoad, when } from '../ui.jsx'

const options = (values) => values.map((v) => [v, label(v)])

/** Shared list + create/edit screen for routes, boarding points, buses and drivers. */
function Crud({ path, fields, columns, extra }) {
  const list = useLoad(() => api.get(path), [path])
  const [editing, setEditing] = useState(null)
  const save = async (body) => {
    if (editing) await api.put(`${path}/${editing.id}`, body)
    else await api.post(path, body)
    setEditing(null)
    list.reload()
  }
  return (
    <>
      <h3>{editing ? 'Edit' : 'Add new'}</h3>
      <Form key={editing?.id ?? 'new'} fields={fields} initial={editing} onSubmit={save}
        onCancel={editing ? () => setEditing(null) : null} />
      <ErrorText text={list.error} />
      <Table rows={list.data} columns={[...columns, ['Actions', (row) => (
        <div className="actions">
          <button className="ghost" onClick={() => { setEditing(row); window.scrollTo(0, 0) }}>Edit</button>
          {extra?.(row)}
        </div>
      )]]} />
    </>
  )
}

const active = ['Status', (r) => <Badge value={r.active ? 'ACTIVE' : 'INACTIVE'} />]

function Routes() {
  const [route, setRoute] = useState(null)
  return (
    <>
      <Crud path="/admin/routes"
        fields={[['source', 'Source'], ['destination', 'Destination'], ['distanceKm', 'Distance (km)', 'number'],
          ['durationMinutes', 'Duration (minutes)', 'number'], ['active', 'Active', 'checkbox']]}
        columns={[['Route', (r) => `${r.source} → ${r.destination}`], ['Km', (r) => r.distanceKm],
          ['Minutes', (r) => r.durationMinutes], active]}
        extra={(r) => <button onClick={() => setRoute(r)}>Boarding points</button>} />
      {route && (
        <div className="card">
          <h2>Boarding and dropping points: {route.source} → {route.destination}</h2>
          <Crud key={route.id} path={`/admin/routes/${route.id}/points`}
            fields={[['name', 'Name'], ['address', 'Address'],
              ['type', 'Type', 'select', options(['BOARDING', 'DROPPING'])],
              ['offsetMinutes', 'Minutes after departure', 'number'], ['active', 'Active', 'checkbox']]}
            columns={[['Name', (p) => p.name], ['Type', (p) => label(p.type)], ['Offset', (p) => p.offsetMinutes], active]} />
        </div>
      )}
    </>
  )
}

function Layout({ bus }) {
  const seats = useLoad(() => api.get(`/admin/buses/${bus.id}/seats`), [bus.id, bus.layoutType, bus.seatRows])
  const [seat, setSeat] = useState(null)
  return (
    <div className="card">
      <h2>Seat layout: {bus.name}</h2>
      <p className="muted">Click a seat to set women-only, surcharge or disable it. Changes apply to newly scheduled trips.</p>
      <ErrorText text={seats.error} />
      {seats.data && <SeatMap seats={seats.data} idOf={(s) => s.id} onPick={setSeat}
        titleOf={(s) => `${s.seatNumber} · surcharge ${money(s.surcharge)}`}
        classOf={(s) => !s.active ? 'booked' : s.ladiesOnly ? 'ladies' : 'available'} />}
      {seat && (
        <>
          <h3>Seat {seat.seatNumber}</h3>
          <Form key={seat.id} initial={seat} onCancel={() => setSeat(null)}
            fields={[['surcharge', 'Surcharge (₹)', 'number'], ['ladiesOnly', 'Women only', 'checkbox'],
              ['active', 'Seat in service', 'checkbox']]}
            onSubmit={async (body) => { await api.put('/admin/seats/' + seat.id, body); setSeat(null); seats.reload() }} />
        </>
      )}
    </div>
  )
}

function Buses() {
  const [bus, setBus] = useState(null)
  return (
    <>
      <Crud path="/admin/buses"
        fields={[['registrationNo', 'Registration no.'], ['name', 'Bus name'],
          ['layoutType', 'Layout', 'select', options(['SEATER_2X2', 'SEATER_2X3', 'SLEEPER_2X1'])],
          ['seatRows', 'Rows', 'number'], ['airConditioned', 'Air conditioned', 'checkbox'], ['active', 'Active', 'checkbox']]}
        columns={[['Bus', (b) => b.name], ['Registration', (b) => b.registrationNo],
          ['Layout', (b) => `${label(b.layoutType)} × ${b.seatRows}`], active]}
        extra={(b) => <button onClick={() => setBus(b)}>Seats</button>} />
      {bus && <Layout key={bus.id} bus={bus} />}
    </>
  )
}

const Drivers = () => (
  <Crud path="/admin/drivers"
    fields={[['name', 'Name'], ['phone', 'Phone', 'tel'], ['licenseNo', 'Licence no.'],
      ['licenseExpiry', 'Licence expiry', 'date'],
      ['status', 'Status', 'select', options(['ACTIVE', 'ON_LEAVE', 'INACTIVE'])]]}
    columns={[['Name', (d) => d.name], ['Phone', (d) => d.phone], ['Licence', (d) => d.licenseNo],
      ['Expiry', (d) => d.licenseExpiry], ['Status', (d) => <Badge value={d.status} />]]} />
)

function Trips() {
  const data = useLoad(async () => {
    const [trips, routes, buses, drivers] = await Promise.all(
      ['trips', 'routes', 'buses', 'drivers'].map((p) => api.get('/admin/' + p)))
    return { trips, routes, buses, drivers }
  })
  const action = useAction()
  if (!data.data) return data.error ? <ErrorText text={data.error} /> : <p>Loading…</p>
  const { trips, routes, buses, drivers } = data.data
  const driverOptions = drivers.filter((d) => d.status === 'ACTIVE').map((d) => [d.id, d.name])
  const act = (path, question) => window.confirm(question) &&
    action.run(async () => { await api.post(path); data.reload() })

  return (
    <>
      <h3>Schedule a trip</h3>
      <Form submit="Schedule"
        fields={[
          ['routeId', 'Route', 'select', routes.filter((r) => r.active).map((r) => [r.id, `${r.source} → ${r.destination}`])],
          ['busId', 'Bus', 'select', buses.filter((b) => b.active).map((b) => [b.id, b.name])],
          ['driverId', 'Driver', 'select', driverOptions],
          ['departureTime', 'Departure', 'datetime-local'], ['baseFare', 'Base fare (₹)', 'number']]}
        onSubmit={async (b) => {
          await api.post('/admin/trips', { ...b, routeId: +b.routeId, busId: +b.busId, driverId: +b.driverId })
          data.reload()
        }} />
      <ErrorText text={action.error} />
      <Table rows={trips} columns={[
        ['Route', ({ trip }) => `${trip.route.source} → ${trip.route.destination}`],
        ['Departure', ({ trip }) => when(trip.departureTime)],
        ['Bus', ({ trip }) => trip.busName],
        ['Free seats', ({ trip }) => trip.availableSeats],
        ['Driver', ({ trip, driverId, driverName }) => trip.status !== 'SCHEDULED' ? driverName : (
          <select value={driverId} onChange={(e) => action.run(async () => {
            await api.put(`/admin/trips/${trip.id}/driver`, { driverId: +e.target.value }); data.reload()
          })}>
            {!driverOptions.some(([id]) => id === driverId) && <option value={driverId}>{driverName}</option>}
            {driverOptions.map(([id, name]) => <option key={id} value={id}>{name}</option>)}
          </select>)],
        ['Status', ({ trip }) => <Badge value={trip.status} />],
        ['Actions', ({ trip }) => trip.status === 'SCHEDULED' && (
          <div className="actions">
            <button className="ghost" onClick={() => act(`/admin/trips/${trip.id}/complete`, 'Mark trip completed?')}>Complete</button>
            <button className="danger" onClick={() => act(`/admin/trips/${trip.id}/cancel`,
              'Cancel this trip? All paid bookings get a full refund request.')}>Cancel</button>
          </div>)],
      ]} />
    </>
  )
}

function Bookings() {
  const { data, error } = useLoad(() => api.get('/admin/bookings'))
  return (
    <>
      <ErrorText text={error} />
      <Table rows={data} columns={[
        ['PNR', (b) => b.pnr], ['Route', (b) => `${b.source} → ${b.destination}`],
        ['Departure', (b) => when(b.departureTime)], ['Seats', (b) => b.passengers.map((p) => p.seatNumber).join(', ')],
        ['Boarding', (b) => b.boardingPoint], ['Phone', (b) => b.contactPhone],
        ['Amount', (b) => money(b.totalAmount)], ['Status', (b) => <Badge value={b.status} />]]} />
    </>
  )
}

function Refunds() {
  const list = useLoad(() => api.get('/admin/refunds'))
  const action = useAction()
  const act = (r, verb) => window.confirm(`${verb} refund of ${money(r.amount)} for ${r.pnr}?`) &&
    action.run(async () => {
      try { await api.post(`/admin/refunds/${r.id}/${verb.toLowerCase()}`) } finally { list.reload() }
    })
  return (
    <>
      <ErrorText text={action.error || list.error} />
      <Table rows={list.data} columns={[
        ['PNR', (r) => r.pnr], ['Refund', (r) => money(r.amount)], ['Charge', (r) => money(r.deduction)],
        ['Reason', (r) => r.reason], ['Requested', (r) => when(r.createdAt)],
        ['Status', (r) => <><Badge value={r.status} />{r.note && <small> {r.note}</small>}</>],
        ['Actions', (r) => ['REQUESTED', 'FAILED'].includes(r.status) && (
          <div className="actions">
            <button disabled={action.busy} onClick={() => act(r, 'Approve')}>Approve</button>
            <button className="danger" disabled={action.busy} onClick={() => act(r, 'Reject')}>Reject</button>
          </div>)]]} />
    </>
  )
}

function Overview() {
  const { data, error } = useLoad(() => api.get('/admin/dashboard'))
  if (!data) return error ? <ErrorText text={error} /> : <p>Loading…</p>
  const stats = [['Net revenue', money(data.netRevenue)], ['Confirmed bookings', data.confirmedBookings],
    ['Pending refunds', data.pendingRefunds], ['Routes', data.routes], ['Buses', data.buses], ['Drivers', data.drivers]]
  return (
    <div className="stats">
      {stats.map(([title, value]) => <div key={title} className="card"><p className="muted">{title}</p><h2>{value}</h2></div>)}
    </div>
  )
}

function Staff() {
  const [done, setDone] = useState('')
  return (
    <>
      <p className="muted">Create conductor or admin accounts.</p>
      <Form submit="Create account"
        fields={[['name', 'Name'], ['email', 'Email', 'email'], ['phone', 'Phone', 'tel'],
          ['password', 'Password', 'password'], ['role', 'Role', 'select', options(['CONDUCTOR', 'ADMIN'])]]}
        onSubmit={async ({ role, ...account }) => {
          const user = await api.post('/admin/staff', { account, role })
          setDone('Created ' + user.email)
        }} />
      <p>{done}</p>
    </>
  )
}

const TABS = {
  overview: ['Overview', Overview], routes: ['Routes & points', Routes], buses: ['Buses & seats', Buses],
  drivers: ['Drivers', Drivers], trips: ['Trips', Trips], bookings: ['Bookings', Bookings],
  refunds: ['Refunds', Refunds], staff: ['Staff', Staff],
}

export default function Admin({ tab }) {
  const key = TABS[tab] ? tab : 'overview'
  const [title, View] = TABS[key]
  return (
    <section>
      <div className="tabs">
        {Object.entries(TABS).map(([id, [name]]) =>
          <a key={id} href={'#/admin/' + id} className={id === key ? 'on' : ''}>{name}</a>)}
      </div>
      <h1>{title}</h1>
      <View key={key} />
    </section>
  )
}
