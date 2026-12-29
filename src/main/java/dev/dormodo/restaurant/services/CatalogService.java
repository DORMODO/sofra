package dev.dormodo.restaurant.services;

import dev.dormodo.restaurant.domain.dtos.Catalog.*;
import dev.dormodo.restaurant.domain.entities.*;
import dev.dormodo.restaurant.repositories.RestaurantRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import static org.springframework.http.HttpStatus.*;

@Service
@Profile("!photos & !render")
@RequiredArgsConstructor
public class CatalogService {
    private final RestaurantRepository repository;
    private final PhotoService photos;

    public Restaurant get(String id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    private static User actor(Jwt token) {
        String subject = token.getSubject();
        if (subject == null || subject.isBlank()) throw new ResponseStatusException(FORBIDDEN);
        String name = token.getClaimAsString("preferred_username");
        return User.builder().id(subject).name(name == null ? "Reviewer" : name).build();
    }

    private static void checkOwner(User owner, Jwt token) {
        if (!owner.getId().equals(actor(token).getId())) throw new ResponseStatusException(FORBIDDEN);
    }

    private List<Photo> resolvePhotos(List<String> ids, List<Photo> previous) {
        if (ids == null) return previous;
        if (new HashSet<>(ids).size() != ids.size()) throw new ResponseStatusException(BAD_REQUEST);
        List<Photo> result = new ArrayList<>();
        for (String id : ids) {
            if (photos.getPhotoAsResource(id).isEmpty()) throw new ResponseStatusException(BAD_REQUEST,"Unknown photo");
            result.add(previous.stream().filter(p -> id.equals(p.getUrl())).findFirst()
                    .orElseGet(() -> Photo.builder().url(id).uploadDate(now()).build()));
        }
        return result;
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC).withNano(0);
    }

    public RestaurantView write(String id, RestaurantInput body, Jwt jwt) {
        Restaurant r = id == null ? new Restaurant() : get(id);
        if (id == null) {
            r.setCreatedBy(actor(jwt));
            r.setAverageRating(0f);
        } else checkOwner(r.getCreatedBy(),jwt);
        r.setName(body.name().strip());
        r.setCuisineType(body.cuisineType().strip());
        r.setContactInformation(body.contactInformation());
        r.setAddress(body.address());
        r.setOperatingHours(body.operatingHours() == null ? new OperatingHours() : body.operatingHours());
        var point = body.geoLocation();
        r.setGeoLocation(point == null ? null : new GeoPoint(point.latitude(),point.longitude()));
        r.setPhotos(resolvePhotos(body.photoIds(),r.getPhotos()));
        return RestaurantView.from(repository.save(r));
    }

    public void delete(String id, Jwt jwt) {
        Restaurant r = get(id);
        checkOwner(r.getCreatedBy(),jwt);
        repository.delete(r);
    }

    public Review findReview(Restaurant r, String reviewId) {
        return r.getReviews().stream().filter(v -> v.getId().equals(reviewId)).findFirst()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    private void saveRatings(Restaurant r) {
        r.setAverageRating((float) r.getReviews().stream().mapToInt(Review::getRating).average().orElse(0));
        repository.save(r);
    }

    public ReviewView review(String id, String reviewId, ReviewInput body, Jwt jwt) {
        Restaurant r = get(id);
        Review v;
        if (reviewId == null) {
            v = Review.builder().id(UUID.randomUUID().toString()).datePosted(now()).writtenBy(actor(jwt)).build();
            r.getReviews().add(v);
        } else {
            v = findReview(r,reviewId);
            checkOwner(v.getWrittenBy(),jwt);
            v.setLastEdited(now());
        }
        v.setContent(body.content().strip());
        v.setRating(body.rating());
        v.setPhotos(resolvePhotos(body.photoIds(),v.getPhotos()));
        saveRatings(r);
        return ReviewView.from(v);
    }

    public void deleteReview(String id, String reviewId, Jwt jwt) {
        Restaurant r = get(id);
        Review v = findReview(r,reviewId);
        checkOwner(v.getWrittenBy(),jwt);
        r.getReviews().remove(v);
        saveRatings(r);
    }

    public Results<ReviewView> reviews(String id, String sort, int page, int size) {
        return pageReviews(get(id).getReviews(),sort,page,size);
    }

    public static Results<ReviewView> pageReviews(List<Review> reviews, String sort, int page, int size) {
        checkPage(page,size);
        Comparator<Review> order = switch (sort) {
            case "datePosted,desc", "datePosted,asc" -> Comparator.comparing(Review::getDatePosted);
            case "rating,desc", "rating,asc" -> Comparator.comparing(Review::getRating);
            default -> throw new ResponseStatusException(BAD_REQUEST,"Unknown sort");
        };
        if (sort.endsWith(",desc")) order = order.reversed();
        var result = reviews.stream().sorted(order.thenComparing(Review::getId))
                .skip((page-1L)*size).limit(size).map(ReviewView::from).toList();
        return Results.of(result,page,size,reviews.size());
    }

    public static void checkPage(int page,int size) {
        if (page < 1 || size < 1 || size > 100 || (long) page*size > 10000)
            throw new ResponseStatusException(BAD_REQUEST,"Invalid page or size");
    }
}
