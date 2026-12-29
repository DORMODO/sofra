package dev.dormodo.restaurant.config;

import dev.dormodo.restaurant.domain.entities.*;
import dev.dormodo.restaurant.repositories.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

@Component
@Profile("demo & !photos & !render")
@RequiredArgsConstructor
public class DemoCatalog implements ApplicationRunner {
    private final RestaurantRepository repository;
    @Value("${sofra.index}") String index;

    @Override
    public void run(ApplicationArguments args) {
        if (!"sofra-demo-v1".equals(index) || repository.count() != 0) return;
        repository.saveAll(List.of(
                sample("Baladi House","Egyptian","Zamalek",30.062,31.216,5,5,4),
                sample("Forno Rosso","Italian","Maadi",29.961,31.257,4,5,4),
                sample("Nori Club","Japanese","Dokki",30.038,31.211,5,5,5),
                sample("Lemon & Salt","Seafood","Garden City",30.036,31.231,4,4,4),
                sample("Olive Yard","Mediterranean","Heliopolis",30.088,31.326,3,4,4),
                sample("Sumac Kitchen","Levantine","Downtown",30.049,31.241,5,4,5)
        ));
    }

    public static Restaurant sample(String name,String cuisine,String district,double lat,double lon,int... ratings) {
        var reviews = new ArrayList<Review>();
        var comments = List.of("We shared a few starters. Save room for the house dessert.",
                "Go early for a quiet table by the window.", "The staff helped us choose dishes to share.");
        for (int i=0;i<ratings.length;i++) {
            reviews.add(Review.builder().id("sample-"+i).rating(ratings[i]).content(comments.get(i))
                    .writtenBy(User.builder().id("sample-"+i).name(List.of("Nour","Omar","Maya").get(i)).build())
                    .datePosted(LocalDateTime.of(2026,1,10+i,14,0)).build());
        }
        return Restaurant.builder().name(name).cuisineType(cuisine)
                .address(Address.builder().streetName(district).city("Cairo").country("Egypt").build())
                .geoLocation(new GeoPoint(lat,lon)).operatingHours(new OperatingHours())
                .createdBy(User.builder().id("demo-author").name("Demo").build()).reviews(reviews)
                .averageRating((float)Arrays.stream(ratings).average().orElseThrow()).build();
    }
}
