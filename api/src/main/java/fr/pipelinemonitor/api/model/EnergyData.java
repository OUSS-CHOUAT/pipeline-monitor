package fr.pipelinemonitor.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

/** Une mesure éCO2mix (toutes les 15 minutes). Correspond à la table energy_data. */
@Entity
@Table(name = "energy_data")
public class EnergyData {

    @Id
    @Column(name = "date_heure")
    private OffsetDateTime dateHeure;

    private Integer consommation;
    private Integer nucleaire;
    private Integer eolien;
    private Integer solaire;
    private Integer hydraulique;
    private Integer gaz;
    private Integer fioul;
    private Integer charbon;
    private Integer bioenergies;

    @Column(name = "taux_co2")
    private Integer tauxCo2;

    protected EnergyData() {
        // constructeur vide exigé par JPA
    }

    public EnergyData(OffsetDateTime dateHeure, Integer consommation, Integer tauxCo2) {
        this.dateHeure = dateHeure;
        this.consommation = consommation;
        this.tauxCo2 = tauxCo2;
    }

    public OffsetDateTime getDateHeure() { return dateHeure; }
    public Integer getConsommation() { return consommation; }
    public Integer getNucleaire() { return nucleaire; }
    public Integer getEolien() { return eolien; }
    public Integer getSolaire() { return solaire; }
    public Integer getHydraulique() { return hydraulique; }
    public Integer getGaz() { return gaz; }
    public Integer getFioul() { return fioul; }
    public Integer getCharbon() { return charbon; }
    public Integer getBioenergies() { return bioenergies; }
    public Integer getTauxCo2() { return tauxCo2; }
}
