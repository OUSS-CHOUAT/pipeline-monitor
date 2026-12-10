package fr.pipelinemonitor.api.web;

import fr.pipelinemonitor.api.model.PipelineRun;
import fr.pipelinemonitor.api.repository.PipelineRunRepository;
import fr.pipelinemonitor.api.service.StatusService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints de suivi du pipeline : journal des exécutions et état de santé. */
@RestController
@RequestMapping("/api")
public class PipelineRunController {

    private final PipelineRunRepository runs;
    private final StatusService statusService;

    public PipelineRunController(PipelineRunRepository runs, StatusService statusService) {
        this.runs = runs;
        this.statusService = statusService;
    }

    /** GET /api/runs?limit=20 : les dernières exécutions, de la plus récente à la plus ancienne. */
    @GetMapping("/runs")
    public List<PipelineRun> latestRuns(
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit) {
        return runs.findAllByOrderByIdDesc(PageRequest.of(0, limit));
    }

    /** GET /api/runs/42 : le détail d'une exécution. */
    @GetMapping("/runs/{id}")
    public PipelineRun runById(@PathVariable int id) {
        return runs.findById(id)
                .orElseThrow(() -> new NotFoundException("Exécution n°" + id + " introuvable"));
    }

    /** GET /api/status : le pipeline va-t-il bien ? */
    @GetMapping("/status")
    public StatusService.Status status() {
        return statusService.getStatus();
    }
}
