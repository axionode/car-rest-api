package node.axio.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import node.axio.contracts.CarSearchItem;
import node.axio.contracts.PagedResponse;
import node.axio.contracts.SearchCarsRequest;
import node.axio.services.CarsService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.SortDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cars")
@Tag(name = "Cars")
@SecurityRequirement(name = "bearerAuth")
public class CarsController {
    private final CarsService service;

    public CarsController(CarsService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Search cars")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cars page returned"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "403", description = "Forbidden"),
            @ApiResponse(responseCode = "500", description = "Internal server error"),
            @ApiResponse(responseCode = "503", description = "Service unavailable")
    })
    public PagedResponse<CarSearchItem> search(
            @Parameter(description = "Manufacturer") @RequestParam(required = false) String manufacturer,
            @Parameter(description = "Model") @RequestParam(required = false) String model,
            @Parameter(description = "Min year") @RequestParam(required = false) Integer minYear,
            @Parameter(description = "Max year") @RequestParam(required = false) Integer maxYear,
            @Parameter(description = "Body style category") @RequestParam(required = false) String category,
            @ParameterObject
            @PageableDefault(size = 20)
            @SortDefault(sort = "year", direction = Sort.Direction.ASC)
            Pageable pageable
    ) {
        SearchCarsRequest req = new SearchCarsRequest();
        req.setManufacturer(manufacturer);
        req.setModel(model);
        req.setMinYear(minYear);
        req.setMaxYear(maxYear);
        req.setCategory(category);
        req.setPage(pageable.getPageNumber());
        req.setSize(pageable.getPageSize());
        return service.search(req, pageable);
    }
}
