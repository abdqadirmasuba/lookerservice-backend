package com.lookerservice;

import org.springframework.boot.SpringApplication;

public class TestLookerserviceApplication {

	public static void main(String[] args) {
		SpringApplication.from(LookerserviceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
