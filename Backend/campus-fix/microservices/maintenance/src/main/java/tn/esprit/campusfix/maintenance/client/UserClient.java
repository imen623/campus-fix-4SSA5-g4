package tn.esprit.campusfix.maintenance.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

// "user" correspond au spring.application.name du microservice User
@FeignClient(name = "user")
public interface UserClient {

    @GetMapping("/users/me")
    CurrentUser getCurrentUser(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CurrentUser(Long id) {}

    // On utilise "/users/{id}" car le contrôleur du User Service est mappé sur "/users"
    @GetMapping("/users/{id}")
    Object getUserById(@PathVariable("id") Long id);
}
