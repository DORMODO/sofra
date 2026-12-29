package dev.dormodo.restaurant.controllers;

import dev.dormodo.restaurant.domain.dtos.Catalog.*;
import dev.dormodo.restaurant.services.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
@Profile("!photos")
public class RestaurantController {
    private final CatalogService service;
    private final RestaurantSearch search;

    @GetMapping
    Results<RestaurantView> search(@RequestParam(defaultValue="") String q,
            @RequestParam(defaultValue="0") double minRating,
            @RequestParam(required=false) Double latitude, @RequestParam(required=false) Double longitude,
            @RequestParam(required=false) Double radius, @RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size) {
        return search.search(q,minRating,latitude,longitude,radius,page,size);
    }

    @GetMapping("/{id}")
    RestaurantView get(@PathVariable String id) {
        return RestaurantView.from(service.get(id));
    }

    @PostMapping
    @ResponseStatus(CREATED)
    @SecurityRequirement(name="bearer")
    RestaurantView create(@Valid @RequestBody RestaurantInput body, @AuthenticationPrincipal Jwt jwt) {
        return service.write(null,body,jwt);
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name="bearer")
    RestaurantView update(@PathVariable String id, @Valid @RequestBody RestaurantInput body,
                          @AuthenticationPrincipal Jwt jwt) {
        return service.write(id,body,jwt);
    }

    @DeleteMapping("/{id}")
    @SecurityRequirement(name="bearer")
    @ResponseStatus(NO_CONTENT)
    void delete(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        service.delete(id,jwt);
    }

    @GetMapping("/{id}/reviews")
    Results<ReviewView> reviews(@PathVariable String id, @RequestParam(defaultValue="datePosted,desc") String sort,
            @RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="20") int size) {
        return service.reviews(id,sort,page,size);
    }

    @GetMapping("/{id}/reviews/{reviewId}")
    ReviewView review(@PathVariable String id, @PathVariable String reviewId) {
        return ReviewView.from(service.findReview(service.get(id),reviewId));
    }

    @PostMapping("/{id}/reviews")
    @SecurityRequirement(name="bearer")
    @ResponseStatus(CREATED)
    ReviewView createReview(@PathVariable String id, @Valid @RequestBody ReviewInput body,
                            @AuthenticationPrincipal Jwt jwt) {
        return service.review(id,null,body,jwt);
    }

    @PutMapping("/{id}/reviews/{reviewId}")
    @SecurityRequirement(name="bearer")
    ReviewView updateReview(@PathVariable String id, @PathVariable String reviewId,
                            @Valid @RequestBody ReviewInput body, @AuthenticationPrincipal Jwt jwt) {
        return service.review(id,reviewId,body,jwt);
    }

    @DeleteMapping("/{id}/reviews/{reviewId}")
    @SecurityRequirement(name="bearer")
    @ResponseStatus(NO_CONTENT)
    void deleteReview(@PathVariable String id, @PathVariable String reviewId, @AuthenticationPrincipal Jwt jwt) {
        service.deleteReview(id,reviewId,jwt);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, org.springframework.data.elasticsearch.VersionConflictException.class})
    @ResponseStatus(CONFLICT)
    void conflict() {}
}
