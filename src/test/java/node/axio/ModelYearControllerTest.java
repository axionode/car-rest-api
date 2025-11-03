package node.axio;

import node.axio.controllers.GlobalExceptionHandler;
import node.axio.controllers.ModelController;
import node.axio.contracts.ModelYearResponse;
import node.axio.contracts.PagedResponse;
import node.axio.services.ModelService;
import node.axio.services.ModelYearService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.config.SpringDataWebConfiguration;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = ModelController.class)
@Import({
        GlobalExceptionHandler.class,
        SpringDataWebConfiguration.class
})
class ModelYearControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    ModelService modelService;

    @MockBean
    ModelYearService modelYearService;

    @Test
    void listYears_returns200() throws Exception {
        UUID manufacturerId = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();

        Mockito.when(modelYearService.listYears(eq(modelId), any(Pageable.class)))
                .thenReturn(new PagedResponse<ModelYearResponse>(List.of(), 0, 20, 0, 0, "year: ASC"));

        mvc.perform(get("/api/v1/manufacturers/{manufacturerId}/models/{modelId}/years",
                        manufacturerId, modelId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void getYear_returns200() throws Exception {
        UUID manufacturerId = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();
        int year = 2005;

        Mockito.when(modelYearService.get(modelId, year)).thenReturn(null);

        mvc.perform(get("/api/v1/manufacturers/{manufacturerId}/models/{modelId}/years/{year}",
                        manufacturerId, modelId, year)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void createYear_returns201() throws Exception {
        UUID manufacturerId = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();

        Mockito.when(modelYearService.create(eq(manufacturerId), eq(modelId), any()))
                .thenReturn(null);

        mvc.perform(post("/api/v1/manufacturers/{manufacturerId}/models/{modelId}/years",
                        manufacturerId, modelId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"year\":1998,\"categories\":[\"coupe\"]}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated());
    }

    @Test
    void deleteYear_returns204() throws Exception {
        UUID manufacturerId = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();
        int year = 1998;

        mvc.perform(delete("/api/v1/manufacturers/{manufacturerId}/models/{modelId}/years/{year}",
                        manufacturerId, modelId, year))
                .andExpect(status().isNoContent());
    }
}
