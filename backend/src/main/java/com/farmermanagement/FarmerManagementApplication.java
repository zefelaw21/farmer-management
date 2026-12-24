package com.farmermanagement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FarmerManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(FarmerManagementApplication.class, args);
	}

}
