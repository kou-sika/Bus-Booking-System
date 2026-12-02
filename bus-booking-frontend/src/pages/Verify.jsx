import React, { useEffect, useRef, useState } from 'react'
import { api } from '../api.js'
import { ErrorText, useAction, when } from '../ui.jsx'

const canScan = 'BarcodeDetector' in window

/** Camera scanning uses the browser's BarcodeDetector; paste or a handheld scanner works everywhere. */
function Camera({ onFound, onError }) {
  const video = useRef(null)
  useEffect(() => {
    let stream, timer
    let stopped = false
    async function start() {
      stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } })
      if (stopped) return stream.getTracks().forEach((t) => t.stop())
      video.current.srcObject = stream
      await video.current.play()
      const detector = new window.BarcodeDetector({ formats: ['qr_code'] })
      const scan = async () => {
        const codes = await detector.detect(video.current).catch(() => [])
        if (stopped) return
        if (codes.length) onFound(codes[0].rawValue)
        else timer = setTimeout(scan, 300)
      }
      scan()
    }
    start().catch((e) => !stopped && onError('Camera unavailable: ' + e.message))
    return () => {
      stopped = true
      clearTimeout(timer)
      stream?.getTracks().forEach((t) => t.stop())
    }
  }, [])
  return <video ref={video} muted playsInline />
}

export default function Verify() {
  const [token, setToken] = useState('')
  const [result, setResult] = useState(null)
  const [scanning, setScanning] = useState(false)
  const [cameraError, setCameraError] = useState('')
  const action = useAction()

  const submit = (path, value) => action.run(async () => {
    setResult(null)
    setResult(await api.post('/tickets/' + path, { token: value.trim() }))
  })

  const b = result?.booking
  return (
    <section className="narrow">
      <h1>Verify ticket</h1>
      <div className="card form">
        {canScan
          ? <button type="button" onClick={() => { setCameraError(''); setResult(null); setScanning(!scanning) }}>
              {scanning ? 'Stop camera' : 'Scan with camera'}
            </button>
          : <p className="muted">This browser can't scan from the camera. Use a handheld scanner or paste the code.</p>}
        {scanning && <Camera onError={setCameraError}
          onFound={(value) => { setScanning(false); setToken(value); submit('check', value) }} />}
        <label><span>Ticket code</span>
          <input value={token} onChange={(e) => { setToken(e.target.value); setResult(null) }}
            onKeyDown={(e) => e.key === 'Enter' && token && submit('check', token)} placeholder="BTK1.…" />
        </label>
        <button disabled={action.busy || !token} onClick={() => submit('check', token)}>Check</button>
        <ErrorText text={action.error || cameraError} />
      </div>
      {result && (
        <div className={'card verdict ' + (result.valid ? 'ok' : 'bad')}>
          <h2>{result.valid ? '✓' : '✕'} {result.message}</h2>
          <p>PNR {b.pnr} · {b.source} → {b.destination} · {when(b.departureTime)}</p>
          <p>Boarding: {b.boardingPoint}</p>
          <ul>{b.passengers.map((p) => <li key={p.id}>{p.seatNumber}: {p.name} ({p.age}, {p.gender})</li>)}</ul>
          {result.valid && result.message === 'Valid ticket' &&
            <button disabled={action.busy} onClick={() => submit('board', token)}>Mark as boarded</button>}
        </div>
      )}
    </section>
  )
}
