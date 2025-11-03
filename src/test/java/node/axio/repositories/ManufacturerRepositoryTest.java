package node.axio.repositories;

import node.axio.domain.Manufacturer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false"
})
class ManufacturerRepositoryTest {

    @Autowired
    ManufacturerRepository repository;

    @Test
    void existsByNameIgnoreCase_and_findByNameIgnoreCase() {
        Manufacturer m = Manufacturer.ofName("Toyota");
        repository.save(m);

        boolean exists = repository.existsByNameIgnoreCase("toyota");
        Optional<Manufacturer> found = repository.findByNameIgnoreCase("TOYOTA");

        assertThat(exists).isTrue();
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(m.getId());
    }
}
