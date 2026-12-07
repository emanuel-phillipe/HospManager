package com.praticamodular.HospManager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication
@EnableMongoRepositories
public class HospManagerApplication {

	public static void main(String[] args) {
		SpringApplication.run(HospManagerApplication.class, args);
	}

}
