package node.axio.repositories;

import node.axio.domain.ModelYear;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ModelYearRepository extends JpaRepository<ModelYear, UUID> {
    Page<ModelYear> findByModel_Id(UUID modelId, Pageable pageable);

    long countByModel_Id(UUID modelId);

    boolean existsByModel_IdAndYear(UUID modelId, int year);

    @Query("""
        select my from ModelYear my
        left join my.bodyLinks bl
        left join bl.bodyStyle bs
        left join my.model m
        left join m.manufacturer man
        where (:manufacturer is null or lower(man.name) = lower(:manufacturer))
          and (:model is null or lower(m.name) = lower(:model))
          and (:minYear is null or my.year >= :minYear)
          and (:maxYear is null or my.year <= :maxYear)
          and (:category is null or lower(bs.name) = lower(:category))
        """)
    Page<ModelYear> search(
        @Param("manufacturer") String manufacturer,
        @Param("model") String model,
        @Param("minYear") Integer minYear,
        @Param("maxYear") Integer maxYear,
        @Param("category") String category,
        Pageable pageable
    );
}
