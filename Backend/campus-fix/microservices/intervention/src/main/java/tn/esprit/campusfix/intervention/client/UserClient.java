package tn.esprit.campusfix.intervention.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.campusfix.intervention.dto.TechnicienResponse;

@FeignClient(name = "user")
public interface UserClient {

    @GetMapping("/users/{id}")
    TechnicienResponse retrieveUser(@PathVariable("id") Long id);
}
