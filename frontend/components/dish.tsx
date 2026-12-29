import Image from "@/components/authenticated-image";
import type {RestaurantSummary} from "@/domain/domain";
import { useAuth } from "react-oidc-context";

const palettes: Record<string,string> = {
  egyptian:"#f5b764", italian:"#f29a7c", japanese:"#b5c8ae",
  seafood:"#99c9cf", mediterranean:"#f5c9b3", levantine:"#c5bbde"
};
const angles = [0,60,120,180,240,300];

function Herb() {
  return <g fill="#34824e"><path d="M0 0Q-25-1-23-22Q-1-23 0 0M0 0Q-4-20 14-24Q23-4 0 0"/>
    <path d="M-14-14L3 3M0 0L9-16" stroke="#94b950" strokeWidth="2" fill="none"/></g>;
}
function Tomato() {
  return <g><circle r="16" fill="#d73c25"/><circle r="13" fill="#fa6744"/>
    {[0,120,240].map(a=><path key={a} transform={`rotate(${a})`} fill="#ffc473" d="M-6-9Q0-13 6-9L0-3Z"/>)}</g>;
}
function Dish({kind}:{kind:string}) {
  if (kind==="italian") return <g>
    <circle r="110" fill="#df8f3e"/><circle r="105" fill="#fac46e"/><circle r="94" fill="#c94125"/>
    {angles.map(a=><g key={a} transform={`rotate(${a})`}>
      <ellipse cx="9" cy="-63" rx="24" ry="19" fill="#ffedb8"/>
      <g transform="translate(-17 -43)"><Tomato/></g>
      <g transform="translate(15 -69) scale(.63)"><Herb/></g>
      <path stroke="#974824" strokeWidth="2" d="M0 0L-55-95"/>
      <path stroke="#b45a28" strokeWidth="4" strokeLinecap="round" d="M2-101l11 1m-42 4l6-2"/>
    </g>)}<Herb/></g>;
  if(kind==="japanese") return <g>
    {angles.map(a=><g key={a} transform={`rotate(${a}) translate(0 -71)`}>
      <rect x="-29" y="-29" width="58" height="58" rx="21" fill="#153931"/>
      <rect x="-25" y="-25" width="50" height="50" rx="19" fill="#fff"/>
      <rect x="-15" y="-15" width="21" height="27" rx="7" fill="#fc8863"/>
      <ellipse cx="10" cy="4" rx="6" ry="12" fill="#87ac4d"/>
      <path stroke="#fff5db" strokeWidth="3" d="M-14-9L5 4M-14 0L1 11"/>
    </g>)}<circle r="30" fill="#9cbf58"/><Herb/></g>;
  if(kind==="seafood") return <g transform="rotate(-31)">
    <path fill="#326572" d="M-111 0Q-55-79 59-7L89-37V37L59 7Q-55 79-111 0"/>
    <path fill="#65a5a9" d="M-109 1Q-52-39 57 1Q-55 77-109 1"/>
    <circle cx="-78" cy="-4" r="6" fill="#102e30"/>
    {[-45,-20,5].map(x=><path key={x} d={`M${x}-21l16 42`} stroke="#ffeecc" strokeWidth="6"/>)}
    <g transform="translate(0 69)"><Herb/></g>
    <g transform="translate(2 -69)"><Tomato/></g></g>;
  return <g>
    <circle r="100" fill="#edd299"/><circle r="77" fill="#f7bf47"/>
    <circle r="59" fill="#ffe6ad"/>
    {angles.map(a=><g key={a} transform={`rotate(${a})`}>
      <g transform="translate(0 -75)">
        <circle r="29" fill="#91421e"/><circle cy="-3" r="26" fill="#bd6127"/>
        {angles.map(b=><g key={b} transform={`rotate(${b})`}>
          <ellipse cy="18" rx="2" ry="4" fill="#ffce7b" transform="rotate(28 0 18)"/>
          <circle cx="4" cy="10" r="3" fill="#91421e"/></g>)}
      </g>
      <g transform="translate(45 -74) scale(.84)">{a%120===0?<Tomato/>:<Herb/>}</g>
      <circle cy="-29" r="8" fill="#e8ab47"/><circle cy="-32" r="5" fill="#ffda8d"/>
    </g>)}<g transform="translate(2 8) scale(.74)"><Herb/></g></g>;
}

export function TableArt({cuisine="Egyptian", hero=false}:{cuisine?:string;hero?:boolean}) {
  const kind = cuisine.toLowerCase();
  const color = palettes[kind] ?? "#c5d0a2";
  return <svg aria-hidden="true" viewBox="0 0 500 310" preserveAspectRatio="xMidYMid slice" className="h-full w-full">
    {!hero && <rect width="500" height="310" fill={color}/>}
    <g transform="rotate(-19 250 160)" fill={hero?"#e78b56":"#fff8e6"} opacity={hero?1:.45}>
      <rect x="264" y="-140" width="156" height="650" opacity=".46"/>
      {Array.from({length:19},(_,i)=><g key={i}>
        {[0,1,2].map(k=><rect key={k} x={264+k*52+(i%2)*26} y={i*26-75} width="26" height="26"/>)}
      </g>)}
    </g>
    <g transform={hero?"translate(255 151) scale(1.09)":"translate(246 156) scale(.99)"}>
      <circle cx="7" cy="12" r="143" fill="#132c29" opacity=".21"/>
      <circle r="143" fill="#fdf4db"/><circle r="133" fill="none" stroke="#236258" strokeWidth="4"/>
      <circle r="124" fill="none" stroke="#236258" strokeWidth="5" strokeDasharray="2 10"/>
      <circle r="113" fill="#f4e6cb"/><Dish kind={kind}/>
    </g>
    <g transform="translate(61 59) rotate(-18)"><Herb/></g>
    <g transform="translate(72 230) rotate(52)"><Tomato/></g>
    <g transform="translate(430 236) rotate(-40)">
      <path fill="#ffc341" d="M-43 0a43 43 0 0 0 86 0Z"/>
      <path fill="#ffedb2" d="M-36 0a36 36 0 0 0 72 0Z"/>
      <path stroke="#fffaf0" strokeWidth="4" d="M0 0v36M-26 26L0 0L26 26"/>
    </g>
    <g transform="translate(444 78) scale(1.3) rotate(85)"><Herb/></g>
  </svg>;
}

export default function Cover({restaurant}:{restaurant:RestaurantSummary}) {
  const {isAuthenticated} = useAuth();
  const photo = restaurant.photos?.[0]?.url;
  return isAuthenticated && photo
    ? <Image src={`/api/photos/${photo}`} fill alt={restaurant.name} className="object-cover"/>
    : <TableArt cuisine={restaurant.cuisineType}/>;
}
