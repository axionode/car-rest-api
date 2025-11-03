package node.axio.repositories;

import node.axio.domain.BodyStyle;
import node.axio.domain.Manufacturer;
import node.axio.domain.Model;
import node.axio.domain.ModelYear;
import node.axio.domain.ModelYearBodyStyle;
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
class ModelYearRepositoryTest {

    @Autowired
    ModelYearRepository modelYearRepository;

    @Autowired
    ModelRepository modelRepository;

    @Autowired
    ManufacturerRepository manufacturerRepository;

    @Autowired
    BodyStyleRepository bodyStyleRepository;

    @Autowired
    ModelYearBodyStyleRepository linkRepository;

    @Test
    void exists_find_countByModelId() {
        Manufacturer toyota = manufacturerRepository.save(Manufacturer.ofName("Toyota"));
        Model corolla = modelRepository.save(Model.of(toyota, "Corolla"));
        Model camry = modelRepository.save(Model.of(toyota, "Camry"));

        ModelYear y2005 = modelYearRepository.save(ModelYear.create(corolla, 2005));
        ModelYear y2006 = modelYearRepository.save(ModelYear.create(corolla, 2006));
        modelYearRepository.save(ModelYear.create(camry, 2010));

        boolean exists2005 = modelYearRepository.existsByModel_IdAndYear(corolla.getId(), 2005);
        boolean exists1999 = modelYearRepository.existsByModel_IdAndYear(corolla.getId(), 1999);

        Pageable pageable = PageRequest.of(0, 10);
        Page<ModelYear> page = modelYearRepository.findByModel_Id(corolla.getId(), pageable);

        long corollaCount = modelYearRepository.countByModel_Id(corolla.getId());
        long camryCount = modelYearRepository.countByModel_Id(camry.getId());

        assertThat(exists2005).isTrue();
        assertThat(exists1999).isFalse();
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(corollaCount).isEqualTo(2);
        assertThat(camryCount).isEqualTo(1);

        BodyStyle sedan = bodyStyleRepository.save(BodyStyle.ofName("sedan"));
        linkRepository.save(new ModelYearBodyStyle(y2005, sedan));
        linkRepository.save(new ModelYearBodyStyle(y2006, sedan));

        Page<ModelYear> pageAfter = modelYearRepository.findByModel_Id(corolla.getId(), pageable);
        assertThat(pageAfter.getTotalElements()).isEqualTo(2);
    }
}
