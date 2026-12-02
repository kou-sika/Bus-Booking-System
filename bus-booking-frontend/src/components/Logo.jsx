import React from 'react'

export default function Logo() {
  return (
    <span className="logo">
      <svg viewBox="0 0 48 48" width="40" height="40" aria-hidden="true">
        <circle cx="24" cy="24" r="24" fill="#ffb703" />
        <rect x="11" y="10" width="26" height="25" rx="6" fill="#0b1f4d" />
        <rect x="15" y="15" width="18" height="10" rx="2" fill="#fff" />
        <circle cx="17" cy="30" r="2.2" fill="#ffb703" />
        <circle cx="31" cy="30" r="2.2" fill="#ffb703" />
        <path d="M14 35h6v4h-6zM28 35h6v4h-6z" fill="#0b1f4d" />
      </svg>
      <span>Bus<em>Go</em></span>
    </span>
  )
}
