package com.daengdong.daengdong;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class DaengdongApplication {

	public static void main(String[] args) {
		SpringApplication.run(DaengdongApplication.class, args);
	}

}
