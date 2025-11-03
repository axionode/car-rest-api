package node.axio.repositories;

import node.axio.domain.SourceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SourceRecordRepository extends JpaRepository<SourceRecord, UUID> {
}
