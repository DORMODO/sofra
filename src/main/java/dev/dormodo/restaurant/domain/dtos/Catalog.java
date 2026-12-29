package dev.dormodo.restaurant.domain.dtos;

import dev.dormodo.restaurant.domain.entities.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;

public final class Catalog {
    private Catalog() {}

    public record Coordinates(@NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
                              @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude) {}

    public record RestaurantInput(@NotBlank @Size(max=140) String name,
                                  @NotBlank @Size(max=80) String cuisineType,
                                  @Size(max=180) String contactInformation,
                                  @NotNull @Valid Address address,
                                  @Valid OperatingHours operatingHours,
                                  @Valid Coordinates geoLocation,
                                  @Size(max=8) List<@NotBlank String> photoIds) {}

    public record ReviewInput(@NotBlank @Size(max=3000) String content,
                              @NotNull @Min(1) @Max(5) Integer rating,
                              @Size(max=8) List<@NotBlank String> photoIds) {}

    public record Author(String id, String username) {}
    public record ReviewView(String id, String content, int rating, LocalDateTime datePosted,
                             LocalDateTime lastEdited, List<Photo> photos, Author writtenBy) {
        public static ReviewView from(Review r) {
            return new ReviewView(r.getId(),r.getContent(),r.getRating(),r.getDatePosted(),
                    r.getLastEdited(),r.getPhotos(),new Author(r.getWrittenBy().getId(),r.getWrittenBy().getName()));
        }
    }

    public record RestaurantView(String id, String name, String cuisineType, String contactInformation,
                                 Address address, OperatingHours operatingHours, Coordinates geoLocation,
                                 List<Photo> photos, String ownerId, float averageRating, int totalReviews) {
        public static RestaurantView from(Restaurant r) {
            var point = r.getGeoLocation();
            return new RestaurantView(r.getId(),r.getName(),r.getCuisineType(),r.getContactInformation(),
                    r.getAddress(),r.getOperatingHours(),point == null ? null : new Coordinates(point.getLat(),point.getLon()),
                    r.getPhotos(),r.getCreatedBy().getId(),r.getAverageRating(),r.getReviews().size());
        }
    }
    public record Metadata(int pageNumber, int size, long totalElements, int totalPages) {}
    public record Results<T>(List<T> content, Metadata pageable, int totalPages, boolean first, boolean last) {
        public static <T> Results<T> of(List<T> content, int page, int size, long count) {
            int pages = (int)Math.ceil((double) count / size);
            return new Results<>(content,new Metadata(page,size,count,pages),pages,page == 1,page >= pages);
        }
    }
}
