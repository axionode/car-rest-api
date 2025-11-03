package node.axio;

import com.fasterxml.jackson.databind.ObjectMapper;
import node.axio.controllers.ManufacturerController;
import node.axio.contracts.ManufacturerCreateRequest;
import node.axio.contracts.ManufacturerResponse;
import node.axio.contracts.ManufacturerUpdateRequest;
import node.axio.contracts.PagedResponse;
import node.axio.domain.ConflictException;
import node.axio.domain.NotFoundException;
import node.axio.services.ManufacturerService;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = ManufacturerController.class)
@Import(node.axio.controllers.GlobalExceptionHandler.class)
public class ManufacturerControllerTest {

	

    @Autowired private MockMvc mvc;
    @MockBean private ManufacturerService service;
    @Autowired private ObjectMapper mapper;

    @Test
    void create_returns201_andBody() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.create(any(ManufacturerCreateRequest.class)))
                .thenReturn(new ManufacturerResponse(id, "Toyota"));

        mvc.perform(post("/api/v1/manufacturers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Toyota\"}"))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.id").value(id.toString()))
           .andExpect(jsonPath("$.name").value("Toyota"));

        ArgumentCaptor<ManufacturerCreateRequest> cap = ArgumentCaptor.forClass(ManufacturerCreateRequest.class);
        verify(service).create(cap.capture());
        assertThat(cap.getValue().getName()).isEqualTo("Toyota");
    }

    @Test
    void create_validationError_returns400() throws Exception {
        mvc.perform(post("/api/v1/manufacturers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\"}"))
           .andExpect(status().isBadRequest())
           .andExpect(jsonPath("$.error").exists())
           .andExpect(jsonPath("$.errors").isArray());
        verify(service, never()).create(any());
    }

    @Test
    void list_returnsPaged_andPassesDefaultPageable() throws Exception {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        PagedResponse<ManufacturerResponse> resp = new PagedResponse<>(
                List.of(new ManufacturerResponse(id1, "Honda"), new ManufacturerResponse(id2, "Toyota")),
                0, 20, 2, 1, "name: ASC");
        when(service.list(any(Pageable.class))).thenReturn(resp);

        mvc.perform(get("/api/v1/manufacturers"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.content[0].id").value(id1.toString()))
           .andExpect(jsonPath("$.content[0].name").value("Honda"))
           .andExpect(jsonPath("$.content[1].id").value(id2.toString()))
           .andExpect(jsonPath("$.content[1].name").value("Toyota"))
           .andExpect(jsonPath("$.page").value(0))
           .andExpect(jsonPath("$.size").value(20))
           .andExpect(jsonPath("$.totalElements").value(2))
           .andExpect(jsonPath("$.totalPages").value(1))
           .andExpect(jsonPath("$.sort").value("name: ASC"));

        ArgumentCaptor<Pageable> pgCap = ArgumentCaptor.forClass(Pageable.class);
        verify(service).list(pgCap.capture());
        Pageable pageable = pgCap.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(0);
        assertThat(pageable.getPageSize()).isEqualTo(20);
        Sort.Order order = pageable.getSort().getOrderFor("name");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void get_returns200_andBody() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.get(eq(id))).thenReturn(new ManufacturerResponse(id, "Mazda"));

        mvc.perform(get("/api/v1/manufacturers/" + id))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.id").value(id.toString()))
           .andExpect(jsonPath("$.name").value("Mazda"));
    }

    @Test
    void get_notFound_returns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.get(eq(id))).thenThrow(new NotFoundException("not found"));

        mvc.perform(get("/api/v1/manufacturers/" + id))
           .andExpect(status().isNotFound());
    }

    @Test
    void get_badUuid_returns400() throws Exception {
        mvc.perform(get("/api/v1/manufacturers/not-a-uuid"))
           .andExpect(status().isBadRequest());
    }

    @Test
    void update_returns200_andBody() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(eq(id), any(ManufacturerUpdateRequest.class)))
                .thenReturn(new ManufacturerResponse(id, "Mazda Updated"));

        mvc.perform(put("/api/v1/manufacturers/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Mazda Updated\"}"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.id").value(id.toString()))
           .andExpect(jsonPath("$.name").value("Mazda Updated"));

        ArgumentCaptor<ManufacturerUpdateRequest> cap = ArgumentCaptor.forClass(ManufacturerUpdateRequest.class);
        verify(service).update(eq(id), cap.capture());
        assertThat(cap.getValue().getName()).isEqualTo("Mazda Updated");
    }

    @Test
    void update_conflict_returns409() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.update(eq(id), any(ManufacturerUpdateRequest.class)))
                .thenThrow(new ConflictException("exists"));

        mvc.perform(put("/api/v1/manufacturers/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Mazda\"}"))
           .andExpect(status().isConflict());
    }

    @Test
    void delete_returns204_andInvokesService() throws Exception {
        UUID id = UUID.randomUUID();

        mvc.perform(delete("/api/v1/manufacturers/" + id))
           .andExpect(status().isNoContent());

        verify(service).delete(id);
    }
}
