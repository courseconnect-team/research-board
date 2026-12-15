package com.courseconnect.researchboard;

import org.springframework.boot.SpringApplication;

public class TestResearchBoardApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(ResearchBoardApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
