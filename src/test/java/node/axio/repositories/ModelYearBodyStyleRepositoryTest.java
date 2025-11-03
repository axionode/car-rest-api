package node.axio.repositories;

import node.axio.domain.BodyStyle;
import node.axio.domain.Manufacturer;
import node.axio.domain.Model;
import node.axio.domain.ModelYear;
import node.axio.domain.ModelYearBodyStyle;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ModelYearBodyStyleRepositoryTest {

    @Autowired
    ModelYearBodyStyleRepository repository;

    @Autowired
    ModelYearRepository modelYearRepository;

    @Autowired
    ModelRepository modelRepository;

    @Autowired
    ManufacturerRepository manufacturerRepository;

    @Autowired
    BodyStyleRepository bodyStyleRepository;

    @Test
    void deleteByModelYearId_removesLinks() {
        Manufacturer make = manufacturerRepository.save(Manufacturer.ofName("Toyota"));
        Model model = modelRepository.save(Model.of(make, "Corolla"));
        ModelYear year = modelYearRepository.save(ModelYear.create(model, 2005));

        BodyStyle sedan = bodyStyleRepository.save(BodyStyle.ofName("sedan"));
        BodyStyle hatch = bodyStyleRepository.save(BodyStyle.ofName("hatchback"));

        repository.save(new ModelYearBodyStyle(year, sedan));
        repository.save(new ModelYearBodyStyle(year, hatch));

        long deleted = repository.deleteByModelYear_Id(year.getId());
        assertThat(deleted).isEqualTo(2L);
    }
}
