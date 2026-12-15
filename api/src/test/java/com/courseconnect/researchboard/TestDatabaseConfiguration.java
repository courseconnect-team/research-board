package com.courseconnect.researchboard;

import java.io.IOException;

import javax.sql.DataSource;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/**
 * A real PostgreSQL 16 for tests: a Testcontainers container when Docker is
 * available (CI), otherwise embedded Postgres binaries, so the suite also runs
 * on machines without Docker.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestDatabaseConfiguration {

	/** Keep in step with the image in docker-compose.yml. */
	static final String IMAGE = "postgres:16-alpine";

	@Bean(destroyMethod = "close")
	TestDatabase testDatabase() throws IOException {
		return DockerClientFactory.instance().isDockerAvailable() ? TestDatabase.container()
				: TestDatabase.embedded();
	}

	@Bean
	DataSource dataSource(TestDatabase db) {
		return db.dataSource();
	}

	public record TestDatabase(DataSource dataSource, AutoCloseable handle) implements AutoCloseable {

		static TestDatabase container() {
			PostgreSQLContainer container = new PostgreSQLContainer(DockerImageName.parse(IMAGE));
			container.start();
			DataSource ds = DataSourceBuilder.create()
				.url(container.getJdbcUrl())
				.username(container.getUsername())
				.password(container.getPassword())
				.build();
			return new TestDatabase(ds, container::stop);
		}

		static TestDatabase embedded() throws IOException {
			EmbeddedPostgres pg = EmbeddedPostgres.start();
			return new TestDatabase(pg.getPostgresDatabase(), pg);
		}

		@Override
		public void close() throws Exception {
			handle.close();
		}
	}
}
