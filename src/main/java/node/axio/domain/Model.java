package node.axio.domain;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "model", uniqueConstraints = {
    @UniqueConstraint(name = "uq_model_manufacturer_name", columnNames = {"manufacturer_id", "name"})
})
public class Model {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "manufacturer_id", nullable = false)
    private Manufacturer manufacturer;

    @Column(name = "name", nullable = false)
    private String name;

    // Каскады и orphanRemoval убраны.
    // Удаление модели очистит годы за счёт FK ON DELETE CASCADE (см. миграцию V002).
    @OneToMany(mappedBy = "model", fetch = FetchType.LAZY)
    private Set<ModelYear> years = new HashSet<>();

    protected Model() {}

    public Model(UUID id, Manufacturer manufacturer, String name) {
        this.id = id;
        this.manufacturer = manufacturer;
        this.name = name;
    }

    public static Model of(Manufacturer m, String name) {
        return new Model(UUID.randomUUID(), m, name);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Manufacturer getManufacturer() { return manufacturer; }
    public void setManufacturer(Manufacturer manufacturer) { this.manufacturer = manufacturer; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Set<ModelYear> getYears() { return years; }
    public void setYears(Set<ModelYear> years) { this.years = years; }
}
