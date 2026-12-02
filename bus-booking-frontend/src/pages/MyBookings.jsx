import React, { useEffect, useState } from 'react'
import { api } from '../api.js'
import { Badge, ErrorText, label, money, useAction, useLoad, when, go } from '../ui.jsx'

function Ticket({ booking, reload }) {
  const [qr, setQr] = useState('')
  const [refunds, setRefunds] = useState([])
  const action = useAction()

  useEffect(() => {
    let url
    let current = true
    if (booking.status === 'CONFIRMED') {
      api.blob(`/bookings/${booking.id}/qr`)
        .then((blob) => { if (current) { url = URL.createObjectURL(blob); setQr(url) } })
        .catch(() => {})
    } else {
      setQr('')
      api.get(`/bookings/${booking.id}/refunds`).then((r) => current && setRefunds(r)).catch(() => {})
    }
    return () => { current = false; if (url) URL.revokeObjectURL(url) }
  }, [booking.id, booking.status])

  const cancel = () => action.run(async () => {
    let message = 'Cancel this booking?'
    if (booking.status === 'CONFIRMED') {
      const q = await api.get(`/bookings/${booking.id}/refund-quote`)
      message = `Cancel ticket? Refund ${money(q.refundAmount)} (${q.refundPercent}%), charge ${money(q.deduction)}.`
    }
    if (!window.confirm(message)) return
    await api.post(`/bookings/${booking.id}/cancel`, { reason: '' })
    reload()
  })

  const resend = () => action.run(async () => {
    await api.post(`/bookings/${booking.id}/whatsapp`)
    reload()
  })

  const shareText =
    `Bus ticket ${booking.pnr}: ${booking.source} to ${booking.destination}, ${when(booking.departureTime)}, ` +
    `seats ${booking.passengers.map((p) => p.seatNumber).join(', ')}`

  // 1) phone share sheet (includes WhatsApp), 2) WhatsApp link in a new tab, 3) copy the text.
  const share = async () => {
    try {
      if (navigator.share) { await navigator.share({ title: 'Bus ticket', text: shareText }); return }
    } catch (e) {
      if (e?.name === 'AbortError') return // person closed the share sheet
    }
    const url = 'https://api.whatsapp.com/send?text=' + encodeURIComponent(shareText)
    const win = window.open(url, '_blank', 'noopener,noreferrer')
    if (!win) {
      try { await navigator.clipboard.writeText(shareText); window.alert('Ticket details copied. Paste them into WhatsApp.') }
      catch { window.prompt('Copy these ticket details and paste into WhatsApp:', shareText) }
    }
  }

  return (
    <article className="card ticket">
      <div>
        <h3>{booking.source} → {booking.destination} <Badge value={booking.status} /></h3>
        <p>PNR <b>{booking.pnr}</b> · {booking.busName} ({booking.registrationNo})</p>
        <p>{when(booking.departureTime)}</p>
        <p>Board: {booking.boardingPoint}, {when(booking.boardingTime)} · Drop: {booking.droppingPoint}</p>
        <ul>
          {booking.passengers.map((p) => (
            <li key={p.id}>{p.seatNumber}: {p.name}, {p.age} {p.boardedAt && '· boarded ✓'}</li>
          ))}
        </ul>
        <p><b>{money(booking.totalAmount)}</b></p>
        {refunds.map((r) => <p key={r.id}>Refund {money(r.amount)} <Badge value={r.status} /></p>)}
        <div className="actions">
          {booking.status === 'PENDING_PAYMENT' && <button onClick={() => go('/checkout/' + booking.id)}>Pay</button>}
          {booking.status === 'CONFIRMED' && (
            <>
              <button disabled={action.busy} onClick={resend}>Send to WhatsApp</button>
              <button type="button" className="ghost" onClick={share}>Share</button>
              {qr && <a className="button ghost" href={qr} download={booking.pnr + '.png'}>Download QR</a>}
            </>
          )}
          {['PENDING_PAYMENT', 'CONFIRMED'].includes(booking.status) &&
            <button className="danger" disabled={action.busy} onClick={cancel}>Cancel</button>}
        </div>
        {booking.status === 'CONFIRMED' && <p className="muted">WhatsApp: {label(booking.whatsappStatus)}</p>}
        <ErrorText text={action.error} />
      </div>
      {qr && <img src={qr} alt={'QR ticket ' + booking.pnr} />}
    </article>
  )
}

export default function MyBookings() {
  const { data, error, reload } = useLoad(() => api.get('/bookings'))

  // WhatsApp delivery runs in the background, so refresh once shortly after opening.
  useEffect(() => {
    const timer = setTimeout(reload, 4000)
    return () => clearTimeout(timer)
  }, [reload])

  return (
    <section>
      <h1>My bookings</h1>
      <ErrorText text={error} />
      {data && !data.length && <p className="muted">No bookings yet.</p>}
      {data?.map((b) => <Ticket key={b.id} booking={b} reload={reload} />)}
    </section>
  )
}
