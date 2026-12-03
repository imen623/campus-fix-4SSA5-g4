package tn.esprit.campusfix.trainingworkshop.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user", fallback = UserClientFallback.class)
public interface UserClient {

    @GetMapping("/users/{id}")
    ExternalUserDto getUserById(@PathVariable("id") Long id);
}
