package com.example.gasstationmanagement;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GasStationManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(GasStationManagementApplication.class, args);
	}

}
