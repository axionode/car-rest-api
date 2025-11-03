package node.axio;

import node.axio.contracts.ModelYearCreateRequest;
import node.axio.contracts.ModelYearResponse;
import node.axio.contracts.ModelYearUpdateRequest;
import node.axio.contracts.PagedResponse;
import node.axio.domain.BodyStyle;
import node.axio.domain.Manufacturer;
import node.axio.domain.Model;
import node.axio.domain.ModelYear;
import node.axio.domain.ModelYearBodyStyle;
import node.axio.repositories.BodyStyleRepository;
import node.axio.repositories.ModelRepository;
import node.axio.repositories.ModelYearBodyStyleRepository;
import node.axio.repositories.ModelYearRepository;
import node.axio.repositories.SourceRecordRepository;
import node.axio.services.ManufacturerService;
import node.axio.services.ModelYearService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModelYearServiceTest {

    @Mock ModelYearRepository modelYearRepository;
    @Mock ModelRepository modelRepository;
    @Mock ManufacturerService manufacturerService;
    @Mock BodyStyleRepository bodyStyleRepository;
    @Mock ModelYearBodyStyleRepository linkRepository;
    @Mock SourceRecordRepository sourceRecordRepository;

    @InjectMocks ModelYearService service;

    Manufacturer make(UUID id, String name) {
        Manufacturer m = Manufacturer.ofName(name);
        m.setId(id);
        return m;
    }

    Model model(Manufacturer m, String name) {
        return Model.of(m, name);
    }

    ModelYear modelYear(Model model, int year, String... categories) {
        ModelYear my = ModelYear.create(model, year);
        if (categories != null && categories.length > 0) {
            Set<ModelYearBodyStyle> links = new HashSet<>();
            for (String c : categories) {
                BodyStyle bs = BodyStyle.ofName(c);
                links.add(new ModelYearBodyStyle(my, bs));
            }
            my.setBodyLinks(links);
        }
        return my;
    }

    @Test
    void listYears_mapsToDto_withPagination() {
        UUID makeId = UUID.randomUUID();
        Manufacturer make = make(makeId, "Toyota");
        Model mdl = model(make, "Corolla");
        UUID modelId = mdl.getId();

        Pageable pageable = PageRequest.of(0, 2, Sort.by("year").ascending());
        ModelYear y1 = modelYear(mdl, 2005, "sedan", "hatchback");
        ModelYear y2 = modelYear(mdl, 2006, "sedan");

        Page<ModelYear> page = new PageImpl<>(List.of(y1, y2), pageable, 2);
        when(modelYearRepository.findByModel_Id(modelId, pageable)).thenReturn(page);

        PagedResponse<ModelYearResponse> out = service.listYears(modelId, pageable);

        assertThat(out.getTotalElements()).isEqualTo(2);
        assertThat(out.getSort()).contains("year");
        assertThat(out.getContent()).extracting(ModelYearResponse::getYear)
                .containsExactlyInAnyOrder(2005, 2006);
    }

    @Test
    void get_returnsSingleYear_whenFound() {
        Manufacturer make = make(UUID.randomUUID(), "Toyota");
        Model mdl = model(make, "Camry");
        UUID modelId = mdl.getId();
        ModelYear y1 = modelYear(mdl, 2010);
        Page<ModelYear> page = new PageImpl<>(List.of(y1), PageRequest.of(0, 200), 1);
        when(modelYearRepository.findByModel_Id(eq(modelId), any(Pageable.class))).thenReturn(page);

        ModelYearResponse out = service.get(modelId, 2010);

        assertThat(out.getModelName()).isEqualTo("Camry");
        assertThat(out.getYear()).isEqualTo(2010);
    }

    @Test
    void create_persists_whenNoDuplicate_andLogsSource() {
        UUID makeId = UUID.randomUUID();
        Manufacturer make = make(makeId, "Toyota");
        UUID modelId = UUID.randomUUID();
        Model mdl = model(make, "Supra");
        mdl.setId(modelId);

        when(manufacturerService.requireById(makeId)).thenReturn(make);
        when(modelRepository.findById(modelId)).thenReturn(Optional.of(mdl));
        when(modelYearRepository.existsByModel_IdAndYear(modelId, 1998)).thenReturn(false);
        when(modelYearRepository.save(any(ModelYear.class))).thenAnswer(inv -> inv.getArgument(0));
        when(bodyStyleRepository.findByNameIgnoreCase("coupe")).thenReturn(Optional.of(BodyStyle.ofName("coupe")));
        when(linkRepository.save(any(ModelYearBodyStyle.class))).thenAnswer(inv -> inv.getArgument(0));

        ModelYearCreateRequest req = new ModelYearCreateRequest();
        req.setYear(1998);
        req.setCategories(List.of("coupe"));

        ModelYearResponse out = service.create(makeId, modelId, req);

        assertThat(out.getManufacturerId()).isEqualTo(makeId);
        assertThat(out.getModelName()).isEqualTo("Supra");
        assertThat(out.getYear()).isEqualTo(1998);
        verify(sourceRecordRepository, times(1)).save(any());
    }

    @Test
    void update_changesYear_whenValid_andLogsSource() {
        UUID makeId = UUID.randomUUID();
        Manufacturer make = make(makeId, "Toyota");
        Model mdl = model(make, "Yaris");
        UUID modelId = mdl.getId();

        ModelYear current = modelYear(mdl, 2007, "hatchback");
        ModelYear other = modelYear(mdl, 2008, "hatchback");

        when(manufacturerService.requireById(makeId)).thenReturn(make);
        when(modelYearRepository.findByModel_Id(eq(modelId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(current, other), PageRequest.of(0, 200), 2));
        when(bodyStyleRepository.findByNameIgnoreCase("sedan")).thenReturn(Optional.of(BodyStyle.ofName("sedan")));
        when(linkRepository.deleteByModelYear_Id(current.getId())).thenReturn(1);
        when(linkRepository.save(any(ModelYearBodyStyle.class))).thenAnswer(inv -> inv.getArgument(0));

        ModelYearUpdateRequest req = new ModelYearUpdateRequest();
        req.setCurrentYear(2007);
        req.setNewYear(2009);
        req.setCategories(List.of("sedan"));

        ModelYearResponse out = service.update(makeId, modelId, req);

        assertThat(out.getYear()).isEqualTo(2009);
        verify(sourceRecordRepository, times(1)).save(any());
    }

    @Test
    void delete_removesLinksAndEntity() {
        UUID makeId = UUID.randomUUID();
        Manufacturer make = make(makeId, "Toyota");
        Model mdl = model(make, "Prius");
        UUID modelId = mdl.getId();
        ModelYear target = modelYear(mdl, 2012);

        when(manufacturerService.requireById(makeId)).thenReturn(make);
        when(modelYearRepository.findByModel_Id(eq(modelId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(target), PageRequest.of(0, 200), 1));

        service.delete(makeId, modelId, 2012);

        verify(linkRepository).deleteByModelYear_Id(target.getId());
        verify(modelYearRepository).delete(target);
    }
}
