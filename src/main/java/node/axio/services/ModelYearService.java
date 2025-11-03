package node.axio.services;

import node.axio.contracts.*;
import node.axio.domain.*;
import node.axio.repositories.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Service
public class ModelYearService {
    private final ModelYearRepository modelYearRepository;
    private final ModelRepository modelRepository;
    private final ManufacturerService manufacturerService;
    private final BodyStyleRepository bodyStyleRepository;
    private final ModelYearBodyStyleRepository linkRepository;
    private final SourceRecordRepository sourceRecordRepository;

    public ModelYearService(ModelYearRepository modelYearRepository,
                            ModelRepository modelRepository,
                            ManufacturerService manufacturerService,
                            BodyStyleRepository bodyStyleRepository,
                            ModelYearBodyStyleRepository linkRepository,
                            SourceRecordRepository sourceRecordRepository) {
        this.modelYearRepository = modelYearRepository;
        this.modelRepository = modelRepository;
        this.manufacturerService = manufacturerService;
        this.bodyStyleRepository = bodyStyleRepository;
        this.linkRepository = linkRepository;
        this.sourceRecordRepository = sourceRecordRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<ModelYearResponse> listYears(UUID modelId, Pageable pageable) {
        Page<ModelYear> page = modelYearRepository.findByModel_Id(modelId, pageable);
        List<ModelYearResponse> content = page.map(this::toResponse).getContent();
        return new PagedResponse<>(content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), pageable.getSort().toString());
    }

    @Transactional(readOnly = true)
    public ModelYearResponse get(UUID modelId, int year) {
        Page<ModelYear> page = modelYearRepository.findByModel_Id(modelId, PageRequest.of(0, 200));
        return page.getContent().stream()
                .filter(x -> x.getYear() == year)
                .findFirst()
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model year not found"));
    }

    @Transactional
    public ModelYearResponse create(UUID manufacturerId, UUID modelId, ModelYearCreateRequest req) {
        manufacturerService.requireById(manufacturerId);
        Model model = modelRepository.findById(modelId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model not found"));
        if (!model.getManufacturer().getId().equals(manufacturerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Model not found for manufacturer");
        }

        int year = req.getYear();
        if (modelYearRepository.existsByModel_IdAndYear(modelId, year)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Model year already exists");
        }

        ModelYear entity = ModelYear.create(model, year);
        modelYearRepository.save(entity);
        setCategories(entity, req.getCategories());

        saveSourceRecordForCreate(entity, req);

        return toResponse(entity);
    }

    @Transactional
    public ModelYearResponse update(UUID manufacturerId, UUID modelId, ModelYearUpdateRequest req) {
        manufacturerService.requireById(manufacturerId);
        int currentYear = req.getCurrentYear();

        Page<ModelYear> page = modelYearRepository.findByModel_Id(modelId, PageRequest.of(0, 200));
        List<ModelYear> years = page.getContent();

        ModelYear entity = years.stream()
                .filter(x -> x.getYear() == currentYear)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model year not found"));

        int oldYear = entity.getYear();

        if (req.getNewYear() != null) {
            int newYear = req.getNewYear();
            boolean duplicate = years.stream()
                    .anyMatch(x -> x.getYear() == newYear && !x.getId().equals(entity.getId()));
            if (duplicate) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Another model year with this value exists");
            }
            entity.setYear(newYear);
        }

        if (req.getCategories() != null) {
            setCategories(entity, req.getCategories());
        }

        saveSourceRecordForUpdate(entity, oldYear, req.getCategories());

        return toResponse(entity);
    }

    @Transactional
    public void delete(UUID manufacturerId, UUID modelId, int year) {
        manufacturerService.requireById(manufacturerId);
        Page<ModelYear> page = modelYearRepository.findByModel_Id(modelId, PageRequest.of(0, 200));
        ModelYear entity = page.getContent().stream()
                .filter(x -> x.getYear() == year)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model year not found"));

        saveSourceRecordForDelete(entity);

        linkRepository.deleteByModelYear_Id(entity.getId());
        modelYearRepository.delete(entity);
    }

    @Transactional
    public ModelYearResponse createByNames(String manufacturerName, String modelName, int year) {
        Manufacturer m = manufacturerService.requireByName(manufacturerName);
        Model model = modelRepository.findByManufacturer_IdAndNameIgnoreCase(m.getId(), modelName)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model not found by name"));
        ModelYearCreateRequest req = new ModelYearCreateRequest();
        req.setYear(year);
        req.setCategories(java.util.Collections.emptyList());
        return create(m.getId(), model.getId(), req);
    }

    private void setCategories(ModelYear entity, List<String> categories) {
        linkRepository.deleteByModelYear_Id(entity.getId());
        if (categories == null) return;
        for (String raw : categories) {
            String name = raw.trim();
            if (name.isEmpty()) continue;
            BodyStyle style = bodyStyleRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> bodyStyleRepository.save(BodyStyle.ofName(name)));
            ModelYearBodyStyle link = new ModelYearBodyStyle(entity, style);
            linkRepository.save(link);
        }
    }

