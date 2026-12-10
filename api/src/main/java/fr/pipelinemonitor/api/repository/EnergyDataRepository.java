package fr.pipelinemonitor.api.repository;

import fr.pipelinemonitor.api.model.EnergyData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/** Accès à la table energy_data. Spring génère les requêtes SQL à partir du nom des méthodes. */
public interface EnergyDataRepository extends JpaRepository<EnergyData, OffsetDateTime> {

    List<EnergyData> findByDateHeureBetweenOrderByDateHeureAsc(OffsetDateTime from, OffsetDateTime to);

    Optional<EnergyData> findTopByOrderByDateHeureDesc();
}
