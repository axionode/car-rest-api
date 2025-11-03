package node.axio.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import node.axio.domain.BodyStyle;

import java.util.Optional;
import java.util.UUID;

public interface BodyStyleRepository extends JpaRepository<BodyStyle, UUID> {
    Optional<BodyStyle> findByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCase(String name);
}
