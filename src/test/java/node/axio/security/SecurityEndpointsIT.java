package node.axio.security;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class SecurityEndpointsIT {

    @Autowired
    MockMvc mvc;

    @MockBean
    JwtDecoder jwtDecoder;

    private static Jwt dummyJwt() {
        return Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .subject("test-user")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60))
            .build();
    }

    @Test
    void get_cars_is_public() throws Exception {
        mvc.perform(get("/api/v1/cars"))
           .andExpect(status().isOk());
    }

    @Test
    void post_manufacturer_without_token_is_401() throws Exception {
        mvc.perform(post("/api/v1/manufacturers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"TestMaker\"}"))
           .andExpect(status().isUnauthorized());
    }

    @Test
    void post_manufacturer_with_token_is_2xx() throws Exception {
        when(jwtDecoder.decode(anyString())).thenReturn(dummyJwt());
        mvc.perform(post("/api/v1/manufacturers")
                .header("Authorization", "Bearer dummy")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"TestMakerAuth\"}"))
           .andExpect(status().is2xxSuccessful());
    }
}
