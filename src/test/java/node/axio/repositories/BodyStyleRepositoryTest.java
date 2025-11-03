package node.axio.repositories;

import node.axio.domain.BodyStyle;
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
class BodyStyleRepositoryTest {

    @Autowired
    BodyStyleRepository repository;

    @Test
    void findByNameIgnoreCase() {
        repository.save(BodyStyle.ofName("Hatchback"));
        Optional<BodyStyle> found = repository.findByNameIgnoreCase("hatchBACK");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Hatchback");
    }
}
