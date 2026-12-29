package dev.dormodo.restaurant;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("render")
@AutoConfigureMockMvc
class RenderCatalogTest {
    @Autowired MockMvc mvc;

    @Test void publicSearch() throws Exception {
        mvc.perform(get("/healthz")).andExpect(status().isOk());
        mvc.perform(get("/api/restaurants?order=rating")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("nori-club"));
        mvc.perform(get("/api/restaurants?order=nearest&latitude=30.062&longitude=31.216&radius=1"))
                .andExpect(jsonPath("$.pageable.totalElements").value(1));
        mvc.perform(get("/api/restaurants?order=nearest")).andExpect(status().isBadRequest());
    }

    @Test void guestReviewsArePrivate() throws Exception {
        String path="/api/restaurants/nori-club/reviews";
        String body="{\"rating\":1,\"content\":\"Test\"}";
        mvc.perform(post(path).contentType("application/json").content(body)
                .header("Origin","https://other.example")).andExpect(status().isForbidden());
        var response=mvc.perform(post(path).contentType("application/json").content(body)
                .header("Host","localhost").header("Origin","http://localhost"))
                .andExpect(status().isCreated()).andReturn().getResponse();
        Cookie cookie=response.getCookie("sofra_nori-club");
        mvc.perform(get(path+"/mine")).andExpect(status().isNotFound());
        mvc.perform(get(path+"/mine").cookie(cookie)).andExpect(jsonPath("$.rating").value(1));
        mvc.perform(delete(path+"/mine").cookie(cookie).header("Host","localhost")
                .header("Origin","http://localhost")).andExpect(status().isNoContent());
    }
}
