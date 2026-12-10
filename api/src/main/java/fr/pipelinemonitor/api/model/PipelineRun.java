package fr.pipelinemonitor.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

/** Une exécution du pipeline Python. Correspond à la table pipeline_runs. */
@Entity
@Table(name = "pipeline_runs")
public class PipelineRun {

    @Id
    private Integer id;

    @Column(name = "started_at")
    private OffsetDateTime startedAt;

    @Column(name = "finished_at")
    private OffsetDateTime finishedAt;

    private String status;

    @Column(name = "rows_extracted")
    private Integer rowsExtracted;

    @Column(name = "rows_loaded")
    private Integer rowsLoaded;

    @Column(name = "rows_rejected")
    private Integer rowsRejected;

    @Column(name = "error_message")
    private String errorMessage;

    protected PipelineRun() {
        // constructeur vide exigé par JPA
    }

    public PipelineRun(Integer id, OffsetDateTime startedAt, OffsetDateTime finishedAt, String status,
                       Integer rowsExtracted, Integer rowsLoaded, Integer rowsRejected, String errorMessage) {
        this.id = id;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.status = status;
        this.rowsExtracted = rowsExtracted;
        this.rowsLoaded = rowsLoaded;
        this.rowsRejected = rowsRejected;
        this.errorMessage = errorMessage;
    }

    public Integer getId() { return id; }
    public OffsetDateTime getStartedAt() { return startedAt; }
    public OffsetDateTime getFinishedAt() { return finishedAt; }
    public String getStatus() { return status; }
    public Integer getRowsExtracted() { return rowsExtracted; }
    public Integer getRowsLoaded() { return rowsLoaded; }
    public Integer getRowsRejected() { return rowsRejected; }
    public String getErrorMessage() { return errorMessage; }
}
