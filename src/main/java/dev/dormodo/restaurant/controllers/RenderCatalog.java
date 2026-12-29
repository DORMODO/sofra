package dev.dormodo.restaurant.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.dormodo.restaurant.config.DemoCatalog;
import dev.dormodo.restaurant.domain.dtos.Catalog.*;
import dev.dormodo.restaurant.domain.entities.*;
import dev.dormodo.restaurant.services.CatalogService;
import dev.dormodo.restaurant.services.RestaurantSearch.Order;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.*;
import java.util.*;
import java.util.function.ToDoubleFunction;
import static org.springframework.http.HttpStatus.*;

@Controller
@Profile("render")
public class RenderCatalog {
    private record Place(String name,String cuisine,String district,double lat,double lon,int... ratings) {}
    private record Personal(String content,int rating,LocalDateTime date) {}
    public record Input(@NotBlank @Size(max=240) String content,@Min(1) @Max(5) int rating) {}
    private final ObjectMapper mapper;
    private final Map<String,Place> places = new LinkedHashMap<>();

    public RenderCatalog(ObjectMapper mapper) {
        this.mapper=mapper;
        places.put("baladi-house",new Place("Baladi House","Egyptian","Zamalek",30.062,31.216,5,5,4));
        places.put("forno-rosso",new Place("Forno Rosso","Italian","Maadi",29.961,31.257,4,5,4));
        places.put("nori-club",new Place("Nori Club","Japanese","Dokki",30.038,31.211,5,5,5));
        places.put("lemon-salt",new Place("Lemon & Salt","Seafood","Garden City",30.036,31.231,4,4,4));
        places.put("olive-yard",new Place("Olive Yard","Mediterranean","Heliopolis",30.088,31.326,3,4,4));
        places.put("sumac-kitchen",new Place("Sumac Kitchen","Levantine","Downtown",30.049,31.241,5,4,5));
    }

    @GetMapping("/healthz") @ResponseBody
    public String health() { return "ok"; }

    @GetMapping({"/restaurants/{id:[a-z-]+}","/restaurants/{id:[a-z-]+}/review"})
    public String page(@PathVariable String id,HttpServletRequest request) {
        if(!places.containsKey(id)) throw new ResponseStatusException(NOT_FOUND);
        return "forward:/restaurants/"+id+(request.getRequestURI().endsWith("/review")?"/review":"")+".html";
    }

    private static Review personal(Personal p) {
        return Review.builder().id("mine").writtenBy(User.builder().id("mine").name("You").build())
                .datePosted(p.date()).rating(p.rating()).content(p.content()).build();
    }

    private Restaurant read(String id,HttpServletRequest request) {
        var p=places.get(id);
        if(p==null) throw new ResponseStatusException(NOT_FOUND);
        var r=DemoCatalog.sample(p.name,p.cuisine,p.district,p.lat,p.lon,p.ratings);
        r.setId(id);
        if(request.getCookies()!=null) for(var cookie:request.getCookies()) {
            if(!cookie.getName().equals("sofra_"+id)||cookie.getValue().length()>2500) continue;
            try {
                var value=mapper.readValue(Base64.getUrlDecoder().decode(cookie.getValue()),Personal.class);
                if(value!=null && value.date!=null && value.rating>=1 && value.rating<=5 &&
                        value.content!=null && !value.content.isBlank() && value.content.length()<=240) {
                    r.getReviews().add(personal(value));
                    r.setAverageRating((float)r.getReviews().stream().mapToInt(Review::getRating).average().orElseThrow());
                }
            } catch(IOException|IllegalArgumentException ignored) {
                // Invalid browser state is treated as an empty demo.
            }
            break;
        }
        return r;
    }

    private static double distance(double lat,double lon,Coordinates target) {
        double y=Math.sin(Math.toRadians(target.latitude()-lat)/2);
        double x=Math.sin(Math.toRadians(target.longitude()-lon)/2);
        double h=y*y+x*x*Math.cos(Math.toRadians(lat))*Math.cos(Math.toRadians(target.latitude()));
        return 12742*Math.asin(Math.sqrt(Math.min(1,h)));
    }

