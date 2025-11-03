package node.axio;

import node.axio.contracts.ManufacturerCreateRequest;
import node.axio.contracts.ManufacturerResponse;
import node.axio.contracts.ManufacturerUpdateRequest;
import node.axio.contracts.PagedResponse;
import node.axio.domain.ConflictException;
import node.axio.domain.Manufacturer;
import node.axio.domain.NotFoundException;
import node.axio.repositories.ManufacturerRepository;
import node.axio.services.ManufacturerService;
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
class ManufacturerServiceTest {

    @Mock
    ManufacturerRepository manufacturerRepository;

    @InjectMocks
    ManufacturerService service;

    Manufacturer existing;

    @BeforeEach
    void setUp() {
        existing = Manufacturer.ofName("Toyota");
    }

    @Test
    void create_saves_whenNameNotExists_trimsName() {
        ManufacturerCreateRequest req = new ManufacturerCreateRequest();
        req.setName("  Mazda  ");

        when(manufacturerRepository.existsByNameIgnoreCase("Mazda")).thenReturn(false);
        when(manufacturerRepository.save(any(Manufacturer.class))).thenAnswer(inv -> inv.getArgument(0));

        ManufacturerResponse out = service.create(req);

        assertThat(out.getId()).isNotNull();
        assertThat(out.getName()).isEqualTo("Mazda");
    }

    @Test
    void create_throwsConflict_whenNameExists() {
        ManufacturerCreateRequest req = new ManufacturerCreateRequest();
        req.setName("Mazda");
        when(manufacturerRepository.existsByNameIgnoreCase("Mazda")).thenReturn(true);
        assertThatThrownBy(() -> service.create(req)).isInstanceOf(ConflictException.class);
        verify(manufacturerRepository, never()).save(any());
    }

    @Test
    void list_returnsPagedResponse() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("name"));
        Manufacturer m1 = Manufacturer.ofName("A");
        Manufacturer m2 = Manufacturer.ofName("B");
        Page<Manufacturer> page = new PageImpl<>(List.of(m1, m2), pageable, 2);
        when(manufacturerRepository.findAll(pageable)).thenReturn(page);

        PagedResponse<ManufacturerResponse> out = service.list(pageable);

        assertThat(out.getPage()).isEqualTo(0);
        assertThat(out.getSize()).isEqualTo(20);
        assertThat(out.getTotalElements()).isEqualTo(2);
        assertThat(out.getTotalPages()).isEqualTo(1);
        assertThat(out.getSort()).contains("name");
        assertThat(out.getContent()).hasSize(2);
    }

    @Test
    void get_returnsDto_whenFound() {
        when(manufacturerRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        ManufacturerResponse out = service.get(existing.getId());
        assertThat(out.getId()).isEqualTo(existing.getId());
        assertThat(out.getName()).isEqualTo("Toyota");
    }

    @Test
    void get_throwsNotFound_whenMissing() {
        UUID id = UUID.randomUUID();
        when(manufacturerRepository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void update_changesName_whenFree() {
        UUID id = existing.getId();
        ManufacturerUpdateRequest req = new ManufacturerUpdateRequest();
        req.setName("  Lexus ");

        when(manufacturerRepository.findById(id)).thenReturn(Optional.of(existing));
        when(manufacturerRepository.existsByNameIgnoreCase("Lexus")).thenReturn(false);

        ManufacturerResponse out = service.update(id, req);

        assertThat(out.getName()).isEqualTo("Lexus");
        verify(manufacturerRepository, never()).save(any());
    }

    @Test
    void update_throwsConflict_whenNameTaken() {
        UUID id = existing.getId();
        ManufacturerUpdateRequest req = new ManufacturerUpdateRequest();
        req.setName("Mazda");

        when(manufacturerRepository.findById(id)).thenReturn(Optional.of(existing));
        when(manufacturerRepository.existsByNameIgnoreCase("Mazda")).thenReturn(true);

        assertThatThrownBy(() -> service.update(id, req)).isInstanceOf(ConflictException.class);
    }

    @Test
    void delete_removes_whenExists() {
        UUID id = existing.getId();
        when(manufacturerRepository.findById(id)).thenReturn(Optional.of(existing));
        service.delete(id);
        verify(manufacturerRepository).delete(existing);
    }

    @Test
    void requireByName_returns_whenFound_andTrims() {
        when(manufacturerRepository.findByNameIgnoreCase("Toyota")).thenReturn(Optional.of(existing));
        Manufacturer out = service.requireByName("  Toyota ");
        assertThat(out.getId()).isEqualTo(existing.getId());
    }

    @Test
    void requireByName_throws_whenBlankOrMissing() {
        assertThatThrownBy(() -> service.requireByName("  ")).isInstanceOf(NotFoundException.class);
        when(manufacturerRepository.findByNameIgnoreCase("Unknown")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.requireByName("Unknown")).isInstanceOf(NotFoundException.class);
    }
}
