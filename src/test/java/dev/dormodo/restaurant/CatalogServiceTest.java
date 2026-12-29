package dev.dormodo.restaurant;

import dev.dormodo.restaurant.domain.dtos.Catalog.*;
import dev.dormodo.restaurant.domain.entities.*;
import dev.dormodo.restaurant.repositories.RestaurantRepository;
import dev.dormodo.restaurant.services.*;
import org.junit.jupiter.api.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogServiceTest {
    final RestaurantRepository repository = mock(RestaurantRepository.class);
    final CatalogService service = new CatalogService(repository, mock(PhotoService.class));
    final RestaurantInput input = new RestaurantInput(" Nile ","Egyptian",null,
            Address.builder().city("Cairo").build(),null,new Coordinates(0d,31d),List.of());
    final Jwt owner = token("owner"), guest = token("guest");

    static Jwt token(String subject) {
        return Jwt.withTokenValue("test").header("alg","test").subject(subject).build();
    }

    @BeforeEach void setup() {
        when(repository.save(any(Restaurant.class))).thenAnswer(call -> {
            Restaurant r = call.getArgument(0);
            r.setId("1");
            when(repository.findById("1")).thenReturn(Optional.of(r));
            return r;
        });
        service.write(null,input,owner);
    }

    @Test void restrictRestaurantChanges() {
        assertEquals("Nile",service.get("1").getName());
        assertEquals(403,assertThrows(ResponseStatusException.class,
                () -> service.write("1",input,guest)).getStatusCode().value());
        assertThrows(ResponseStatusException.class,()->service.delete("1",guest));
        verify(repository,never()).delete(any());
        service.delete("1",owner);
        var expected = service.get("1");
        verify(repository).delete(expected);
    }

    @Test void reviewsAreOwnedByTheirAuthors() {
        var body = new ReviewInput("Nice",4,null);
        var entry = service.review("1",null,body,guest);
        assertThrows(ResponseStatusException.class,()->service.review("1",entry.id(),body,owner));
        assertThrows(ResponseStatusException.class,()->service.deleteReview("1",entry.id(),owner));
        service.review("1",entry.id(),new ReviewInput("Great",5,null),guest);
        assertEquals(5f,service.get("1").getAverageRating());
        service.deleteReview("1",entry.id(),guest);
        assertEquals(0f,service.get("1").getAverageRating());
    }

    @Test void paginateByRating() {
        service.review("1",null,new ReviewInput("Good",4,null),guest);
        service.review("1",null,new ReviewInput("OK",3,null),owner);
        assertEquals(3.5f,service.get("1").getAverageRating());
        var page = service.reviews("1","rating,desc",2,1);
        assertEquals(3,page.content().getFirst().rating());
        assertTrue(page.last());
        assertThrows(ResponseStatusException.class,()->service.reviews("1","rating,desc",0,1));
        assertThrows(ResponseStatusException.class,()->service.reviews("1","unknown",1,1));
    }
}
