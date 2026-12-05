package dev.carlosramosm.mybank.authorization.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("AuthorizationServerApplicationTests")
class AuthorizationServerApplicationTests {

    private static final String LOGIN_URL = "/auth/login";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    @DisplayName("login happy path return valid jwt token")
    void login_happyPath_returnValidJwtToken() throws Exception {
        var result = mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "admin", "password": "Admin123$"}
                    """))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.expiresIn").value(3600))
            .andDo(print())
            .andReturn();

        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");
        var jwt = jwtDecoder.decode(token);
        assertThat(jwt.getSubject()).isEqualTo("admin");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("transfers-auth-service");
        assertThat(jwt.getExpiresAt()).isAfter(jwt.getIssuedAt());
    }

    @Test
    @DisplayName("login user not found return unauthorized with generic error")
    void login_userNotFound_returnUnauthorized() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "unknown", "password": "password"}
                    """))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("invalid credentials"))
            .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    @DisplayName("login wrong password return unauthorized with the same generic error")
    void login_wrongPassword_returnUnauthorized() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "admin", "password": "wrongPwd"}
                    """))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value("ERROR"))
            .andExpect(jsonPath("$.errors[0]").value("invalid credentials"))
            .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    @DisplayName("login blank username return bad request")
    void login_blankUsername_returnBadRequest() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "  ", "password": "Admin123$"}
                    """))
            .andExpect(status().isBadRequest())
            .andDo(print());
    }

    @Test
    @DisplayName("login blank password return bad request")
    void login_blankPassword_returnBadRequest() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "admin", "password": ""}
                    """))
            .andExpect(status().isBadRequest())
            .andDo(print());
    }

    @Test
    @DisplayName("login missing fields return bad request")
    void login_missingFields_returnBadRequest() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andDo(print());
    }

    @Test
    @DisplayName("login malformed body return bad request")
    void login_malformedBody_returnBadRequest() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json"))
            .andExpect(status().isBadRequest())
            .andDo(print());
    }

    @Test
    @DisplayName("login unsupported method return method not allowed")
    void login_unsupportedMethod_returnMethodNotAllowed() throws Exception {
        mockMvc.perform(get(LOGIN_URL))
            .andExpect(status().isMethodNotAllowed())
            .andDo(print());
    }

    @Test
    @DisplayName("protected endpoint without token return unauthorized")
    void protectedEndpoint_withoutToken_returnUnauthorized() throws Exception {
        mockMvc.perform(get("/protected"))
            .andExpect(status().isUnauthorized())
            .andDo(print());
    }

    @Test
    @DisplayName("protected endpoint with issued token is authenticated")
    void protectedEndpoint_withIssuedToken_isAuthenticated() throws Exception {
        var result = mockMvc.perform(post(LOGIN_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "admin", "password": "Admin123$"}
                    """))
            .andExpect(status().isOk())
            .andDo(print())
            .andReturn();
        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.token");

        mockMvc.perform(get("/protected")
                .header("Authorization", "Bearer " + token))
            .andExpect(status().isNotFound())
            .andDo(print());
    }
}
