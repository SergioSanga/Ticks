package com.ticks.auth.security;

import com.ticks.auth.config.OAuth2Properties;
import com.ticks.auth.exception.ApiExternalException;
import com.ticks.auth.exception.InvalidTokenException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GoogleTokenVerifierTest {

    private static final String TOKENINFO_URL = "https://oauth2.googleapis.com/tokeninfo";
    private static final String ID_TOKEN = "valid-google-id-token";

    private MockRestServiceServer server;
    private GoogleTokenVerifier verifier;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        verifier = new GoogleTokenVerifier(
                new OAuth2Properties(new OAuth2Properties.Google(TOKENINFO_URL, "")),
                builder);
    }

    @Test
    void verify_validToken_returnsUserInfo() {
        expectSuccess("""
            {"email":"user@gmail.com","name":"Test User","picture":"https://pic.url/p.png",
             "sub":"google-sub-123","iss":"https://accounts.google.com","aud":"my-client",
             "email_verified":true}
            """);

        GoogleTokenVerifier.GoogleUserInfo info = verifier.verify(ID_TOKEN);

        assertThat(info.email()).isEqualTo("user@gmail.com");
        assertThat(info.name()).isEqualTo("Test User");
        assertThat(info.picture()).isEqualTo("https://pic.url/p.png");
        assertThat(info.subject()).isEqualTo("google-sub-123");
        server.verify();
    }

    @Test
    void verify_googleRejectsToken_throwsInvalidToken() {
        server.expect(requestTo(TOKENINFO_URL + "?id_token=" + ID_TOKEN))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withBadRequest()
                        .body("{\"error_description\":\"Invalid Value\"}")
                        .contentType(MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> verifier.verify(ID_TOKEN))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.oauth2.invalid_token");
    }

    @Test
    void verify_untrustedIssuer_throwsInvalidToken() {
        expectSuccess("{\"email\":\"user@evil.com\",\"iss\":\"https://evil.example.com\",\"email_verified\":true}");

        assertThatThrownBy(() -> verifier.verify(ID_TOKEN))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void verify_emailNotVerified_throwsInvalidToken() {
        expectSuccess("{\"email\":\"user@gmail.com\",\"iss\":\"https://accounts.google.com\",\"email_verified\":false}");

        assertThatThrownBy(() -> verifier.verify(ID_TOKEN))
                .isInstanceOf(InvalidTokenException.class)
                .hasMessageContaining("error.oauth2.email_not_verified");
    }

    @Test
    void verify_audienceMismatch_throwsInvalidToken() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        verifier = new GoogleTokenVerifier(
                new OAuth2Properties(new OAuth2Properties.Google(TOKENINFO_URL, "expected-client-id")),
                builder);

        expectSuccess("{\"email\":\"user@gmail.com\",\"iss\":\"https://accounts.google.com\","
                + "\"aud\":\"other-client-id\",\"email_verified\":true}");

        assertThatThrownBy(() -> verifier.verify(ID_TOKEN))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void verify_matchingAudience_succeeds() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        verifier = new GoogleTokenVerifier(
                new OAuth2Properties(new OAuth2Properties.Google(TOKENINFO_URL, "my-client")),
                builder);

        expectSuccess("{\"email\":\"user@gmail.com\",\"name\":\"U\",\"sub\":\"s1\","
                + "\"iss\":\"accounts.google.com\",\"aud\":\"my-client\",\"email_verified\":true}");

        GoogleTokenVerifier.GoogleUserInfo info = verifier.verify(ID_TOKEN);

        assertThat(info.email()).isEqualTo("user@gmail.com");
    }

    @Test
    void verify_googleUnavailable_throwsApiExternal() {
        server.expect(requestTo(TOKENINFO_URL + "?id_token=" + ID_TOKEN))
                .andRespond(withServerError());

        assertThatThrownBy(() -> verifier.verify(ID_TOKEN))
                .isInstanceOf(ApiExternalException.class)
                .hasMessageContaining("error.oauth2.unavailable");
    }

    private void expectSuccess(String body) {
        server.expect(requestTo(TOKENINFO_URL + "?id_token=" + ID_TOKEN))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
    }
}
