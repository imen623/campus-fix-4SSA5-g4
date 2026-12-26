package tn.esprit.campusfix.trainingworkshop.client;

import org.springframework.stereotype.Component;

@Component
public class UserClientFallback implements UserClient {

    @Override
    public ExternalUserDto getUserById(Long id) {
        return new ExternalUserDto(
                id,
                "user-" + id,
                "Formateur",
                "CampusFix #" + id,
                "user" + id + "@esprit.tn",
                "FORMATEUR"
        );
    }
}
