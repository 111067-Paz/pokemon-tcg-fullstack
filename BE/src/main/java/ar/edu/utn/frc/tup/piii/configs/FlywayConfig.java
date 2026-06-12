package ar.edu.utn.frc.tup.piii.configs;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class FlywayConfig {

    @Bean
    public Flyway flyway(DataSource dataSource,
                          @Value("${spring.flyway.enabled:true}") boolean enabled,
                          @Value("${spring.flyway.locations:classpath:db/migration}") String locations) {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations(locations)
                .baselineVersion("2")
                .baselineOnMigrate(true)
                .load();
        if (enabled) {
            flyway.repair();
            flyway.migrate();
        }
        return flyway;
    }
}
