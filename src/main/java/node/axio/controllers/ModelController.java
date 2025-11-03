package node.axio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import node.axio.contracts.ModelCreateRequest;
import node.axio.contracts.ModelResponse;
import node.axio.contracts.ModelYearCreateRequest;
import node.axio.contracts.ModelYearResponse;
import node.axio.contracts.PagedResponse;
import node.axio.services.ModelService;
import node.axio.services.ModelYearService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/manufacturers/{manufacturerId}/models")
@Tag(name = "Models")
@SecurityRequirement(name = "bearerAuth")
public class ModelController {
    private final ModelService modelService;
    private final ModelYearService modelYearService;

    public ModelController(ModelService modelService, ModelYearService modelYearService) {
        this.modelService = modelService;
        this.modelYearService = modelYearService;
    }

    @GetMapping
    @Operation(summary = "List models for manufacturer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Models page returned")
    })
    public Page<ModelResponse> list(@PathVariable UUID manufacturerId, @ParameterObject Pageable pageable) {
        return modelService.listModels(manufacturerId, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create model for manufacturer")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Manufacturer not found"),
            @ApiResponse(responseCode = "409", description = "Model with the same name already exists for this manufacturer")
    })
    public ModelResponse create(@PathVariable UUID manufacturerId, @Valid @RequestBody ModelCreateRequest request) {
        return modelService.createModel(manufacturerId, request);
    }

    @DeleteMapping("/{modelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete model")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "404", description = "Model not found for manufacturer")
    })
    public void delete(@PathVariable UUID manufacturerId, @PathVariable UUID modelId) {
        modelService.deleteModel(manufacturerId, modelId);
    }

    @GetMapping("/{modelId}/years")
    @Operation(summary = "List model years")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Years page returned"),
            @ApiResponse(responseCode = "404", description = "Model not found for manufacturer")
    })
    public PagedResponse<ModelYearResponse> listYears(@PathVariable UUID manufacturerId, @PathVariable UUID modelId, @ParameterObject Pageable pageable) {
        return modelYearService.listYears(modelId, pageable);
    }

    @GetMapping("/{modelId}/years/{year}")
    @Operation(summary = "Get model year")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Found"),
            @ApiResponse(responseCode = "404", description = "Model or model year not found for manufacturer")
    })
    public ModelYearResponse getYear(@PathVariable UUID manufacturerId, @PathVariable UUID modelId, @PathVariable int year) {
        return modelYearService.get(modelId, year);
    }

    @PostMapping("/{modelId}/years")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create model year")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Model not found for manufacturer"),
            @ApiResponse(responseCode = "409", description = "Model year already exists")
    })
    public ModelYearResponse createYear(@PathVariable UUID manufacturerId, @PathVariable UUID modelId, @Valid @RequestBody ModelYearCreateRequest request) {
        return modelYearService.create(manufacturerId, modelId, request);
    }

    @DeleteMapping("/{modelId}/years/{year}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete model year")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deleted"),
            @ApiResponse(responseCode = "404", description = "Model year not found for manufacturer")
    })
    public void deleteYear(@PathVariable UUID manufacturerId, @PathVariable UUID modelId, @PathVariable int year) {
        modelYearService.delete(manufacturerId, modelId, year);
    }
}
