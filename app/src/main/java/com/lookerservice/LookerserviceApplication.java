package com.lookerservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;

/** Beans are named after their full class name, so that two modules can both have a class such as SignOut. */
@SpringBootApplication(nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class)
public class LookerserviceApplication {

	public static void main(String[] args) {
		SpringApplication.run(LookerserviceApplication.class, args);
	}

}
