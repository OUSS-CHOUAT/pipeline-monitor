package fr.pipelinemonitor.api.web;

import fr.pipelinemonitor.api.model.EnergyData;
import fr.pipelinemonitor.api.repository.EnergyDataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EnergyController.class)
class EnergyControllerTest {

    private static final OffsetDateTime LATEST = OffsetDateTime.of(2026, 12, 10, 9, 0, 0, 0, ZoneOffset.UTC);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private EnergyDataRepository energy;

    @Test
    void sans_parametre_renvoie_les_24_dernieres_heures() throws Exception {
        when(energy.findTopByOrderByDateHeureDesc()).thenReturn(Optional.of(new EnergyData(LATEST, 69000, 37)));
        when(energy.findByDateHeureBetweenOrderByDateHeureAsc(LATEST.minusHours(24), LATEST))
                .thenReturn(List.of(new EnergyData(LATEST, 69000, 37)));

        mvc.perform(get("/api/energy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].consommation").value(69000))
                .andExpect(jsonPath("$[0].tauxCo2").value(37));

        verify(energy).findByDateHeureBetweenOrderByDateHeureAsc(LATEST.minusHours(24), LATEST);
    }

    @Test
    void periode_trop_longue_renvoie_400() throws Exception {
        mvc.perform(get("/api/energy")
                        .param("from", "2026-01-01T00:00:00Z")
                        .param("to", "2026-06-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Période trop longue : 31 jours maximum"));
    }

    @Test
    void from_apres_to_renvoie_400() throws Exception {
        mvc.perform(get("/api/energy")
                        .param("from", "2026-12-10T00:00:00Z")
                        .param("to", "2026-12-09T00:00:00Z"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void derniere_mesure_absente_renvoie_404() throws Exception {
        when(energy.findTopByOrderByDateHeureDesc()).thenReturn(Optional.empty());

        mvc.perform(get("/api/energy/latest"))
                .andExpect(status().isNotFound());
    }
}
