package com.courseconnect.researchboard;

import org.springframework.boot.SpringApplication;

/** Runs the API locally against a throwaway Postgres (container or embedded). */
public class TestResearchBoardApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(ResearchBoardApiApplication::main).with(TestDatabaseConfiguration.class).run(args);
	}

}
