import {TableArt} from "./dish";
import {Search, ArrowRight} from "lucide-react";

export default function Hero({query, setQuery, submit}:{
  query:string;setQuery:(value:string)=>void;submit:()=>void
}) {
  return <section className="mast">
    <div className="mast-copy">
      <p className="eyebrow">The restaurant guide</p>
      <h1>Find your next<br/><em>favorite table.</em></h1>
      <form role="search" onSubmit={e=>{e.preventDefault();submit();}}>
        <Search size={21} aria-hidden/>
        <input type="search" maxLength={150} value={query} onChange={e=>setQuery(e.target.value)}
          aria-label="Restaurant or cuisine" placeholder="Restaurant or cuisine"/>
        <button>Search <ArrowRight size={17}/></button>
      </form>
    </div>
    <div className="art"><TableArt hero/></div>
  </section>;
}
