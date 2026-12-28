package fr.bsf.portail;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Échoue exprès : prouve que la CI bloque la fusion (BSF-101). Ne pas fusionner. */
class PreuveCiTest {

    @Test
    void echoueExpres() {
        assertThat(1 + 1).isEqualTo(3);
    }
}
