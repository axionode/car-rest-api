package node.axio.security;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Date;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class SecurityOAuthWireMockIT {

    private static final WireMockServer OIDC = new WireMockServer(wireMockConfig().dynamicPort());

    private static RSAKey rsaKey;
    private static String issuer;
    private static String jwksUrl;
    private static final String AUDIENCE = "test-audience";

    @BeforeAll
    static void startMockOidc() throws Exception {
        OIDC.start();

        issuer = "http://localhost:" + OIDC.port() + "/";
        jwksUrl = issuer + ".well-known/jwks.json";

        rsaKey = new RSAKeyGenerator(2048).keyID("test-key").generate();

        OIDC.stubFor(WireMock.get(urlEqualTo("/.well-known/openid-configuration"))
            .willReturn(okJson("{\"issuer\":\"" + issuer + "\",\"jwks_uri\":\"" + jwksUrl + "\"}")));

        String jwks = "{\"keys\":[" + rsaKey.toPublicJWK().toJSONString() + "]}";
        OIDC.stubFor(WireMock.get(urlEqualTo("/.well-known/jwks.json")).willReturn(okJson(jwks)));
    }

    @AfterAll
    static void stopMockOidc() {
        OIDC.stop();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> issuer);
        r.add("auth0.audience", () -> AUDIENCE);
    }

    @Autowired
    MockMvc mvc;

    private String signedJwt() throws Exception {
        JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256)
            .keyID(rsaKey.getKeyID())
            .type(JOSEObjectType.JWT)
            .build();

        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
            .issuer(issuer)
            .audience(AUDIENCE)
            .subject("user-1")
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now.plusSeconds(300)))
            .build();

        SignedJWT jwt = new SignedJWT(header, claims);
        jwt.sign(new RSASSASigner(rsaKey));
        return jwt.serialize();
    }

    @Test
    void get_is_public_on_real_endpoint() throws Exception {
        mvc.perform(get("/api/v1/cars"))
           .andExpect(status().isOk());
    }

    @Test
    void post_without_token_is_401_on_real_endpoint() throws Exception {
        mvc.perform(post("/api/v1/manufacturers")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"NoAuth\"}"))
           .andExpect(status().isUnauthorized());
    }

    @Test
    void post_with_valid_jwt_is_not_401_on_real_endpoint() throws Exception {
        String token = signedJwt();
        MvcResult result = mvc.perform(post("/api/v1/manufacturers")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"WithAuth\"}"))
           .andReturn();

        assertThat(result.getResponse().getStatus())
            .isNotEqualTo(401);
    }
}
