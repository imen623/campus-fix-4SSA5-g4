package tn.esprit.campusfix.trainingworkshop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableDiscoveryClient
@EnableFeignClients
@SpringBootApplication
public class TrainingWorkshopApplication {

    public static void main(String[] args) {
        SpringApplication.run(TrainingWorkshopApplication.class, args);
    }
}
