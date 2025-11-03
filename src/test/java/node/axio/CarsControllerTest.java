package node.axio;

import com.fasterxml.jackson.databind.ObjectMapper;
import node.axio.controllers.CarsController;
import node.axio.contracts.CarSearchItem;
import node.axio.contracts.PagedResponse;
import node.axio.contracts.SearchCarsRequest;
import node.axio.services.CarsService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = CarsController.class)
@Import(node.axio.controllers.GlobalExceptionHandler.class)
public class CarsControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private CarsService service;
    @Autowired private ObjectMapper mapper;


    @Test
    void defaultSort_yearAsc_andResponseMapping() throws Exception {
        List<CarSearchItem> cars = List.of(
                new CarSearchItem("Toyota", "Corolla", 2005, List.of("sedan")),
                new CarSearchItem("Honda", "Civic", 2010, List.of("hatchback"))
        );
        PagedResponse<CarSearchItem> stub = new PagedResponse<>(cars, 0, 20, 2, 1, "year: ASC");
        when(service.search(any(SearchCarsRequest.class), any(Pageable.class))).thenReturn(stub);

        mvc.perform(get("/api/v1/cars").accept(MediaType.APPLICATION_JSON))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.content[0].manufacturer").value("Toyota"))
           .andExpect(jsonPath("$.content[0].model").value("Corolla"))
           .andExpect(jsonPath("$.content[0].year").value(2005))
           .andExpect(jsonPath("$.content[1].manufacturer").value("Honda"))
           .andExpect(jsonPath("$.content[1].model").value("Civic"))
           .andExpect(jsonPath("$.content[1].year").value(2010))
           .andExpect(jsonPath("$.page").value(0))
           .andExpect(jsonPath("$.size").value(20))
           .andExpect(jsonPath("$.totalElements").value(2))
           .andExpect(jsonPath("$.totalPages").value(1))
           .andExpect(jsonPath("$.sort").value("year: ASC"));

        ArgumentCaptor<SearchCarsRequest> reqCap = ArgumentCaptor.forClass(SearchCarsRequest.class);
        ArgumentCaptor<Pageable> pgCap = ArgumentCaptor.forClass(Pageable.class);
        verify(service).search(reqCap.capture(), pgCap.capture());

        Pageable pageable = pgCap.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(0);
        assertThat(pageable.getPageSize()).isEqualTo(20);
        Sort.Order order = pageable.getSort().getOrderFor("year");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);

        SearchCarsRequest req = reqCap.getValue();
        assertThat(req.getManufacturer()).isNull();
        assertThat(req.getModel()).isNull();
        assertThat(req.getMinYear()).isNull();
        assertThat(req.getMaxYear()).isNull();
        assertThat(req.getCategory()).isNull();
        assertThat(req.getPage()).isEqualTo(0);
        assertThat(req.getSize()).isEqualTo(20);
    }

    @Test
    void customFilters_paging_and_sort_arePassed() throws Exception {
        PagedResponse<CarSearchItem> stub = new PagedResponse<>(List.of(), 1, 5, 0, 0, "year: DESC");
        when(service.search(any(SearchCarsRequest.class), any(Pageable.class))).thenReturn(stub);

        mvc.perform(get("/api/v1/cars")
                .param("manufacturer", "toyota")
                .param("model", "corolla")
                .param("minYear", "2000")
                .param("maxYear", "2010")
                .param("category", "sedan")
                .param("page", "1")
                .param("size", "5")
                .param("sort", "year,desc")
                .param("sort", "model,asc")
                .accept(MediaType.APPLICATION_JSON))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.page").value(1))
           .andExpect(jsonPath("$.size").value(5));

        ArgumentCaptor<SearchCarsRequest> reqCap = ArgumentCaptor.forClass(SearchCarsRequest.class);
        ArgumentCaptor<Pageable> pgCap = ArgumentCaptor.forClass(Pageable.class);
        verify(service).search(reqCap.capture(), pgCap.capture());

        SearchCarsRequest req = reqCap.getValue();
        assertThat(req.getManufacturer()).isEqualTo("toyota");
        assertThat(req.getModel()).isEqualTo("corolla");
        assertThat(req.getMinYear()).isEqualTo(2000);
        assertThat(req.getMaxYear()).isEqualTo(2010);
        assertThat(req.getCategory()).isEqualTo("sedan");
        assertThat(req.getPage()).isEqualTo(1);
        assertThat(req.getSize()).isEqualTo(5);

        Pageable pageable = pgCap.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(5);
        Sort.Order year = pageable.getSort().getOrderFor("year");
        Sort.Order model = pageable.getSort().getOrderFor("model");
        assertThat(year).isNotNull();
        assertThat(year.getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(model).isNotNull();
        assertThat(model.getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void invalidIntegerParam_returns400() throws Exception {
        mvc.perform(get("/api/v1/cars").param("minYear", "not-a-number"))
           .andExpect(status().isBadRequest());
    }
}
