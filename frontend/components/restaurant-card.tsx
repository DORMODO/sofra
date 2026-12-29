import Link from "next/link";
import {ArrowUpRight, MapPin, Star} from "lucide-react";
import Cover from "./dish";
import {RestaurantSummary} from "@/domain/domain";

export default function RestaurantCard({restaurant:r}:{restaurant:RestaurantSummary}) {
  return <Link href={`/restaurants/${r.id}`} className="listing">
    <div className="plate"><Cover restaurant={r}/></div>
    <div className="listing-copy">
      <div className="flex items-center justify-between gap-2">
        <span className="cuisine">{r.cuisineType}</span>
        <span className="flex items-center gap-1 text-sm font-bold">
          <Star size={15} fill="#f2b232" color="#d88b17"/>
          {r.totalReviews ? <>{r.averageRating?.toFixed(1)} <small>({r.totalReviews})</small></> : "New"}
        </span>
      </div>
      <h3>{r.name}<ArrowUpRight size={21}/></h3>
      <p><MapPin size={15}/>{[r.address.streetName,r.address.city].filter(Boolean).join(", ")}</p>
    </div>
  </Link>;
}
