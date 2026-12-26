package tn.esprit.campusfix.event.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.campusfix.event.client.dto.ClubDTO;

/**
 * Client Feign pour communiquer avec le microservice Club enregistré dans Eureka sous le nom "club".
 */
@FeignClient(name = "club")
public interface ClubClient {

    /**
     * Récupère un club par son identifiant.
     *
     * @param id Identifiant du club
     * @return DTO du club
     */
    @GetMapping("/api/clubs/{id}")
    ClubDTO getClubById(@PathVariable("id") Long id);
}
