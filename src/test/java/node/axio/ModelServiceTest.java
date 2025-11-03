package node.axio;

import node.axio.contracts.ModelCreateRequest;
import node.axio.contracts.ModelResponse;
import node.axio.domain.Manufacturer;
import node.axio.domain.Model;
import node.axio.domain.NotFoundException;
import node.axio.domain.ConflictException;
import node.axio.repositories.ModelRepository;
import node.axio.repositories.ModelYearRepository;
import node.axio.services.ManufacturerService;
import node.axio.services.ModelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModelServiceTest {

    @Mock ModelRepository modelRepository;
    @Mock ModelYearRepository modelYearRepository;
    @Mock ManufacturerService manufacturerService;

    @InjectMocks ModelService service;

    UUID manufacturerId;
    Manufacturer make;

    @BeforeEach
    void init() {
        manufacturerId = UUID.randomUUID();
        make = Manufacturer.ofName("Toyota");
        make.setId(manufacturerId);
    }

    @Test
    void listModels_returnsPage_withYearsCount() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("name"));
        Model m1 = Model.of(make, "Corolla");
        Model m2 = Model.of(make, "Camry");

        when(modelRepository.findByManufacturer_Id(manufacturerId, pageable))
                .thenReturn(new PageImpl<>(List.of(m1, m2), pageable, 2));
        when(modelYearRepository.countByModel_Id(m1.getId())).thenReturn(2L);
        when(modelYearRepository.countByModel_Id(m2.getId())).thenReturn(3L);

        Page<ModelResponse> page = service.listModels(manufacturerId, pageable);

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(ModelResponse::getModelName)
                .containsExactlyInAnyOrder("Corolla", "Camry");
    }

    @Test
    void createModel_succeeds_whenNameFree() {
        ModelCreateRequest req = new ModelCreateRequest();
        req.setModelName(" Supra ");
        when(manufacturerService.requireById(manufacturerId)).thenReturn(make);
        when(modelRepository.existsByManufacturer_IdAndNameIgnoreCase(manufacturerId, "Supra")).thenReturn(false);
        when(modelRepository.save(any(Model.class))).thenAnswer(inv -> inv.getArgument(0));

        ModelResponse out = service.createModel(manufacturerId, req);

        assertThat(out.getManufacturerId()).isEqualTo(manufacturerId);
        assertThat(out.getModelName()).isEqualTo("Supra");
    }

    @Test
    void createModel_throwsConflict_whenDuplicate() {
        ModelCreateRequest req = new ModelCreateRequest();
        req.setModelName("Corolla");
        when(manufacturerService.requireById(manufacturerId)).thenReturn(make);
        when(modelRepository.existsByManufacturer_IdAndNameIgnoreCase(manufacturerId, "Corolla")).thenReturn(true);
        assertThatThrownBy(() -> service.createModel(manufacturerId, req)).isInstanceOf(ConflictException.class);
    }

    @Test
    void renameModel_updates_whenOwnedAndFree() {
        Model model = Model.of(make, "Old");
        UUID modelId = model.getId();
        when(modelRepository.findById(modelId)).thenReturn(Optional.of(model));
        when(modelRepository.existsByManufacturer_IdAndNameIgnoreCase(manufacturerId, "New")).thenReturn(false);
        when(modelYearRepository.countByModel_Id(modelId)).thenReturn(0L);

        ModelResponse out = service.renameModel(manufacturerId, modelId, " New ");

        assertThat(out.getModelName()).isEqualTo("New");
        verify(modelRepository, never()).save(any());
    }

    @Test
    void renameModel_throwsNotFound_whenModelNotOfManufacturer() {
        Manufacturer other = Manufacturer.ofName("Other");
        Model model = Model.of(other, "X");
        UUID modelId = model.getId();
        when(modelRepository.findById(modelId)).thenReturn(Optional.of(model));
        assertThatThrownBy(() -> service.renameModel(manufacturerId, modelId, "Y"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteModel_deletes_whenOwned() {
        Model model = Model.of(make, "X");
        UUID modelId = model.getId();
        when(modelRepository.findById(modelId)).thenReturn(Optional.of(model));
        service.deleteModel(manufacturerId, modelId);
        verify(modelRepository).delete(model);
    }
}
