package node.axio;

import node.axio.contracts.CarSearchItem;
import node.axio.contracts.PagedResponse;
import node.axio.contracts.SearchCarsRequest;
import node.axio.domain.BodyStyle;
import node.axio.domain.Manufacturer;
import node.axio.domain.Model;
import node.axio.domain.ModelYear;
import node.axio.domain.ModelYearBodyStyle;
import node.axio.repositories.ModelYearRepository;
import node.axio.services.CarsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CarsServiceTest {

    @Mock ModelYearRepository modelYearRepository;

    @InjectMocks CarsService service;

    @Test
    void search_mapsModelYears_toItems_withPaging() {
        Manufacturer make = Manufacturer.ofName("Toyota");
        Model mdl = Model.of(make, "Corolla");
        ModelYear my = ModelYear.create(mdl, 2005);
        Set<ModelYearBodyStyle> links = new HashSet<>();
        links.add(new ModelYearBodyStyle(my, BodyStyle.ofName("sedan")));
        my.setBodyLinks(links);

        Pageable pageable = PageRequest.of(0, 20, Sort.by(Sort.Order.desc("year"), Sort.Order.asc("model")));
        Page<ModelYear> page = new PageImpl<>(List.of(my), pageable, 1);

        when(modelYearRepository.search(any(), any(), any(), any(), any(), eq(pageable))).thenReturn(page);

        SearchCarsRequest req = new SearchCarsRequest();
        req.setManufacturer("Toyota");
        req.setModel("Corolla");
        req.setMinYear(1990);
        req.setMaxYear(2020);
        req.setCategory("sedan");
        req.setPage(0);
        req.setSize(20);

        PagedResponse<CarSearchItem> out = service.search(req, pageable);

        assertThat(out.getContent()).hasSize(1);
        CarSearchItem item = out.getContent().get(0);
        assertThat(item.getManufacturer()).isEqualTo("Toyota");
        assertThat(item.getModel()).isEqualTo("Corolla");
        assertThat(item.getYear()).isEqualTo(2005);
        assertThat(item.getCategories()).containsExactly("sedan");
        assertThat(out.getTotalElements()).isEqualTo(1);
        assertThat(out.getSort()).contains("year");
    }
}
