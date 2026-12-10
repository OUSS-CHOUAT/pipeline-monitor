package fr.pipelinemonitor.api;

import fr.pipelinemonitor.api.service.StatusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Test d'intégration : démarre toute l'application sur une vraie base PostgreSQL
 * dont les tables ont été créées par schema.sql (côté Python).
 *
 * Au démarrage, Hibernate vérifie (ddl-auto=validate) que les classes Java correspondent
 * aux tables : si quelqu'un modifie schema.sql sans modifier le Java, ce test échoue.
 *
 * Il ne s'exécute que si la variable d'environnement INTEGRATION_DB est définie (en CI).
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "INTEGRATION_DB", matches = "true")
class SchemaIntegrationTest {

    @Autowired
    private StatusService statusService;

    @Test
    void application_demarre_et_lit_la_base() {
        StatusService.Status status = statusService.getStatus();

        assertThat(status).isNotNull();
        assertThat(status.dataRows()).isGreaterThanOrEqualTo(0);
    }
}
