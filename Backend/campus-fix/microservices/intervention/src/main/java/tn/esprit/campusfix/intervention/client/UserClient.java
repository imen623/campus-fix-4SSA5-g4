package tn.esprit.campusfix.intervention.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.http.HttpHeaders;
import tn.esprit.campusfix.intervention.dto.TechnicienResponse;
import tn.esprit.campusfix.intervention.dto.TechnicienIdentityResponse;

@FeignClient(name = "user", configuration = UserFeignConfiguration.class)
public interface UserClient {

    @GetMapping("/users/me")
    TechnicienIdentityResponse retrieveCurrentUser(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

    @GetMapping("/users/{id}")
    TechnicienResponse retrieveUser(@PathVariable("id") Long id);

    @GetMapping("/users/{id}")
    TechnicienIdentityResponse retrieveIdentity(@PathVariable("id") Long id,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);
}
