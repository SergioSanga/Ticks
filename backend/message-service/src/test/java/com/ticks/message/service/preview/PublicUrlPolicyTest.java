package com.ticks.message.service.preview;

import static org.junit.jupiter.api.Assertions.*;
import java.net.InetAddress;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PublicUrlPolicyTest {
    private final PublicUrlPolicy policy = new PublicUrlPolicy();

    @ParameterizedTest
    @ValueSource(strings = {"0.0.0.0", "10.0.0.1", "127.0.0.1", "169.254.169.254", "172.16.0.1",
            "192.168.1.1", "100.64.0.1", "198.18.0.1", "192.0.0.1", "224.0.0.1", "240.0.0.1",
            "::1", "::", "fc00::1", "fe80::1", "ff02::1", "::ffff:127.0.0.1", "64:ff9b::a00:1",
            "2002:7f00:1::", "2001:db8::1", "2001::1", "3fff::1"})
    void rejectsNonPublicAddresses(String address) throws Exception {
        assertFalse(PublicUrlPolicy.isPublic(InetAddress.getByName(address)));
        assertThrows(IllegalArgumentException.class,
                () -> policy.validate("http://" + (address.contains(":") ? "[" + address + "]" : address)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"8.8.8.8", "1.1.1.1", "2606:4700:4700::1111"})
    void acceptsPublicAddresses(String address) throws Exception {
        assertTrue(PublicUrlPolicy.isPublic(InetAddress.getByName(address)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"file:///etc/passwd", "ftp://8.8.8.8", "http://user:secret@8.8.8.8",
            "http://8.8.8.8:8080", "https://8.8.8.8:80", "http://localhost", "http://2130706433",
            "http://127.1", "//8.8.8.8", "not a URL"})
    void rejectsUnsupportedUrls(String url) {
        assertThrows(IllegalArgumentException.class, () -> policy.validate(url));
    }
}