    @GetMapping("/api/restaurants") @ResponseBody
    public Results<RestaurantView> find(HttpServletRequest request,@RequestParam(defaultValue="") String q,
            @RequestParam(defaultValue="0") double minRating,@RequestParam(defaultValue="relevance") Order order,
            @RequestParam(required=false) Double latitude,@RequestParam(required=false) Double longitude,
            @RequestParam(required=false) Double radius,@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size) {
        CatalogService.checkPage(page,size);
        if(!(minRating>=0 && minRating<=5)||q.length()>150) throw new ResponseStatusException(BAD_REQUEST);
        String term=q.strip().toLowerCase(Locale.ROOT);
        var stream=places.keySet().stream().map(id->RestaurantView.from(read(id,request)))
                .filter(r->r.averageRating()>=minRating && List.of(r.name(),r.cuisineType(),r.address().getStreetName())
                        .stream().anyMatch(f->f.toLowerCase(Locale.ROOT).contains(term)));
        if(order==Order.nearest || latitude!=null || longitude!=null || radius!=null) {
            if(latitude==null||longitude==null||radius==null||!(Math.abs(latitude)<=90 &&
                    Math.abs(longitude)<=180 && radius>0 && radius<=20040)) throw new ResponseStatusException(BAD_REQUEST);
            ToDoubleFunction<RestaurantView> km=r->distance(latitude,longitude,r.geoLocation());
            stream=stream.filter(r->km.applyAsDouble(r)<=radius);
            if(order==Order.nearest) stream=stream.sorted(Comparator.comparingDouble(km));
        }
        if(order==Order.rating) stream=stream.sorted(Comparator.comparingDouble(RestaurantView::averageRating).reversed());
        var rows=stream.toList();
        return Results.of(rows.stream().skip((page-1L)*size).limit(size).toList(),page,size,rows.size());
    }

    @GetMapping("/api/restaurants/{id}") @ResponseBody
    public RestaurantView item(@PathVariable String id,HttpServletRequest request) {
        return RestaurantView.from(read(id,request));
    }

    @GetMapping("/api/restaurants/{id}/reviews") @ResponseBody
    public Results<ReviewView> reviews(@PathVariable String id,HttpServletRequest request,
            @RequestParam(defaultValue="datePosted,desc") String sort,@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="20") int size) {
        return CatalogService.pageReviews(read(id,request).getReviews(),sort,page,size);
    }

    @GetMapping("/api/restaurants/{id}/reviews/{reviewId}") @ResponseBody
    public ReviewView one(@PathVariable String id,@PathVariable String reviewId,HttpServletRequest request) {
        return read(id,request).getReviews().stream().filter(r->r.getId().equals(reviewId)).findFirst()
                .map(ReviewView::from).orElseThrow(()->new ResponseStatusException(NOT_FOUND));
    }

    private String cookie(HttpServletRequest request,String id,String value) {
        if(!places.containsKey(id)) throw new ResponseStatusException(NOT_FOUND);
        String origin=request.getHeader("Origin");
        if(origin==null || !origin.equals(request.getScheme()+"://"+request.getHeader("Host")))
            throw new ResponseStatusException(FORBIDDEN);
        return ResponseCookie.from("sofra_"+id,value).path("/api/restaurants").httpOnly(true)
                .secure(true).sameSite("Lax").maxAge(value.isEmpty()?0:86400).build().toString();
    }

    @PostMapping(value="/api/restaurants/{id}/reviews",consumes="application/json")
    public ResponseEntity<ReviewView> write(@PathVariable String id,@Valid @RequestBody Input input,
            HttpServletRequest request) throws IOException {
        var p=new Personal(input.content.strip(),input.rating,LocalDateTime.now(ZoneOffset.UTC).withNano(0));
        String data=Base64.getUrlEncoder().withoutPadding().encodeToString(mapper.writeValueAsBytes(p));
        return ResponseEntity.status(request.getMethod().equals("POST")?CREATED:OK)
                .header(HttpHeaders.SET_COOKIE,cookie(request,id,data)).body(ReviewView.from(personal(p)));
    }

    @PutMapping(value="/api/restaurants/{id}/reviews/mine",consumes="application/json")
    public ResponseEntity<ReviewView> edit(@PathVariable String id,@Valid @RequestBody Input input,
            HttpServletRequest request) throws IOException {
        one(id,"mine",request);
        return write(id,input,request);
    }

    @DeleteMapping("/api/restaurants/{id}/reviews/mine")
    public ResponseEntity<Void> delete(@PathVariable String id,HttpServletRequest request) {
        one(id,"mine",request);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE,cookie(request,id,"")).build();
    }
}
