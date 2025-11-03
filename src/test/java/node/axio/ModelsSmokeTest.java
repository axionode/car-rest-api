package node.axio;

import node.axio.controllers.GlobalExceptionHandler;
import node.axio.controllers.ModelController;
import node.axio.contracts.ModelResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = ModelController.class)
@Import(GlobalExceptionHandler.class)
class ModelsSmokeTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private ModelService modelService;

    @MockBean
    private ModelYearService modelYearService;

    @Test
    void listModels_returns200() throws Exception {
        UUID manufacturerId = UUID.randomUUID();
        Page<ModelResponse> page = new PageImpl<>(List.of(), Pageable.unpaged(), 0);
        Mockito.when(modelService.listModels(eq(manufacturerId), any(Pageable.class))).thenReturn(page);
        mvc.perform(get("/api/v1/manufacturers/" + manufacturerId + "/models"))
                .andExpect(status().isOk());
    }

    @Test
    void listYears_returns200() throws Exception {
        UUID manufacturerId = UUID.randomUUID();
        UUID modelId = UUID.randomUUID();
        Mockito.when(modelYearService.listYears(eq(modelId), any(Pageable.class)))
                .thenReturn(new PagedResponse<>(List.of(), 0, 20, 0, 0, "year: ASC"));
        mvc.perform(get("/api/v1/manufacturers/" + manufacturerId + "/models/" + modelId + "/years"))
                .andExpect(status().isOk());
    }
}
