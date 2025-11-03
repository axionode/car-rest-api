package node.axio;

import node.axio.controllers.CarsController;
import node.axio.controllers.GlobalExceptionHandler;
import node.axio.contracts.CarSearchItem;
import node.axio.contracts.PagedResponse;
import node.axio.services.CarsService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CarsController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class CarsSmokeTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private CarsService carsService;

    @Test
    void search_returns200() throws Exception {
        Mockito.when(carsService.search(any(), any(Pageable.class)))
                .thenReturn(new PagedResponse<CarSearchItem>(List.of(), 0, 20, 0, 0, "year: DESC"));

        mvc.perform(get("/api/v1/cars"))
                .andExpect(status().isOk());
    }
}
