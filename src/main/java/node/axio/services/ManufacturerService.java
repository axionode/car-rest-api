package node.axio.services;

import node.axio.contracts.ManufacturerCreateRequest;
import node.axio.contracts.ManufacturerResponse;
import node.axio.contracts.ManufacturerUpdateRequest;
import node.axio.contracts.PagedResponse;
import node.axio.domain.ConflictException;
import node.axio.domain.Manufacturer;
import node.axio.domain.NotFoundException;
import node.axio.repositories.ManufacturerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ManufacturerService {
    private final ManufacturerRepository manufacturerRepository;

    public ManufacturerService(ManufacturerRepository manufacturerRepository) {
        this.manufacturerRepository = manufacturerRepository;
    }

    @Transactional
    public ManufacturerResponse create(ManufacturerCreateRequest req) {
        String name = req.getName().trim();
        if (manufacturerRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Manufacturer already exists");
        }
        Manufacturer m = Manufacturer.ofName(name);
        manufacturerRepository.save(m);
        return new ManufacturerResponse(m.getId(), m.getName());
    }

    @Transactional(readOnly = true)
    public PagedResponse<ManufacturerResponse> list(Pageable pageable) {
        Page<Manufacturer> page = manufacturerRepository.findAll(pageable);
        List<ManufacturerResponse> content =
                page.map(m -> new ManufacturerResponse(m.getId(), m.getName()))
                    .getContent();
        return new PagedResponse<>(content,
                page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(),
                pageable.getSort().toString());
    }

    @Transactional(readOnly = true)
    public ManufacturerResponse get(UUID id) {
        Manufacturer m = requireById(id);
        return new ManufacturerResponse(m.getId(), m.getName());
    }

    @Transactional
    public ManufacturerResponse update(UUID id, ManufacturerUpdateRequest req) {
        Manufacturer m = requireById(id);
        String newName = req.getName().trim();
        if (!m.getName().equalsIgnoreCase(newName)
                && manufacturerRepository.existsByNameIgnoreCase(newName)) {
            throw new ConflictException("Manufacturer already exists");
        }
        m.setName(newName);
        return new ManufacturerResponse(m.getId(), m.getName());
    }

    @Transactional
    public void delete(UUID id) {
        Manufacturer m = requireById(id);
        manufacturerRepository.delete(m);
    }

    @Transactional(readOnly = true)
    public Manufacturer requireById(UUID id) {
        return manufacturerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Manufacturer not found"));
    }

    @Transactional(readOnly = true)
    public Manufacturer requireByName(String name) {
        String n = name == null ? null : name.trim();
        if (n == null || n.isBlank()) {
            throw new NotFoundException("Manufacturer not found by name");
        }
        return manufacturerRepository.findByNameIgnoreCase(n)
                .orElseThrow(() -> new NotFoundException("Manufacturer not found by name"));
    }
}
