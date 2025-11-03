package node.axio.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import node.axio.domain.Manufacturer;

import java.util.Optional;
import java.util.UUID;

public interface ManufacturerRepository extends JpaRepository<Manufacturer, UUID> {
    Optional<Manufacturer> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
}
