package tn.esprit.campusfix.greencampus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class GreenCampusApplication {

    public static void main(String[] args) {
        SpringApplication.run(GreenCampusApplication.class, args);
    }

}
