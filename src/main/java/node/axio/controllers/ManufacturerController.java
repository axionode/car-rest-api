package node.axio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import node.axio.contracts.ManufacturerCreateRequest;
import node.axio.contracts.ManufacturerResponse;
import node.axio.contracts.ManufacturerUpdateRequest;
import node.axio.contracts.PagedResponse;
import node.axio.services.ManufacturerService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/manufacturers")
@Tag(name = "Manufacturers")
@SecurityRequirement(name = "bearerAuth")
public class ManufacturerController {
    private final ManufacturerService service;

    public ManufacturerController(ManufacturerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create manufacturer")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created")
    })
    public ManufacturerResponse create(@RequestBody @Validated ManufacturerCreateRequest req) {
        return service.create(req);
    }

    @GetMapping
    @Operation(summary = "List manufacturers")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Manufacturers page returned")
    })
    public PagedResponse<ManufacturerResponse> list(
            @ParameterObject
            @PageableDefault(size = 20)
            @SortDefault(sort = "name", direction = Sort.Direction.ASC)
            Pageable pageable
    ) {
        return service.list(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get manufacturer by id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Found")
    })
    public ManufacturerResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update manufacturer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Updated")
    })
    public ManufacturerResponse update(@PathVariable UUID id, @RequestBody @Validated ManufacturerUpdateRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete manufacturer")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deleted")
    })
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
