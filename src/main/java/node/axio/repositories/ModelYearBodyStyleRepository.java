package node.axio.repositories;

import node.axio.domain.ModelYearBodyStyle;
import node.axio.domain.ModelYearBodyStyleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public interface ModelYearBodyStyleRepository extends JpaRepository<ModelYearBodyStyle, ModelYearBodyStyleId> {

    @Transactional
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ModelYearBodyStyle l where l.modelYear.id = :modelYearId")
    int deleteByModelYear_Id(@Param("modelYearId") UUID modelYearId);
}
