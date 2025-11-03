package node.axio;

import node.axio.controllers.GlobalExceptionHandler;
import node.axio.controllers.ManufacturerController;
import node.axio.domain.Manufacturer;
import node.axio.repositories.ManufacturerRepository;
import node.axio.services.ManufacturerService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.*;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.data.web.config.SpringDataWebConfiguration;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = ManufacturerController.class)
@Import({
        GlobalExceptionHandler.class,
        ManufacturerService.class,
        SpringDataWebConfiguration.class
})
class ManufacturersComponentTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    ManufacturerRepository manufacturerRepository;

    @Test
    void list_returnsPagedJson() throws Exception {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("name").ascending());
        Manufacturer a = Manufacturer.ofName("Audi");
        Manufacturer b = Manufacturer.ofName("BMW");
        Page<Manufacturer> page = new PageImpl<>(List.of(a, b), pageable, 2);
        Mockito.when(manufacturerRepository.findAll(any(Pageable.class))).thenReturn(page);

        mvc.perform(get("/api/v1/manufacturers")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.sort").exists());
    }

    @Test
    void get_returnsSingleJson() throws Exception {
        Manufacturer toyota = Manufacturer.ofName("Toyota");
        UUID id = toyota.getId();
        Mockito.when(manufacturerRepository.findById(id)).thenReturn(Optional.of(toyota));

        mvc.perform(get("/api/v1/manufacturers/" + id)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Toyota"));
    }
}
