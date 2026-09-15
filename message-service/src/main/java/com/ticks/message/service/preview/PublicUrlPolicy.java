package com.ticks.message.service.preview;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import org.apache.hc.client5.http.DnsResolver;

public class PublicUrlPolicy implements DnsResolver {
    public URI validate(String url) {
        URI uri = URI.create(url);
        String scheme = uri.getScheme();
        if (url.length() > 2048 || uri.getHost() == null || uri.getUserInfo() != null
                || !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))
                || (uri.getPort() != -1 && uri.getPort() != ("https".equalsIgnoreCase(scheme) ? 443 : 80))) {
            throw new IllegalArgumentException("Unsupported preview URL");
        }
        try {
            resolve(uri.getHost());
        } catch (UnknownHostException exception) {
            throw new IllegalArgumentException("Preview destination is not public", exception);
        }
        return uri;
    }

    @Override
    public InetAddress[] resolve(String host) throws UnknownHostException {
        InetAddress[] addresses = InetAddress.getAllByName(host);
        for (InetAddress address : addresses) {
            if (!isPublic(address)) {
                throw new UnknownHostException("Preview destination is not public");
            }
        }
        return addresses;
    }

    @Override
    public String resolveCanonicalHostname(String host) throws UnknownHostException {
        resolve(host);
        return host;
    }

    static boolean isPublic(InetAddress address) {
        byte[] bytes = address.getAddress();
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        int first = bytes[0] & 255;
        int second = bytes[1] & 255;
        if (bytes.length == 16) {
            // Only global unicast; exclude transition, documentation and special-purpose ranges.
            return (first & 0xe0) == 0x20
                    && !(first == 0x20 && second == 0x01 && (bytes[2] & 255) < 2)
                    && !(first == 0x20 && second == 0x01 && (bytes[2] & 255) == 0x0d && (bytes[3] & 255) == 0xb8)
                    && !(first == 0x20 && second == 0x02)
                    && !(first == 0x3f && (second & 0xf0) == 0xf0);
        }
        return first != 0 && first != 10 && first != 127 && first < 224
                && !(first == 100 && second >= 64 && second <= 127)
                && !(first == 169 && second == 254)
                && !(first == 172 && second >= 16 && second <= 31)
                && !(first == 192 && (second == 0 || second == 168 || second == 2
                    || (second == 88 && (bytes[2] & 255) == 99)))
                && !(first == 198 && (second == 18 || second == 19 || second == 51))
                && !(first == 203 && second == 0);
    }
}
