package tn.esprit.campusfix.lostfound.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.campusfix.lostfound.client.dto.UserDTO;

// Resolu par Eureka ; integration.user-service.url ne sert qu'a forcer une adresse directe.
@FeignClient(name = "user", url = "${integration.user-service.url:}", configuration = CampusFeignConfiguration.class)
public interface UserClient {

    // Compte User lie au compte Keycloak du jeton relaye
    @GetMapping("/users/me")
    UserDTO getCurrentUser();

    @GetMapping("/users/{id}")
    UserDTO getUserById(@PathVariable("id") Long id);
}
