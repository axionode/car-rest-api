package node.axio.services;

import node.axio.contracts.ModelCreateRequest;
import node.axio.contracts.ModelResponse;
import node.axio.domain.Manufacturer;
import node.axio.domain.Model;
import node.axio.domain.NotFoundException;
import node.axio.domain.ConflictException;
import node.axio.repositories.ModelRepository;
import node.axio.repositories.ModelYearRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ModelService {
    private final ModelRepository modelRepository;
    private final ModelYearRepository modelYearRepository;
    private final ManufacturerService manufacturerService;

    public ModelService(ModelRepository modelRepository,
                        ModelYearRepository modelYearRepository,
                        ManufacturerService manufacturerService) {
        this.modelRepository = modelRepository;
        this.modelYearRepository = modelYearRepository;
        this.manufacturerService = manufacturerService;
    }

    @Transactional(readOnly = true)
    public Page<ModelResponse> listModels(UUID manufacturerId, Pageable pageable) {
        Page<Model> page = modelRepository.findByManufacturer_Id(manufacturerId, pageable);
        return page.map(m -> new ModelResponse(
                m.getManufacturer().getId(),
                m.getName(),
                modelYearRepository.countByModel_Id(m.getId()),
                m.getId()
        ));
    }

    @Transactional
    public ModelResponse createModel(UUID manufacturerId, ModelCreateRequest req) {
        Manufacturer manufacturer = manufacturerService.requireById(manufacturerId);
        String name = req.getModelName() == null ? null : req.getModelName().trim();
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Model name must not be blank");
        }
        if (modelRepository.existsByManufacturer_IdAndNameIgnoreCase(manufacturerId, name)) {
            throw new ConflictException("Model already exists for manufacturer");
        }
        Model model = Model.of(manufacturer, name);
        modelRepository.save(model);
        return new ModelResponse(manufacturer.getId(), model.getName(), 0L, model.getId());
    }

    @Transactional
    public ModelResponse renameModel(UUID manufacturerId, UUID modelId, String newName) {
        manufacturerService.requireById(manufacturerId);
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new NotFoundException("Model not found"));
        if (!model.getManufacturer().getId().equals(manufacturerId)) {
            throw new NotFoundException("Model not found for manufacturer");
        }
        String trimmed = newName == null ? null : newName.trim();
        if (trimmed == null || trimmed.isBlank()) {
            throw new IllegalArgumentException("Model name must not be blank");
        }
        if (!model.getName().equalsIgnoreCase(trimmed)
                && modelRepository.existsByManufacturer_IdAndNameIgnoreCase(manufacturerId, trimmed)) {
            throw new ConflictException("Model with this name already exists");
        }
        model.setName(trimmed);
        long years = modelYearRepository.countByModel_Id(modelId);
        return new ModelResponse(manufacturerId, model.getName(), years, model.getId());
    }

    @Transactional
    public void deleteModel(UUID manufacturerId, UUID modelId) {
        manufacturerService.requireById(manufacturerId);
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new NotFoundException("Model not found"));
        if (!model.getManufacturer().getId().equals(manufacturerId)) {
            throw new NotFoundException("Model not found for manufacturer");
        }
        modelRepository.delete(model);
    }
}
