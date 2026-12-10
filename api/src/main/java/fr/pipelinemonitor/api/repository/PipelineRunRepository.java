package fr.pipelinemonitor.api.repository;

import fr.pipelinemonitor.api.model.PipelineRun;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Accès à la table pipeline_runs. */
public interface PipelineRunRepository extends JpaRepository<PipelineRun, Integer> {

    List<PipelineRun> findAllByOrderByIdDesc(Pageable pageable);

    Optional<PipelineRun> findTopByOrderByIdDesc();

    Optional<PipelineRun> findTopByStatusOrderByIdDesc(String status);
}
