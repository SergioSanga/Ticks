package com.ticks.gateway.filter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientAddressFilterTest {
    @Test
    void untrustedClientCannotSpoofForwardedHeaders() {
        assertAddress("", "192.0.2.10", "198.51.100.23", "192.0.2.10");
    }

    @Test
    void configuredProxyMustMatchTheActualPeer() {
        assertAddress("192.0.2.11", "192.0.2.10", "198.51.100.23", "192.0.2.10");
    }

    @Test
    void trustedProxyUsesLastAppendedIpNotClientSuppliedPrefix() {
        assertAddress("192.0.2.10", "192.0.2.10", "203.0.113.99, 198.51.100.23", "198.51.100.23");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "unknown", "attacker.example", "198.51.100.23,", "198.51.100.23:80"})
    void malformedProxyValueFallsBackToPeer(String forwarded) {
        assertAddress("192.0.2.10", "192.0.2.10", forwarded, "192.0.2.10");
    }

    @Test
    void supportsIpv6ProxiesAndClients() {
        String client = new InetSocketAddress("2001:db8::2", 0).getAddress().getHostAddress();
        assertAddress("2001:db8::1", "2001:db8::1", "2001:db8::2", client);
    }

    @Test
    void duplicatedHeadersUseOnlyTheFinalProxyValue() {
        var request = MockServerHttpRequest.get("/api/v1/auth/login")
                .remoteAddress(new InetSocketAddress("192.0.2.10", 1234))
                .header("X-Forwarded-For", "203.0.113.99", "198.51.100.23").build();
        new ClientAddressFilter("192.0.2.10").filter(MockServerWebExchange.from(request), exchange -> {
            assertThat(exchange.getRequest().getHeaders().get("X-Forwarded-For"))
                    .containsExactly("198.51.100.23");
            return Mono.empty();
        }).block();
    }

    @Test
    void missingRemoteAddressDiscardsClientHeaders() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/auth/login")
                .header("X-Forwarded-For", "203.0.113.99"));
        new ClientAddressFilter("").filter(exchange, forwarded -> {
            assertThat(forwarded.getRequest().getHeaders()).doesNotContainKey("X-Forwarded-For");
            return Mono.empty();
        }).block();
    }

    @Test
    void rejectsHostnamesAndWildcardProxyConfiguration() {
        assertThatThrownBy(() -> new ClientAddressFilter("*"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClientAddressFilter("proxy.example.com"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void assertAddress(String proxies, String peer, String forwarded, String expected) {
        var request = MockServerHttpRequest.post("/api/v1/auth/login")
                .remoteAddress(new InetSocketAddress(peer, 1234))
                .header("X-Forwarded-For", forwarded)
                .header("Forwarded", "for=attacker;host=evil.example")
                .header("X-Forwarded-Host", "evil.example")
                .header("X-Forwarded-Proto", "https")
                .header("X-Real-IP", "203.0.113.99").build();
        new ClientAddressFilter(proxies).filter(MockServerWebExchange.from(request), exchange -> {
            assertThat(exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()).isEqualTo(expected);
            assertThat(exchange.getRequest().getHeaders().get("X-Forwarded-For")).containsExactly(expected);
            assertThat(exchange.getRequest().getHeaders())
                    .doesNotContainKeys("Forwarded", "X-Forwarded-Host", "X-Forwarded-Proto", "X-Real-IP");
            return Mono.empty();
        }).block();
    }
}
