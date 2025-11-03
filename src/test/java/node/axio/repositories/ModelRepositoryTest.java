package node.axio.repositories;

import node.axio.domain.Manufacturer;
import node.axio.domain.Model;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false"
})
class ModelRepositoryTest {

    @Autowired
    ModelRepository modelRepository;

    @Autowired
    ManufacturerRepository manufacturerRepository;

    @Test
    void findByManufacturerId_and_existsByManufacturerIdAndNameIgnoreCase() {
        Manufacturer toyota = manufacturerRepository.save(Manufacturer.ofName("Toyota"));
        Manufacturer mazda = manufacturerRepository.save(Manufacturer.ofName("Mazda"));

        modelRepository.save(Model.of(toyota, "Corolla"));
        modelRepository.save(Model.of(toyota, "Camry"));
        modelRepository.save(Model.of(mazda, "3"));

        Pageable pageable = PageRequest.of(0, 10);
        Page<Model> page = modelRepository.findByManufacturer_Id(toyota.getId(), pageable);

        boolean exists = modelRepository.existsByManufacturer_IdAndNameIgnoreCase(toyota.getId(), "corolla");
        boolean notExists = modelRepository.existsByManufacturer_IdAndNameIgnoreCase(mazda.getId(), "corolla");

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(Model::getName).containsExactlyInAnyOrder("Corolla", "Camry");
        assertThat(exists).isTrue();
        assertThat(notExists).isFalse();
    }
}
