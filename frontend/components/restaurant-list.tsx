import RestaurantCard from "./restaurant-card";
import type {RestaurantSummary} from "@/domain/domain";
import {Utensils} from "lucide-react";

export default function RestaurantList({loading,restaurants}:{loading:boolean;restaurants:RestaurantSummary[]}) {
  if(loading) return <div className="listings" role="status" aria-label="Loading restaurants">
    {[0,1,2].map(i=><div key={i} className="h-80 rounded-3xl bg-stone-200 animate-pulse"/>)}</div>;
  if(!restaurants.length) return <div className="notice"><Utensils/>
    <h3>No restaurants found</h3><p>Try a different cuisine or clear your filters.</p></div>;
  return <div className="listings">{restaurants.map(r=><RestaurantCard key={r.id} restaurant={r}/>)}</div>;
}
