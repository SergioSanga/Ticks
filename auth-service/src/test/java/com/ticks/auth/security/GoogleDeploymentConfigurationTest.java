package com.ticks.auth.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class GoogleDeploymentConfigurationTest {
    @Test
    void deploymentMustNotEraseTheGoogleClientId() throws Exception {
        String pipeline = Files.readString(Path.of("Jenkinsfile"));
        assertFalse(pipeline.matches("(?s).*?-e\\s+GOOGLE_CLIENT_ID=\\s.*"),
                "An empty Docker override disables every Google login");
        assertTrue(pipeline.contains("-e GOOGLE_CLIENT_ID "),
                "Docker must inherit the validated client ID");
        int validation = pipeline.indexOf("env.GOOGLE_CLIENT_ID = googleClientId");
        assertTrue(validation >= 0 && validation < pipeline.indexOf("docker rm -f"),
                "Validate Google configuration before replacing the running service");
        assertTrue(pipeline.contains("error('Set GOOGLE_CLIENT_ID"),
                "Missing Google configuration must stop deployment");
    }
}
