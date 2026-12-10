package fr.pipelinemonitor.api.service;

import fr.pipelinemonitor.api.model.EnergyData;
import fr.pipelinemonitor.api.model.PipelineRun;
import fr.pipelinemonitor.api.repository.EnergyDataRepository;
import fr.pipelinemonitor.api.repository.PipelineRunRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

/**
 * Calcule l'état de santé du pipeline : c'est la "logique métier" de l'API.
 * Elle est isolée ici (et non dans le contrôleur) pour pouvoir la tester seule.
 */
@Service
public class StatusService {

    public enum Health { OK, WARNING, KO, UNKNOWN }

    public record Status(
            Health health,
            String message,
            PipelineRun lastRun,
            OffsetDateTime lastSuccessAt,
            OffsetDateTime latestDataAt,
            long dataRows
    ) {}

    private final PipelineRunRepository runs;
    private final EnergyDataRepository energy;
    private final Clock clock;
    private final Duration maxDataAge;

    public StatusService(PipelineRunRepository runs, EnergyDataRepository energy, Clock clock,
                         @Value("${monitor.max-data-age:26h}") Duration maxDataAge) {
        this.runs = runs;
        this.energy = energy;
        this.clock = clock;
        this.maxDataAge = maxDataAge;
    }

    public Status getStatus() {
        PipelineRun lastRun = runs.findTopByOrderByIdDesc().orElse(null);
        OffsetDateTime lastSuccessAt = runs.findTopByStatusOrderByIdDesc("success")
                .map(PipelineRun::getFinishedAt).orElse(null);
        OffsetDateTime latestDataAt = energy.findTopByOrderByDateHeureDesc()
                .map(EnergyData::getDateHeure).orElse(null);
        long dataRows = energy.count();

        Health health;
        String message;
        if (lastRun == null) {
            health = Health.UNKNOWN;
            message = "Le pipeline n'a encore jamais été exécuté.";
        } else if ("failed".equals(lastRun.getStatus())) {
            health = Health.KO;
            message = "La dernière exécution a échoué : " + lastRun.getErrorMessage();
        } else if (latestDataAt == null || isTooOld(latestDataAt)) {
            health = Health.WARNING;
            message = "Les données ont plus de " + maxDataAge.toHours() + " h : le pipeline ne tourne plus ?";
        } else {
            health = Health.OK;
            message = "Tout fonctionne.";
        }
        return new Status(health, message, lastRun, lastSuccessAt, latestDataAt, dataRows);
    }

    private boolean isTooOld(OffsetDateTime latestDataAt) {
        return Duration.between(latestDataAt.toInstant(), clock.instant()).compareTo(maxDataAge) > 0;
    }
}
