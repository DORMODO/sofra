"use client";

import { useState } from "react";
import { Search, Star } from "lucide-react";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";
import { RestaurantSearchParams } from "@/domain/domain";

interface RestaurantSearchProps {
  searchRestaurants: (params: RestaurantSearchParams) => Promise<void>;
}

export default function RestaurantSearch(props: RestaurantSearchProps) {
  const { searchRestaurants } = props;

  const [query, setQuery] = useState("");
  const [minRating, setMinRating] = useState<number | undefined>(undefined);

  const [near, setNear] = useState<RestaurantSearchParams>({});
  const [message, setMessage] = useState("");
  function search(location = near, rating = minRating) {
    return searchRestaurants({q: query, minRating: rating, ...location});
  }
  function handleSearchFormSubmit(e: React.FormEvent) {
    e.preventDefault();
    void search();
  }
  function handleMinRatingFilter(value: number) {
    const rating = value === minRating ? undefined : value;
    setMinRating(rating);
    void searchRestaurants({q: query, minRating: rating, ...near});
  }
  function toggleNearby() {
    if (near.radius) {
      setNear({});
      void search({});
      return;
    }
    if (!navigator.geolocation) return setMessage("Location unavailable.");
    setMessage("Finding your location…");
    navigator.geolocation.getCurrentPosition(({coords}) => {
      const location = {latitude:coords.latitude, longitude:coords.longitude, radius:20};
      setMessage("");
      setNear(location);
      void search(location);
    }, () => setMessage("Location unavailable. Check browser permissions."), {timeout:10000});
  }

  return (
    <div>
      <form onSubmit={handleSearchFormSubmit} className="flex gap-2 mb-4">
        <Input
          type="text"
          placeholder="Search for restaurants..."
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          className="flex-grow"
        />
        <Button type="submit">
          <Search className="mr-2 h-4 w-4" /> Search
        </Button>
      </form>
      <p role="status">{message}</p>
      <div className="flex flex-wrap mb-8 gap-2">
        <Button onClick={toggleNearby} aria-pressed={!!near.radius}
          variant={near.radius ? "default" : "outline"}>
          {near.radius ? "Clear location" : "Within 20 km of me"}
        </Button>
        <Button
          onClick={() => handleMinRatingFilter(2)}
          variant={minRating === 2 ? "default" : "outline"}
        >
          <Star /> 2+
        </Button>

        <Button
          onClick={() => handleMinRatingFilter(3)}
          variant={minRating === 3 ? "default" : "outline"}
        >
          <Star /> 3+
        </Button>

        <Button
          onClick={() => handleMinRatingFilter(4)}
          variant={minRating === 4 ? "default" : "outline"}
        >
          <Star /> 4+
        </Button>
      </div>
    </div>
  );
}