    private ModelYearResponse toResponse(ModelYear my) {
        List<String> cats = my.getBodyLinks().stream()
                .map(bl -> bl.getBodyStyle().getName())
                .sorted()
                .toList();
        return new ModelYearResponse(
                my.getId(),
                my.getModel().getManufacturer().getId(),
                my.getModel().getName(),
                my.getYear(),
                cats
        );
    }

    // ===== ЛОГИРОВАНИЕ В source_record =====

    private void saveSourceRecordForCreate(ModelYear entity, ModelYearCreateRequest req) {
        SourceRecord sr = new SourceRecord(UUID.randomUUID());
        sr.setModelYear(entity);
        sr.setSource("api:create-model-year");
        sr.setSourceObjectId(null);

        String make = entity.getModel().getManufacturer().getName();
        String model = entity.getModel().getName();
        String year = String.valueOf(entity.getYear());
        String categories = (req.getCategories() == null) ? null : String.join(",", req.getCategories());

        sr.setRawMake(make);
        sr.setRawModel(model);
        sr.setRawYear(year);
        sr.setRawCategory(categories);
        sr.setFileName(null);
        sr.setRowHash(sha256(make + "|" + model + "|" + year + "|" + (categories == null ? "" : categories)));

        sourceRecordRepository.save(sr);
    }

    private void saveSourceRecordForUpdate(ModelYear entity, int oldYear, List<String> newCategories) {
        SourceRecord sr = new SourceRecord(UUID.randomUUID());
        sr.setModelYear(entity);
        sr.setSource("api:update-model-year");
        sr.setSourceObjectId(entity.getId().toString());

        String make = entity.getModel().getManufacturer().getName();
        String model = entity.getModel().getName();
        String yearTransition = oldYear + "->" + entity.getYear();

        String categoriesNew = (newCategories != null)
                ? String.join(",", newCategories)
                : joinCategoriesFromEntity(entity);

        sr.setRawMake(make);
        sr.setRawModel(model);
        sr.setRawYear(yearTransition);
        sr.setRawCategory(categoriesNew);
        sr.setFileName(null);
        sr.setRowHash(sha256(make + "|" + model + "|" + yearTransition + "|" + (categoriesNew == null ? "" : categoriesNew)));

        sourceRecordRepository.save(sr);
    }

    private void saveSourceRecordForDelete(ModelYear entity) {
        SourceRecord sr = new SourceRecord(UUID.randomUUID());
        sr.setModelYear(entity);
        sr.setSource("api:delete-model-year");
        sr.setSourceObjectId(entity.getId().toString());

        String make = entity.getModel().getManufacturer().getName();
        String model = entity.getModel().getName();
        String year = String.valueOf(entity.getYear());
        String categories = joinCategoriesFromEntity(entity);

        sr.setRawMake(make);
        sr.setRawModel(model);
        sr.setRawYear(year);
        sr.setRawCategory(categories);
        sr.setFileName(null);
        sr.setRowHash(sha256(make + "|" + model + "|" + year + "|" + (categories == null ? "" : categories)));

        sourceRecordRepository.save(sr);
    }

    private String joinCategoriesFromEntity(ModelYear entity) {
        List<String> cats = entity.getBodyLinks().stream()
                .map(bl -> bl.getBodyStyle().getName())
                .sorted()
                .toList();
        return cats.isEmpty() ? null : String.join(",", cats);
    }

    private String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest(s.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(out.length * 2);
            for (byte b : out) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(s.hashCode());
        }
    }
}
