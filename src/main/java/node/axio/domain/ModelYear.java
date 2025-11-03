package node.axio.domain;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "model_year", uniqueConstraints = {
    @UniqueConstraint(name = "uq_model_year", columnNames = {"model_id", "year"})
})
public class ModelYear {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "model_id", nullable = false)
    private Model model;

    @Column(name = "year", nullable = false)
    private int year;

    // Каскады и orphanRemoval удалены — управляем связями явно,
    // очистку при удалении обеспечивает FK ON DELETE CASCADE в БД.
    @OneToMany(mappedBy = "modelYear", fetch = FetchType.LAZY)
    private Set<ModelYearBodyStyle> bodyLinks = new HashSet<>();

    protected ModelYear() {}

    public ModelYear(UUID id, Model model, int year) {
        this.id = id;
        this.model = model;
        this.year = year;
    }

    public static ModelYear create(Model model, int year) {
        return new ModelYear(UUID.randomUUID(), model, year);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Model getModel() { return model; }
    public void setModel(Model model) { this.model = model; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public Set<ModelYearBodyStyle> getBodyLinks() { return bodyLinks; }
    public void setBodyLinks(Set<ModelYearBodyStyle> bodyLinks) { this.bodyLinks = bodyLinks; }
}
