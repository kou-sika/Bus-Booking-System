import React from 'react'
import { go } from '../ui.jsx'
import { HeroScene, BusScene, RouteScene } from './LandingArt.jsx'
import './landing.css'

const features = [
  ['🎟️', 'Easy booking', 'Pick your route, choose your seat and pay in minutes.'],
  ['💺', 'Live seat map', 'See which seats are free, held or booked in real time.'],
  ['🔒', 'Secure payments', 'Pay online safely and get an instant QR e-ticket.'],
  ['❄️', 'AC & Non-AC buses', 'Seater and sleeper options to fit every budget.'],
]
const steps = [
  ['🔍', 'Search', 'Choose boarding point, destination and travel date.'],
  ['💺', 'Select seats', 'Pick the seats you like from the live seat map.'],
  ['📱', 'Pay & travel', 'Pay online and show your QR ticket when you board.'],
]
const popular = [['Chennai', 'Bengaluru'], ['Coimbatore', 'Chennai'], ['Bengaluru', 'Hyderabad'], ['Madurai', 'Coimbatore']]

export default function Landing({ signedIn }) {
  return (
    <div className="landing lp">
      <section className="lp-hero">
        <HeroScene />
        <div className="lp-wrap lp-hero-text">
          <h1>Your journey starts here</h1>
          <p>Book bus tickets online — fast, safe and hassle-free.</p>
          <div className="actions">
            <button className="lp-pill" onClick={() => go('/search')}>Book a ticket</button>
            {!signedIn && <button className="lp-pill lp-light" onClick={() => go('/register')}>Create account</button>}
          </div>
        </div>
      </section>

      <div className="lp-wrap lp-panel">
        <section className="lp-showcase">
          <BusScene />
          <div>
            <h2>Why travel with <em>BusGo</em></h2>
            <ul className="lp-features">
              {features.map(([icon, title, text]) => (
                <li key={title}>
                  <span className="lp-icon" aria-hidden="true">{icon}</span>
                  <div><h3>{title}</h3><p>{text}</p></div>
                </li>
              ))}
            </ul>
          </div>
        </section>

        <section className="lp-steps">
          <h2>How it works</h2>
          {steps.map(([icon, title, text], i) => (
            <div key={title} className="lp-step">
              <span className="lp-icon" aria-hidden="true">{icon}</span>
              <h3>{i + 1}. {title}</h3>
              <p>{text}</p>
            </div>
          ))}
        </section>

        <section>
          <h2>Popular routes</h2>
          <div className="lp-routes">
            {popular.map(([a, b], i) => (
              <button key={a + b} className="lp-route" onClick={() => go(`/search?from=${a}&to=${b}`)}>
                <RouteScene variant={i} />
                <span><b>{a} → {b}</b><small>View buses</small></span>
              </button>
            ))}
          </div>
        </section>
      </div>

      <footer className="lp-foot">© {new Date().getFullYear()} BusGo · Safe journeys, happy travels</footer>
    </div>
  )
}
