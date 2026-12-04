package com.ticks.auth.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.ticks.auth.config.OAuth2Properties;
import com.ticks.auth.exception.ApiExternalException;
import com.ticks.auth.exception.InvalidTokenException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GoogleTokenVerifierTest {
    private static final String KEYS_URL = "https://www.googleapis.com/oauth2/v3/certs";
    private RSAKey key;
    private MockRestServiceServer server;
    private GoogleTokenVerifier verifier;

    @BeforeEach
    void setUp() throws JOSEException {
        key = new RSAKeyGenerator(2048).keyID("google-test-key").generate();
        verifier = createVerifier("my-client");
    }

    private GoogleTokenVerifier createVerifier(String clientId) {
        return new GoogleTokenVerifier(new OAuth2Properties(new OAuth2Properties.Google(KEYS_URL, clientId)),
                new RestTemplateBuilder().additionalCustomizers(template ->
                        server = MockRestServiceServer.bindTo(template).build()));
    }

    @Test
    void verifiesSignatureAndCachesKeysWithoutSendingCredentialsToGoogle() throws Exception {
        expectKeys(key);
        String token = sign(claims().claim("hd", "example.test"), key);
        var info = verifier.verify(token);
        assertThat(info.email()).isEqualTo("user@example.test");
        assertThat(info.subject()).isEqualTo("google-sub-123");
        assertThat(info.name()).isEqualTo("Test User");
        assertThat(info.picture()).isEqualTo("https://example.test/photo.png");
        assertThat(info.authoritativeEmail()).isTrue();
        assertThat(verifier.verify(token)).isEqualTo(info);
        server.verify();
    }

    @Test
    void rejectsForgedSignature() throws Exception {
        expectKeys(key);
        RSAKey attackerKey = new RSAKeyGenerator(2048).keyID(key.getKeyID()).generate();
        assertThatThrownBy(() -> verifier.verify(sign(claims(), attackerKey)))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refreshesKeysAfterRotation() throws Exception {
        RSAKey rotatedKey = new RSAKeyGenerator(2048).keyID("rotated-key").generate();
        expectKeys(key);
        expectKeys(rotatedKey);
        verifier.verify(sign(claims(), key));
        assertThat(verifier.verify(sign(claims(), rotatedKey)).subject()).isEqualTo("google-sub-123");
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"iss", "aud", "sub", "email", "exp"})
    void rejectsMissingRequiredClaims(String claim) throws Exception {
        expectKeys(key);
        assertThatThrownBy(() -> verifier.verify(sign(claims().claim(claim, null), key)))
                .isInstanceOf(InvalidTokenException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"iss", "aud", "azp"})
    void rejectsForeignIssuerAudienceOrAuthorizedParty(String claim) throws Exception {
        expectKeys(key);
        assertThatThrownBy(() -> verifier.verify(sign(claims().claim(claim, "attacker"), key)))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        expectKeys(key);
        assertThatThrownBy(() -> verifier.verify(sign(claims()
                .expirationTime(Date.from(Instant.now().minusSeconds(1))), key)))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void rejectsMultipleAudiencesWithoutAuthorizedParty() throws Exception {
        expectKeys(key);
        assertThatThrownBy(() -> verifier.verify(sign(claims().audience(List.of("my-client", "other")), key)))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void acceptsLegacyGoogleIssuer() throws Exception {
        expectKeys(key);
        assertThat(verifier.verify(sign(claims().issuer("accounts.google.com"), key)).subject())
                .isEqualTo("google-sub-123");
    }

    @Test
    void rejectsUnverifiedEmail() throws Exception {
        expectKeys(key);
        assertThatThrownBy(() -> verifier.verify(sign(claims().claim("email_verified", false), key)))
                .isInstanceOf(InvalidTokenException.class).hasMessageContaining("error.oauth2.email_not_verified");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void externalEmailIsAuthoritativeOnlyForGoogleHostedDomains(boolean hosted) throws Exception {
        expectKeys(key);
        var claims = claims().claim("email", "user@company.test").claim("hd", hosted ? "company.test" : null);
        assertThat(verifier.verify(sign(claims, key)).authoritativeEmail()).isEqualTo(hosted);
    }

    @Test
    void missingClientIdFailsClosedWithoutNetworkRequest() {
        verifier = createVerifier("");
        assertThatThrownBy(() -> verifier.verify("any-token")).isInstanceOf(ApiExternalException.class);
        server.verify();
    }

    @Test
    void networkFailureReturnsUnavailableWithoutLeakingToken() throws Exception {
        server.expect(requestTo(KEYS_URL)).andRespond(request -> {
            throw new ResourceAccessException("Read timed out: sensitive details");
        });
        assertThatThrownBy(() -> verifier.verify(sign(claims(), key)))
                .isInstanceOf(ApiExternalException.class).hasMessage("error.oauth2.unavailable").hasNoCause();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "invalid", "eyJhbGciOiJub25lIn0.e30."})
    void rejectsMalformedAndUnsignedTokensWithoutNetwork(String token) {
        assertThatThrownBy(() -> verifier.verify(token)).isInstanceOf(InvalidTokenException.class);
        server.verify();
    }

    private JWTClaimsSet.Builder claims() {
        return new JWTClaimsSet.Builder().issuer("https://accounts.google.com").audience("my-client")
                .subject("google-sub-123").issueTime(Date.from(Instant.now().minusSeconds(5)))
                .expirationTime(Date.from(Instant.now().plusSeconds(3600)))
                .claim("email", "user@example.test").claim("email_verified", true)
                .claim("name", "Test User").claim("picture", "https://example.test/photo.png");
    }

    private String sign(JWTClaimsSet.Builder claims, RSAKey signingKey) throws JOSEException {
        SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(signingKey.getKeyID()).build(), claims.build());
        token.sign(new RSASSASigner(signingKey));
        return token.serialize();
    }

    private void expectKeys(RSAKey publishedKey) {
        server.expect(requestTo(KEYS_URL)).andRespond(withSuccess(
                new JWKSet(publishedKey.toPublicJWK()).toString(), MediaType.APPLICATION_JSON));
    }
}
