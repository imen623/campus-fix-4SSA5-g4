package tn.esprit.campusfix.roomresource;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class RoomResourceApplication {

	public static void main(String[] args) {
		SpringApplication.run(RoomResourceApplication.class, args);
	}

}
