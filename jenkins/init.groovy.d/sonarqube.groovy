#!/usr/bin/env groovy
/* Jenkins init hook: registers/refreshes the SonarQube server used by the
 * per-service Jenkinsfiles (they reference withSonarQubeEnv('SonarQube')).
 *
 * SonarQube 26.x requires authentication for analyses, so the installation
 * references a 'Secret text' Jenkins credential ('sonarqube-token') holding
 * a SonarQube Global Analysis Token (squ_...). withSonarQubeEnv injects it
 * as SONAR_TOKEN, which mvn sonar picks up automatically.
 *
 * Upserts on every startup: replaces any pre-existing (e.g. hand-created or
 * stale) entry named 'SonarQube' so a wrong config can never shadow this one. */
import jenkins.model.*
import hudson.plugins.sonar.SonarGlobalConfiguration
import hudson.plugins.sonar.SonarInstallation

try {
    def sonarHostUrl = 'http://sonarqube:9000'
    def credId = 'sonarqube-token'   // 'Secret text' credential with a SonarQube analysis token

    def inst = Jenkins.get()
    def desc = inst.getDescriptorByType(SonarGlobalConfiguration.class)

    def hadPrevious = SonarInstallation.get('SonarQube') != null
    // 9-arg ctor (verified against sonar plugin 2.19 bytecode):
    // (name, serverUrl, credentialsId, serverAuthenticationToken, webhookSecretId,
    //  additionalAnalysisProperties, mojoVersion, additionalProperties, triggers)
    // NOTE: do NOT use the 7-arg ctor - its 3rd param is the raw token, not a
    // credentials ID (it silently misassigns serverUrl/credentialsId).
    def sonar = new SonarInstallation(
        'SonarQube',           // name - must match the Jenkinsfiles
        sonarHostUrl,          // serverUrl
        credId,                // credentials ID -> injected as SONAR_TOKEN by withSonarQubeEnv
        null,                  // serverAuthenticationToken (Secret) - unused when credentialsId is set
        null,                  // webhookSecretId
        null,                  // additional analysis properties
        null,                  // mojoVersion (plugin default)
        null,                  // additional properties
        null                   // triggers
    )

    def installations = (desc.getInstallations() ?: []).toList().findAll { it.getName() != 'SonarQube' }
    installations << sonar
    desc.setInstallations(installations.toArray(new SonarInstallation[0]))
    desc.save()

    if (hadPrevious) {
        println "[CI-SEED] Refreshed SonarQube server 'SonarQube' -> ${sonarHostUrl} (credentialsId: ${credId})"
    } else {
        println "[CI-SEED] Registered SonarQube server 'SonarQube' -> ${sonarHostUrl} (credentialsId: ${credId})"
    }
} catch (Throwable t) {
    println "[CI-SEED] ERROR registering SonarQube (non-fatal): ${t}"
}
