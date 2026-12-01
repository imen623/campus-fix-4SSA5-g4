package tn.esprit.campusfix.intervention;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class InterventionApplication {
    public static void main(String[] args) {
        SpringApplication.run(InterventionApplication.class, args);
    }
}
