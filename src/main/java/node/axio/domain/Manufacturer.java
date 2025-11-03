package node.axio.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "manufacturer")
public class Manufacturer {
    @Id
    private UUID id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    protected Manufacturer() { }

    public Manufacturer(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public static Manufacturer ofName(String name) {
        return new Manufacturer(UUID.randomUUID(), name);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}
