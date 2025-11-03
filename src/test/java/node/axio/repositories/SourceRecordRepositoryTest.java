package node.axio.repositories;

import node.axio.domain.SourceRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class SourceRecordRepositoryTest {

    @Autowired
    SourceRecordRepository repository;

    @Test
    void save_and_readback() {
        UUID id = UUID.randomUUID();
        SourceRecord rec = new SourceRecord(id);
        rec.setSource("test");
        rec.setSourceObjectId("manual");
        rec.setRawMake("Toyota");
        rec.setRawModel("Corolla");
        rec.setRawYear("2005");
        rec.setRawCategory("sedan");
        rec.setRowHash("hash-123");
        rec.setFileName("import.csv");

        SourceRecord saved = repository.save(rec);

        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getSource()).isEqualTo("test");
        assertThat(saved.getImportedAt()).isNotNull();

        SourceRecord read = repository.findById(id).orElseThrow();
        assertThat(read.getRawMake()).isEqualTo("Toyota");
        assertThat(read.getRowHash()).isEqualTo("hash-123");
    }
}
