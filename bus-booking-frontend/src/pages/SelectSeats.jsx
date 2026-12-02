import React, { useEffect, useState } from 'react'
import { api, session } from '../api.js'
import SeatMap from '../components/SeatMap.jsx'
import { ErrorText, money, useAction, useLoad, when, go } from '../ui.jsx'

const MAX_SEATS = 6

export default function SelectSeats({ tripId, signedIn }) {
  const { data, error, reload } = useLoad(() => api.get('/trips/' + tripId), [tripId])
  const [picked, setPicked] = useState([])
  const [people, setPeople] = useState({})
  const [boarding, setBoarding] = useState('')
  const [dropping, setDropping] = useState('')
  const [phone, setPhone] = useState(session.get()?.user.phone || '')
  const [notice, setNotice] = useState('')
  const action = useAction()

  // Live availability: the server pings whenever seats change.
  useEffect(() => {
    const source = new EventSource(`/api/trips/${tripId}/stream`)
    source.addEventListener('seats', reload)
    return () => source.close()
  }, [tripId, reload])

  // Drop any selected seat that someone else has just taken.
  useEffect(() => {
    if (!data) return
    const free = new Set(data.seats.filter((s) => s.status === 'AVAILABLE').map((s) => s.tripSeatId))
    const lost = data.seats.filter((s) => picked.includes(s.tripSeatId) && !free.has(s.tripSeatId))
    if (lost.length) {
      setPicked(picked.filter((id) => free.has(id)))
      setNotice(`Seat ${lost.map((s) => s.seatNumber).join(', ')} was just taken by another traveller.`)
    }
  }, [data])

  if (!data) return error ? <ErrorText text={error} /> : <p>Loading seats…</p>

  const { trip, seats, points } = data
  const boardingPoints = points.filter((p) => p.type === 'BOARDING')
  const droppingPoints = points.filter((p) => p.type === 'DROPPING')
  const chosen = picked.map((id) => seats.find((s) => s.tripSeatId === id))
  const total = chosen.reduce((sum, s) => sum + Number(s.fare), 0)
  const person = (id) => people[id] || { name: '', age: '', gender: 'MALE' }
  const update = (id, patch) => setPeople({ ...people, [id]: { ...person(id), ...patch } })

  const toggle = (seat) => {
    const id = seat.tripSeatId
    setNotice('')
    if (picked.includes(id)) return setPicked(picked.filter((x) => x !== id))
    if (picked.length >= MAX_SEATS) return setNotice(`You can book up to ${MAX_SEATS} seats at once.`)
    if (seat.ladiesOnly) update(id, { gender: 'FEMALE' })
    setPicked([...picked, id])
  }

  const book = (e) => {
    e.preventDefault()
    if (!signedIn) return go('/login')
    action.run(async () => {
      const booking = await api.post('/bookings', {
        tripId: trip.id,
        boardingPointId: Number(boarding || boardingPoints[0]?.id),
        droppingPointId: Number(dropping || droppingPoints[0]?.id),
        contactPhone: phone,
        passengers: picked.map((id) => ({ tripSeatId: id, ...person(id), age: Number(person(id).age) })),
      })
      go('/checkout/' + booking.id)
    })
  }

  const pointSelect = (title, list, value, onChange) => (
    <label><span>{title}</span>
      <select value={value} onChange={(e) => onChange(e.target.value)}>
        {list.map((p) => {
          const at = new Date(new Date(trip.departureTime).getTime() + p.offsetMinutes * 60000)
          return <option key={p.id} value={p.id}>{p.name} · {when(at)}</option>
        })}
      </select>
    </label>
  )

  return (
    <section>
      <h1>{trip.route.source} → {trip.route.destination}</h1>
      <p className="muted">{trip.busName} · {when(trip.departureTime)} · <span className="live">● Live availability</span></p>
      <p className="legend">
        <span className="key available" /> Available <span className="key ladies" /> Women only
        <span className="key held" /> On hold <span className="key booked" /> Booked
        <span className="key selected" /> Selected
      </p>
      <div className="split">
        <SeatMap seats={seats} idOf={(s) => s.tripSeatId} onPick={toggle}
          disabled={(s) => s.status !== 'AVAILABLE'}
          titleOf={(s) => `${s.seatNumber} · ${money(s.fare)}`}
          classOf={(s) => picked.includes(s.tripSeatId) ? 'selected'
            : s.status !== 'AVAILABLE' ? s.status.toLowerCase() : s.ladiesOnly ? 'ladies' : 'available'} />
        <form className="card form" onSubmit={book}>
          {pointSelect('Boarding point', boardingPoints, boarding, setBoarding)}
          {pointSelect('Dropping point', droppingPoints, dropping, setDropping)}
          <label><span>WhatsApp number</span>
            <input type="tel" value={phone} pattern="\+?[0-9]{10,15}" required onChange={(e) => setPhone(e.target.value)} />
          </label>
          {chosen.map((s) => (
            <fieldset key={s.tripSeatId}>
              <legend>Seat {s.seatNumber} · {money(s.fare)}</legend>
              <input placeholder="Passenger name" required value={person(s.tripSeatId).name}
                onChange={(e) => update(s.tripSeatId, { name: e.target.value })} />
              <input placeholder="Age" type="number" min="1" max="120" required value={person(s.tripSeatId).age}
                onChange={(e) => update(s.tripSeatId, { age: e.target.value })} />
              <select value={person(s.tripSeatId).gender} disabled={s.ladiesOnly}
                onChange={(e) => update(s.tripSeatId, { gender: e.target.value })}>
                <option value="MALE">Male</option><option value="FEMALE">Female</option><option value="OTHER">Other</option>
              </select>
            </fieldset>
          ))}
          <h3>Total: {money(total)}</h3>
          <button disabled={action.busy || !picked.length || !boardingPoints.length || !droppingPoints.length}>
            {signedIn ? 'Proceed to pay' : 'Login to book'}
          </button>
          {notice && <p className="error">{notice}</p>}
          <ErrorText text={action.error || error} />
        </form>
      </div>
    </section>
  )
}
