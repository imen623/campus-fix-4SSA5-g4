package tn.esprit.campusfix.intervention.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RappelsConfig {
    @Bean
    Clock interventionClock() {
        return Clock.system(ZoneId.of("Africa/Tunis"));
    }
}
