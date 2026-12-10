package fr.pipelinemonitor.api.web;

import fr.pipelinemonitor.api.model.PipelineRun;
import fr.pipelinemonitor.api.repository.PipelineRunRepository;
import fr.pipelinemonitor.api.service.StatusService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Teste la couche HTTP seule : Spring démarre uniquement le contrôleur, la base est simulée. */
@WebMvcTest(PipelineRunController.class)
class PipelineRunControllerTest {

    private static final OffsetDateTime T = OffsetDateTime.of(2026, 12, 10, 9, 0, 0, 0, ZoneOffset.UTC);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PipelineRunRepository runs;

    @MockitoBean
    private StatusService statusService;

    @Test
    void liste_des_executions() throws Exception {
        when(runs.findAllByOrderByIdDesc(any())).thenReturn(List.of(
                new PipelineRun(2, T, T.plusSeconds(1), "success", 97, 97, 0, null),
                new PipelineRun(1, T, T.plusSeconds(2), "failed", null, null, null, "ConnectionError")));

        mvc.perform(get("/api/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].rowsLoaded").value(97))
                .andExpect(jsonPath("$[1].status").value("failed"));
    }

    @Test
    void limite_hors_bornes_renvoie_400() throws Exception {
        mvc.perform(get("/api/runs").param("limit", "1000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void execution_inexistante_renvoie_404() throws Exception {
        when(runs.findById(99)).thenReturn(Optional.empty());

        mvc.perform(get("/api/runs/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Exécution n°99 introuvable"));
    }

    @Test
    void etat_de_sante() throws Exception {
        when(statusService.getStatus()).thenReturn(new StatusService.Status(
                StatusService.Health.OK, "Tout fonctionne.", null, T, T, 9637));

        mvc.perform(get("/api/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.health").value("OK"))
                .andExpect(jsonPath("$.dataRows").value(9637));
    }
}
