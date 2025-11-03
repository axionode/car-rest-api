package node.axio;

import node.axio.controllers.GlobalExceptionHandler;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import node.axio.controllers.ManufacturerController;
import node.axio.contracts.ManufacturerResponse;
import node.axio.contracts.PagedResponse;
import node.axio.services.ManufacturerService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = ManufacturerController.class)
@Import(GlobalExceptionHandler.class)
class ManufacturersSmokeTest {
	
    @Autowired
    private MockMvc mvc;

    @MockBean
    private ManufacturerService service;

    @Test
    void list_returns200() throws Exception {
        Mockito.when(service.list(any(Pageable.class)))
                .thenReturn(new PagedResponse<>(List.of(), 0, 20, 0, 0, "name: ASC"));
        mvc.perform(get("/api/v1/manufacturers"))
                .andExpect(status().isOk());
    }

    @Test
    void get_returns200() throws Exception {
        UUID id = UUID.randomUUID();
        Mockito.when(service.get(id)).thenReturn(new ManufacturerResponse(id, "Mazda"));
        mvc.perform(get("/api/v1/manufacturers/" + id))
                .andExpect(status().isOk());
    }
}
