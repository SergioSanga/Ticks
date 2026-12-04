package com.ticks.file.config;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class S3ConfigTest {
    @Test
    void signsForPublicEndpointWhileUploadsKeepInternalEndpoint() {
        var properties = properties("http://localhost:9000");
        var config = new S3Config();
        try (var client = config.s3Client(properties);
             var signer = config.s3Presigner(properties)) {
            assertThat(client.serviceClientConfiguration().endpointOverride().orElseThrow().getHost())
                    .isEqualTo("minio");
            var url = signer.presignGetObject(request()).url();
            assertThat(url.getHost()).isEqualTo("localhost");
            assertThat(url.getPath()).isEqualTo("/ticks-files/test.txt");
            assertThat(url.getQuery()).contains("X-Amz-Signature=");
        }
    }

    @Test
    void preservesExistingEndpointWhenPublicEndpointIsNotConfigured() {
        for (String endpoint : new String[]{null, "", " "}) {
            try (var signer = new S3Config().s3Presigner(properties(endpoint))) {
                assertThat(signer.presignGetObject(request()).url().getHost()).isEqualTo("minio");
            }
        }
    }

    private StorageProperties properties(String publicEndpoint) {
        return new StorageProperties("http://minio:9000", "ticks-files", "us-east-1",
                "test-access", "test-secret", 60, publicEndpoint);
    }

    private GetObjectPresignRequest request() {
        return GetObjectPresignRequest.builder().signatureDuration(Duration.ofMinutes(5))
                .getObjectRequest(GetObjectRequest.builder().bucket("ticks-files").key("test.txt").build())
                .build();
    }
}
