package dev.dormodo.restaurant.services;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import dev.dormodo.restaurant.domain.dtos.Catalog.*;
import dev.dormodo.restaurant.domain.entities.Restaurant;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.DistanceUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@Profile("!photos & !render")
@RequiredArgsConstructor
public class RestaurantSearch {
    public enum Order { relevance, rating, nearest }

    private final ElasticsearchOperations operations;

    public Results<RestaurantView> search(String q, double minRating, Double latitude, Double longitude,
                                           Double radius, int page, int size, Order order) {
        CatalogService.checkPage(page,size);
        if (q.length()>150 || !(minRating >= 0 && minRating <= 5))
            throw new ResponseStatusException(BAD_REQUEST);
        var filter = new BoolQuery.Builder();
        if (!q.isBlank()) filter.must(m -> m.multiMatch(mm -> mm.query(q.strip())
                .fields("name^2","cuisineType").fuzziness("AUTO")));
        if (minRating > 0) filter.filter(f -> f.range(r -> r.number(n -> n.field("averageRating").gte(minRating))));
        if (order == Order.nearest || latitude != null || longitude != null || radius != null) {
            if (latitude==null || longitude==null || radius==null || !(Math.abs(latitude)<=90)
                    || !(Math.abs(longitude)<=180) || !(radius>0 && radius<=20040))
                throw new ResponseStatusException(BAD_REQUEST,"Provide valid latitude, longitude and radius in km");
            filter.filter(f -> f.geoDistance(d -> d.field("geoLocation").distance(radius+"km")
                    .location(l -> l.latlon(ll -> ll.lat(latitude).lon(longitude)))));
        }
        var builder = NativeQuery.builder().withQuery(filter.build()._toQuery())
                .withPageable(PageRequest.of(page-1,size)).withTrackTotalHits(true);
        if (order == Order.rating) {
            builder.withSort(s -> s.field(f -> f.field("averageRating").order(SortOrder.Desc)));
        } else if (order == Order.nearest) {
            builder.withSort(s -> s.geoDistance(g -> g.field("geoLocation")
                    .location(l -> l.latlon(ll -> ll.lat(latitude).lon(longitude)))
                    .unit(DistanceUnit.Kilometers).order(SortOrder.Asc)));
        }
        var query = builder.build();
        var hits = operations.search(query,Restaurant.class);
        return Results.of(hits.stream().map(h -> RestaurantView.from(h.getContent())).toList(),
                page,size,hits.getTotalHits());
    }
}
