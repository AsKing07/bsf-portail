package fr.bsf.portail;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Back-end du Portail B-School Factory.
 *
 * <p>BSF-53 : au démarrage, Flyway applique les migrations de {@code src/main/resources/db/migration} avec le
 * compte de migration, puis l'application s'arrête — il n'y a pas encore d'API. Le premier ticket qui en
 * ajoute une (dépôt d'un sujet, BSF-12) ajoutera le serveur web et la sécurité.
 */
@SpringBootApplication
public class PortailApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortailApplication.class, args);
    }
}
