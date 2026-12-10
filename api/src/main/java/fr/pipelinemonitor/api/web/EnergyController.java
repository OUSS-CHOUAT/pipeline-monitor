package fr.pipelinemonitor.api.web;

import fr.pipelinemonitor.api.model.EnergyData;
import fr.pipelinemonitor.api.repository.EnergyDataRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

/** Endpoints d'accès aux données énergétiques. */
@RestController
@RequestMapping("/api/energy")
public class EnergyController {

    /** On limite la période demandée pour ne pas renvoyer des dizaines de milliers de lignes. */
    static final Duration MAX_RANGE = Duration.ofDays(31);
    static final Duration DEFAULT_RANGE = Duration.ofHours(24);

    private final EnergyDataRepository energy;

    public EnergyController(EnergyDataRepository energy) {
        this.energy = energy;
    }

    /**
     * GET /api/energy?from=2026-12-01T00:00:00Z&to=2026-12-02T00:00:00Z
     * Sans paramètre : les dernières 24 heures disponibles.
     */
    @GetMapping
    public List<EnergyData> range(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to) {
        if (to == null) {
            to = energy.findTopByOrderByDateHeureDesc()
                    .map(EnergyData::getDateHeure)
                    .orElse(OffsetDateTime.now());
        }
        if (from == null) {
            from = to.minus(DEFAULT_RANGE);
        }
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("'from' doit être avant 'to'");
        }
        if (Duration.between(from, to).compareTo(MAX_RANGE) > 0) {
            throw new IllegalArgumentException("Période trop longue : 31 jours maximum");
        }
        return energy.findByDateHeureBetweenOrderByDateHeureAsc(from, to);
    }

    /** GET /api/energy/latest : la mesure la plus récente. */
    @GetMapping("/latest")
    public EnergyData latest() {
        return energy.findTopByOrderByDateHeureDesc()
                .orElseThrow(() -> new NotFoundException("Aucune donnée en base"));
    }
}
