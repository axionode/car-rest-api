package node.axio.repositories;

import node.axio.domain.Model;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ModelRepository extends JpaRepository<Model, UUID> {
    boolean existsByManufacturer_IdAndNameIgnoreCase(UUID manufacturerId, String name);
    Optional<Model> findByManufacturer_IdAndNameIgnoreCase(UUID manufacturerId, String name);
    Page<Model> findByManufacturer_Id(UUID manufacturerId, Pageable pageable);
}
