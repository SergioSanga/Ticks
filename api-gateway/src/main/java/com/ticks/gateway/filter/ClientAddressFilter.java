package com.ticks.gateway.filter;

import io.netty.util.NetUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ClientAddressFilter implements WebFilter, Ordered {
    private static final String FORWARDED_FOR = "X-Forwarded-For";
    private final Set<String> trustedProxies;

    public ClientAddressFilter(@Value("${application.security.trusted-proxy-addresses:}") String addresses) {
        trustedProxies = Arrays.stream(addresses.split(","))
                .map(String::trim).filter(address -> !address.isEmpty())
                .map(address -> {
                    if (!NetUtil.isValidIpV4Address(address) && !NetUtil.isValidIpV6Address(address)) {
                        throw new IllegalArgumentException("Trusted proxies must be literal IP addresses");
                    }
                    return NetUtil.createInetAddressFromIpAddressString(address).getHostAddress();
                }).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        InetSocketAddress clientAddress = resolveClientAddress(exchange.getRequest());
        ServerHttpRequest request = exchange.getRequest().mutate()
                .remoteAddress(clientAddress)
                .headers(headers -> {
                    headers.keySet().removeIf(name -> name.equalsIgnoreCase("Forwarded")
                            || name.equalsIgnoreCase("X-Real-IP")
                            || name.toLowerCase(Locale.ROOT).startsWith("x-forwarded-"));
                    if (clientAddress != null && clientAddress.getAddress() != null) {
                        headers.set(FORWARDED_FOR, clientAddress.getAddress().getHostAddress());
                    }
                }).build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    private InetSocketAddress resolveClientAddress(ServerHttpRequest request) {
        InetSocketAddress peer = request.getRemoteAddress();
        if (peer == null || peer.getAddress() == null
                || !trustedProxies.contains(peer.getAddress().getHostAddress())) {
            return peer;
        }
        List<String> values = request.getHeaders().get(FORWARDED_FOR);
        if (values == null || values.isEmpty()) {
            return peer;
        }
        // The directly connected trusted proxy must append or overwrite the client IP.
        String lastHeader = values.get(values.size() - 1);
        String clientIp = lastHeader.substring(lastHeader.lastIndexOf(',') + 1).trim();
        if (!NetUtil.isValidIpV4Address(clientIp) && !NetUtil.isValidIpV6Address(clientIp)) {
            return peer;
        }
        return new InetSocketAddress(NetUtil.createInetAddressFromIpAddressString(clientIp), 0);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
