package fr.pipelinemonitor.api.service;

import fr.pipelinemonitor.api.model.EnergyData;
import fr.pipelinemonitor.api.model.PipelineRun;
import fr.pipelinemonitor.api.repository.EnergyDataRepository;
import fr.pipelinemonitor.api.repository.PipelineRunRepository;
import fr.pipelinemonitor.api.service.StatusService.Health;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Test unitaire pur : pas de Spring, pas de base. Les repositories sont remplacés par des "mocks". */
class StatusServiceTest {

    private static final OffsetDateTime NOW = OffsetDateTime.of(2026, 12, 10, 12, 0, 0, 0, ZoneOffset.UTC);

    private PipelineRunRepository runs;
    private EnergyDataRepository energy;
    private StatusService service;

    @BeforeEach
    void setUp() {
        runs = mock(PipelineRunRepository.class);
        energy = mock(EnergyDataRepository.class);
        Clock fixedClock = Clock.fixed(NOW.toInstant(), ZoneOffset.UTC);
        service = new StatusService(runs, energy, fixedClock, Duration.ofHours(26));
    }

    private static PipelineRun run(String status, String error) {
        return new PipelineRun(1, NOW.minusHours(1), NOW.minusHours(1), status, 10, 10, 0, error);
    }

    private void givenLatestData(OffsetDateTime date) {
        when(energy.findTopByOrderByDateHeureDesc()).thenReturn(Optional.of(new EnergyData(date, 60000, 30)));
    }

    @Test
    void inconnu_si_aucune_execution() {
        when(runs.findTopByOrderByIdDesc()).thenReturn(Optional.empty());

        assertThat(service.getStatus().health()).isEqualTo(Health.UNKNOWN);
    }

    @Test
    void ko_si_la_derniere_execution_a_echoue() {
        when(runs.findTopByOrderByIdDesc()).thenReturn(Optional.of(run("failed", "ConnectionError: timeout")));
        givenLatestData(NOW.minusHours(2));

        StatusService.Status status = service.getStatus();

        assertThat(status.health()).isEqualTo(Health.KO);
        assertThat(status.message()).contains("ConnectionError");
    }

    @Test
    void warning_si_les_donnees_sont_trop_anciennes() {
        when(runs.findTopByOrderByIdDesc()).thenReturn(Optional.of(run("success", null)));
        givenLatestData(NOW.minusHours(30));

        assertThat(service.getStatus().health()).isEqualTo(Health.WARNING);
    }

    @Test
    void ok_si_derniere_execution_reussie_et_donnees_recentes() {
        PipelineRun success = run("success", null);
        when(runs.findTopByOrderByIdDesc()).thenReturn(Optional.of(success));
        when(runs.findTopByStatusOrderByIdDesc("success")).thenReturn(Optional.of(success));
        givenLatestData(NOW.minusHours(2));
        when(energy.count()).thenReturn(9637L);

        StatusService.Status status = service.getStatus();

        assertThat(status.health()).isEqualTo(Health.OK);
        assertThat(status.dataRows()).isEqualTo(9637L);
        assertThat(status.lastSuccessAt()).isEqualTo(success.getFinishedAt());
    }
}
