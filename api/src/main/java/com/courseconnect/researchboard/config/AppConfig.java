package com.courseconnect.researchboard.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync // emails are sent off the request thread, after commit
public class AppConfig {

	@Bean
	Clock clock() {
		return Clock.systemDefaultZone();
	}
}
