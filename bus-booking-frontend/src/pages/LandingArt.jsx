import React from 'react'

// Original flat illustrations used only by the landing page.
const Pine = ({ x, y, s = 1, c = '#12405c' }) => (
  <g transform={`translate(${x} ${y}) scale(${s})`}>
    <rect x="-4" y="-14" width="8" height="18" fill="#0b2c40" />
    <path d="M0-150L26-100H14L38-60H22L48-12H-48L-22-60H-38L-14-100H-26Z" fill={c} />
  </g>
)

const Leafy = ({ x, y, s = 1, c = '#f59e1b' }) => (
  <g transform={`translate(${x} ${y}) scale(${s})`}>
    <path d="M0-140C34-112 46-70 34-42C24-18-24-18-34-42C-46-70-34-112 0-140Z" fill={c} />
    <path d="M0-100V8M0-50L18-70M0-34L-18-54" stroke="#7a4310" strokeWidth="5" fill="none" strokeLinecap="round" />
  </g>
)

// Side view of a bus, 520 x 200, wheels resting on y = 200.
const SideBus = () => (
  <g>
    <ellipse cx="262" cy="200" rx="262" ry="9" fill="#0b2c40" opacity=".22" />
    <rect x="60" y="0" width="330" height="22" rx="11" fill="#d98a0b" />
    <path d="M22 16H442Q492 18 506 68L518 128V164Q518 178 502 178H20Q4 178 4 162V36Q4 16 22 16Z" fill="#fbb21f" />
    <path d="M4 128H518V164Q518 178 502 178H20Q4 178 4 162Z" fill="#e8940c" />
    {[24, 92, 160, 228].map((x) => <rect key={x} x={x} y="36" width="60" height="68" rx="8" fill="#163e63" />)}
    {[24, 92, 160, 228].map((x) => <path key={x} d={`M${x + 8} 98L${x + 38} 42H${x + 52}L${x + 22} 98Z`} fill="#fff" opacity=".16" />)}
    <rect x="298" y="36" width="76" height="136" rx="6" fill="#163e63" />
    <path d="M336 36V172" stroke="#fbb21f" strokeWidth="5" />
    <path d="M388 36H444Q480 38 492 78L500 114H388Z" fill="#163e63" />
    <path d="M402 106L440 44H458L420 106Z" fill="#fff" opacity=".18" />
    <rect x="24" y="112" width="256" height="8" rx="4" fill="#fff" />
    <rect x="496" y="136" width="20" height="14" rx="4" fill="#fff6d5" />
    <rect x="4" y="132" width="9" height="22" rx="3" fill="#d8232a" />
    {[100, 424].map((x) => (
      <g key={x}>
        <circle cx={x} cy="174" r="34" fill="#0d2233" />
        <circle cx={x} cy="174" r="17" fill="#c9d6e2" />
        <circle cx={x} cy="174" r="6" fill="#0d2233" />
      </g>
    ))}
  </g>
)

