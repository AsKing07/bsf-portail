package fr.bsf.portail;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Back-end du Portail B-School Factory.
 *
 * <p>Au démarrage, Flyway applique les migrations de {@code src/main/resources/db/migration} avec le compte de
 * migration, puis l'API écoute avec le compte applicatif. Pour ajouter une route : README, « Ajouter une route ».
 */
@SpringBootApplication
public class PortailApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortailApplication.class, args);
    }

    /** L'heure des règles métier se lit ici, pas par {@code Instant.now()} : un test ou les données fictives la fixent. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
