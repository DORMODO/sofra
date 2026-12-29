"use client";

import {useRef, useState} from "react";
import {LocateFixed, Star, ArrowDownUp} from "lucide-react";
import type {RestaurantSearchParams as Filters} from "@/domain/domain";
import Hero from "./hero";

export default function RestaurantSearch({filters, search, count}:{
  filters:Filters; search:(params:Filters)=>void; count?:number
}) {
  const [query,setQuery] = useState("");
  const [message,setMessage] = useState("");
  const pending = useRef(0);
  function apply(next:Filters) {
    ++pending.current;
    setMessage("");
    search(next);
  }
  function nearby() {
    if(filters.radius) return apply({q:filters.q,minRating:filters.minRating,
      order:filters.order==="nearest"?"relevance":filters.order});
    if(!navigator.geolocation) return setMessage("Location unavailable.");
    const id = ++pending.current;
    setMessage("Finding your location…");
    navigator.geolocation.getCurrentPosition(({coords})=>{
      if(id===pending.current) apply({...filters,latitude:coords.latitude,longitude:coords.longitude,
        radius:20,order:"nearest"});
    },()=>{if(id===pending.current) setMessage("Location unavailable. Check your browser permissions.");},
    {timeout:10000});
  }
  return <>
    <Hero query={query} setQuery={setQuery} submit={()=>{
      apply({...filters,q:query.trim()});
      document.getElementById("explore")?.scrollIntoView({block:"start"});
    }}/>
    <section id="explore" className="explore">
      <div className="section-title">
        <h2>Explore restaurants</h2>
        <span aria-live="polite">{count != null && count}</span>
      </div>
      <div className="filters">
        <button onClick={nearby} aria-pressed={!!filters.radius}><LocateFixed size={16}/>
          {filters.radius?"Within 20 km":"Near me"}</button>
        {[3,4,4.5].map(n=><button key={n} aria-pressed={filters.minRating===n}
          onClick={()=>apply({...filters,minRating:filters.minRating===n?undefined:n})}>
          <Star size={14} fill="currentColor"/>{n}+</button>)}
        <label><ArrowDownUp size={15}/><select aria-label="Sort restaurants" value={filters.order??"relevance"}
          onChange={e=>apply({...filters,order:e.target.value as Filters["order"]})}>
          <option value="relevance">Relevance</option><option value="rating">Top rated</option>
          {filters.radius && <option value="nearest">Nearest</option>}
        </select></label>
      </div>
    </section>
    {message && <p className="mb-5" role="status">{message}</p>}
    {(filters.q || filters.radius || filters.minRating || filters.order==="rating") &&
      <div className="mb-5 flex gap-4 flex-wrap text-sm">
        {filters.q && <span className="break-all">Results for “{filters.q}”</span>}
        <button className="underline" onClick={()=>{setQuery("");apply({});}}>Clear all</button>
      </div>}
  </>;
}