export const HeroScene = () => (
  <svg className="lp-scene" viewBox="0 0 1200 600" preserveAspectRatio="xMidYMax slice" aria-hidden="true">
    <rect width="1200" height="600" fill="#a9d3e8" />
    <g fill="#fff" opacity=".7">
      <rect x="110" y="62" width="170" height="22" rx="11" /><rect x="160" y="44" width="76" height="30" rx="15" />
      <rect x="990" y="96" width="150" height="20" rx="10" /><rect x="1030" y="78" width="66" height="30" rx="15" />
    </g>
    <path d="M180 430L520 120L640 220L760 60L1200 430Z" fill="#5f93b3" />
    <path d="M760 60L866 149L826 142L806 176L772 134L736 168L712 120ZM520 120L592 180L556 174L534 204L508 166L466 169Z" fill="#fff" />
    <path d="M0 430V250L170 170L420 360L610 270L840 420L1040 250L1200 330V430Z" fill="#35708f" />
    <path d="M0 400Q200 320 430 390T860 380T1200 370V600H0Z" fill="#1d5373" />
    <path d="M644 372Q700 372 690 404Q676 446 540 600H1200Q1010 500 790 420Q712 392 700 372Z" fill="#33485c" />
    <path d="M668 374Q702 384 696 406Q690 470 820 600" stroke="#fff" strokeWidth="5" strokeDasharray="22 18" fill="none" />
    <path d="M644 372Q700 372 690 404Q676 446 540 600M700 372Q712 392 790 420Q1010 500 1200 600" stroke="#dce9f1" strokeWidth="5" fill="none" />
    <Pine x="560" y="420" s=".7" /><Pine x="610" y="400" s=".5" /><Pine x="850" y="420" s=".8" />
    <Leafy x="500" y="450" s=".8" /><Pine x="1150" y="470" s="1.6" /><Leafy x="1080" y="490" s="1.2" />
    <Pine x="60" y="590" s="1.9" c="#0f344c" /><Leafy x="190" y="610" s="1.3" c="#e8870e" /><Pine x="330" y="620" s="1.2" c="#0f344c" />
    <Pine x="460" y="570" s=".9" /><Pine x="1180" y="640" s="2" c="#0f344c" />
    {/* small car on the far lane */}
    <g transform="translate(630 438)">
      <ellipse cx="32" cy="46" rx="40" ry="6" fill="#0b2c40" opacity=".3" />
      <path d="M8 18L16 3Q18 0 22 0H44Q48 0 50 3L58 18Q66 20 66 28V38H0V28Q0 20 8 18Z" fill="#fff" />
      <path d="M15 17L21 6H45L51 17Z" fill="#163e63" />
      <path d="M4 38h12v8H4zM50 38h12v8H50z" fill="#0d2233" />
      <path d="M6 26h12v5H6zM48 26h12v5H48z" fill="#fbb21f" />
    </g>
    {/* front view of the approaching bus */}
    <g transform="translate(790 262)">
      <ellipse cx="122" cy="238" rx="140" ry="13" fill="#0b2c40" opacity=".35" />
      <path d="M18 206h38v32H18zM188 206h38v32h-38z" fill="#0d2233" />
      <path d="M200 18L262 36Q278 42 278 60V190L226 216Z" fill="#e8940c" />
      <path d="M236 52L266 60V128L236 138Z" fill="#163e63" />
      <rect x="6" y="14" width="226" height="204" rx="24" fill="#fbb21f" />
      <rect x="46" y="0" width="146" height="22" rx="10" fill="#d98a0b" />
      <rect x="54" y="26" width="130" height="22" rx="5" fill="#0d2233" />
      <text x="119" y="42" textAnchor="middle" fontSize="15" fontWeight="800" fill="#ffd36a">BusGo</text>
      <rect x="20" y="56" width="198" height="92" rx="10" fill="#163e63" />
      <path d="M119 56V148" stroke="#fbb21f" strokeWidth="4" />
      <path d="M36 142L84 62H108L60 142Z" fill="#fff" opacity=".18" />
      <rect x="22" y="170" width="38" height="18" rx="9" fill="#fff6d5" />
      <rect x="178" y="170" width="38" height="18" rx="9" fill="#fff6d5" />
      <path d="M78 172H160M78 184H160" stroke="#a96a05" strokeWidth="4" strokeLinecap="round" />
      <path d="M6 64H-14V98M232 64H252V90" stroke="#0d2233" strokeWidth="7" fill="none" strokeLinecap="round" />
    </g>
  </svg>
)

export const BusScene = () => (
  <svg className="lp-bus" viewBox="0 0 680 360" role="img" aria-label="Illustration of a yellow bus on a city flyover">
    <circle cx="330" cy="190" r="165" fill="#dcedf7" />
    <g fill="#b3d3e8">
      <path d="M70 290V170h46v120zM124 290V130h38l12 20v140zM470 290V150h40v140zM518 290V105l24-20l24 20v185zM576 290V190h44v100z" />
    </g>
    <path d="M0 250Q120 190 240 250T500 236T680 240V300H0Z" fill="#7fb0cc" />
    <Pine x="52" y="292" s=".8" c="#2c6685" /><Pine x="630" y="296" s="1.25" /><Pine x="580" y="296" s=".7" c="#2c6685" />
    <rect y="292" width="680" height="24" rx="6" fill="#33485c" />
    <path d="M20 304H660" stroke="#fff" strokeWidth="3" strokeDasharray="26 20" />
    <path d="M90 316h30l8 44H82zM520 316h30l8 44h-46z" fill="#5a768c" />
    <g transform="translate(70 100)"><SideBus /></g>
  </svg>
)

const skies = ['#bfe0f0', '#ffe0ad', '#cbd9f5', '#bde5dc']

export const RouteScene = ({ variant }) => (
  <svg viewBox="0 0 320 160" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
    <rect width="320" height="160" fill={skies[variant % 4]} />
    <circle cx={[258, 62, 270, 50][variant % 4]} cy="38" r="18" fill="#fff" opacity=".85" />
    {variant % 2 === 0
      ? <path d="M0 130L80 48L140 108L210 34L320 130Z" fill="#4d85a6" />
      : <path d="M20 130V70h34v60zM62 130V45h30v85zM200 130V58h38v72zM246 130V82h44v48z" fill="#6d9cba" />}
    <path d="M0 122Q80 94 170 120T320 110V160H0Z" fill="#1d5373" />
    <Pine x="30" y="136" s=".5" /><Pine x="292" y="134" s=".6" c="#0f344c" /><Leafy x="262" y="138" s=".45" />
    <rect y="136" width="320" height="24" fill="#33485c" />
    <path d="M0 150H320" stroke="#fff" strokeWidth="2" strokeDasharray="14 12" />
    <g transform="translate(92 92) scale(.26)"><SideBus /></g>
  </svg>
)
