package dev.dormodo.restaurant.config;

import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("render")
class RenderSecurity {
    @Bean
    SecurityFilterChain preview(HttpSecurity http) throws Exception {
        // Only private demo cookies are writable. The API accepts same-origin JSON writes.
        return http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(c -> c.ignoringRequestMatchers("/api/restaurants/*/reviews","/api/restaurants/*/reviews/mine"))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET,"/**").permitAll()
                        .requestMatchers(HttpMethod.HEAD,"/**").permitAll()
                        .requestMatchers(HttpMethod.POST,"/api/restaurants/*/reviews").permitAll()
                        .requestMatchers(HttpMethod.PUT,"/api/restaurants/*/reviews/mine").permitAll()
                        .requestMatchers(HttpMethod.DELETE,"/api/restaurants/*/reviews/mine").permitAll()
                        .anyRequest().denyAll()).build();
    }
}
