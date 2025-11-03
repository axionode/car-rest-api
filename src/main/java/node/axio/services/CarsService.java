package node.axio.services;

import node.axio.contracts.*;
import node.axio.domain.ModelYear;
import node.axio.repositories.ModelYearRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CarsService {
    private final ModelYearRepository modelYearRepository;

    public CarsService(ModelYearRepository modelYearRepository) {
        this.modelYearRepository = modelYearRepository;
    }

    public PagedResponse<CarSearchItem> search(SearchCarsRequest req, Pageable pageable) {
        Page<ModelYear> page = modelYearRepository.search(
                emptyToNull(req.getManufacturer()),
                emptyToNull(req.getModel()),
                req.getMinYear(),
                req.getMaxYear(),
                emptyToNull(req.getCategory()),
                pageable
        );

        List<CarSearchItem> items = page.getContent().stream()
                .map(my -> new CarSearchItem(
                        my.getModel().getManufacturer().getName(),
                        my.getModel().getName(),
                        my.getYear(),
                        my.getBodyLinks().stream()
                                .map(bl -> bl.getBodyStyle().getName())
                                .sorted()
                                .toList()
                ))
                .toList();

        return new PagedResponse<>(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                pageable.getSort().toString()
        );
    }

    private String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
