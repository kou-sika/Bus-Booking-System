import React, { useEffect, useState } from 'react'
import { api } from '../api.js'
import { Badge, ErrorText, money, useAction, useLoad, when, go } from '../ui.jsx'

function loadRazorpay() {
  if (window.Razorpay) return Promise.resolve()
  return new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src = 'https://checkout.razorpay.com/v1/checkout.js'
    script.onload = resolve
    script.onerror = () => { script.remove(); reject(new window.Error('Could not load the payment window')) }
    document.body.appendChild(script)
  })
}

export default function Checkout({ bookingId }) {
  const { data: booking, error, reload } = useLoad(() => api.get('/bookings/' + bookingId), [bookingId])
  const [order, setOrder] = useState(null)
  const [now, setNow] = useState(Date.now())
  const action = useAction()

  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [])

  if (!booking) return error ? <ErrorText text={error} /> : <p>Loading…</p>
  const left = Math.max(0, Math.floor((new Date(booking.expiresAt) - now) / 1000))

  const verify = async (orderId, paymentId, signature) => {
    const result = await api.post('/payments/verify', { orderId, paymentId, signature })
    if (result.status === 'CONFIRMED') go('/bookings')
    else { setOrder(null); reload() }
  }

  const pay = () => action.run(async () => {
    const created = await api.post('/payments/order', { bookingId: booking.id })
    if (created.mode === 'mock') return setOrder(created)
    await loadRazorpay()
    new window.Razorpay({
      key: created.keyId,
      order_id: created.orderId,
      amount: created.amountPaise,
      currency: created.currency,
      name: 'BusGo',
      description: 'Ticket ' + booking.pnr,
      prefill: { contact: booking.contactPhone },
      handler: (r) => action.run(() => verify(r.razorpay_order_id, r.razorpay_payment_id, r.razorpay_signature)),
    }).open()
  })

  return (
    <section className="narrow">
      <h1>Payment</h1>
      <div className="card">
        <p><b>{booking.source} → {booking.destination}</b> <Badge value={booking.status} /></p>
        <p>PNR {booking.pnr} · {when(booking.departureTime)}</p>
        <p>Board at {booking.boardingPoint} ({when(booking.boardingTime)})</p>
        <p>Seats: {booking.passengers.map((p) => p.seatNumber).join(', ')}</p>
        <h2>{money(booking.totalAmount)}</h2>
        {booking.status === 'PENDING_PAYMENT' && left > 0 ? (
          <>
            <p className="muted">Seats held for {Math.floor(left / 60)}:{String(left % 60).padStart(2, '0')}</p>
            {order ? (
              <div className="mock">
                <p><b>Test payment mode</b>: no money moves.</p>
                <button disabled={action.busy}
                  onClick={() => action.run(() => verify(order.orderId, 'pay_mock_' + Date.now(), ''))}>
                  Simulate successful payment
                </button>
                <button className="ghost" onClick={() => setOrder(null)}>Simulate failure</button>
              </div>
            ) : <button disabled={action.busy} onClick={pay}>Pay now</button>}
          </>
        ) : (
          <>
            <p className="muted">{booking.status === 'CONFIRMED' ? 'This booking is paid.'
              : 'The seat hold has ended. If you were charged, a refund request appears under My bookings.'}</p>
            <button onClick={() => go('/bookings')}>My bookings</button>
          </>
        )}
        <ErrorText text={action.error} />
      </div>
    </section>
  )
}
