package fr.bsf.portail.directory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FakeUserDirectoryTest {

    private final UserDirectory directory = new FakeUserDirectory();

    @Test
    void unIdentifiantInconnuNeBloquePasLAffichage() {
        UUID unknown = UUID.randomUUID();
        assertThat(directory.find(unknown)).isEmpty();
        assertThat(directory.names(List.of(FakeUserDirectory.ALICE, unknown, unknown)))
                .containsEntry(FakeUserDirectory.ALICE, "Alice Martin")
                .containsEntry(unknown, "Compte inconnu")
                .hasSize(2);
    }

    @Test
    void rechercheSansAccentNiMajuscule() {
        assertThat(directory.searchActive(" emilie "))
                .extracting(Person::fullName)
                .containsExactly("Émilie Robert");
        assertThat(directory.searchActive("LEROY")).extracting(Person::fullName).containsExactly("David Leroy");
        assertThat(directory.searchActive("e")).isEmpty();
    }

    @Test
    void unCompteDesactiveNestJamaisPropose() {
        assertThat(directory.find(FakeUserDirectory.BRUNO)).isPresent();
        assertThat(directory.searchActive("bruno")).isEmpty();
        assertThat(directory.activeApprentices("MAALSI"))
                .extracting(Person::fullName)
                .containsExactly("Inès Laurent", "Karim Lefebvre");
    }
}
