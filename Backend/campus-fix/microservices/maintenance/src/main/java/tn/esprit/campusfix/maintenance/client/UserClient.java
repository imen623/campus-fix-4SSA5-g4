package tn.esprit.campusfix.maintenance.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// "user" correspond au spring.application.name du microservice User
@FeignClient(name = "user")
public interface UserClient {

    // On utilise "/users/{id}" car le contrôleur du User Service est mappé sur "/users"
    @GetMapping("/users/{id}")
    Object getUserById(@PathVariable("id") Long id);
}