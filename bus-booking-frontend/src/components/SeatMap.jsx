import React from 'react'
import { label } from '../ui.jsx'

/** Draws seats on a grid from rowNo/colNo; each deck is a separate panel. */
export default function SeatMap({ seats, idOf, classOf, titleOf, disabled, onPick }) {
  const decks = [...new Set(seats.map((s) => s.deck))]
  return (
    <div className="decks">
      {decks.map((deck) => {
        const list = seats.filter((s) => s.deck === deck)
        const columns = Math.max(...list.map((s) => s.colNo)) + 1
        return (
          <div key={deck} className="deck card">
            <h3>{label(deck)} deck <span className="muted">· front ↑</span></h3>
            <div className="seats" style={{ gridTemplateColumns: `repeat(${columns}, 44px)` }}>
              {list.map((s) => (
                <button type="button" key={idOf(s)} title={titleOf(s)} disabled={disabled?.(s)}
                  className={`seat ${s.sleeper ? 'sleeper' : ''} ${classOf(s)}`}
                  style={{ gridRow: s.rowNo + 1, gridColumn: s.colNo + 1 }}
                  onClick={() => onPick(s)}>
                  {s.seatNumber}
                </button>
              ))}
            </div>
          </div>
        )
      })}
    </div>
  )
}
