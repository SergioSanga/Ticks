#!/usr/bin/env groovy
/* Jenkins init hook: registers the SonarQube server used by the per-service
 * Jenkinsfiles (they reference withSonarQubeEnv('SonarQube')).
 * Runs on every startup; wrapped in try/catch so it can never block startup. */
import jenkins.model.*
import hudson.plugins.sonar.SonarGlobalConfiguration
import hudson.plugins.sonar.SonarInstallation

try {
    def sonarHostUrl = 'http://sonarqube:9000'
    def inst = Jenkins.get()
    def desc = inst.getDescriptorByType(SonarGlobalConfiguration.class)

    if (SonarInstallation.get('SonarQube') == null) {
        def sonar = new SonarInstallation(
            'SonarQube',           // name - must match the Jenkinsfiles
            null,                  // additional actions
            sonarHostUrl,
            null,                  // credentials ID (anonymous analysis by default)
            null,                  // additional args
            null,                  // triggers
            null                   // additional analysis properties
        )
        desc.setInstallations((SonarInstallation[]) [sonar].toArray())
        desc.save()
        println "[CI-SEED] Registered SonarQube server 'SonarQube' -> ${sonarHostUrl}"
    } else {
        println "[CI-SEED] SonarQube server 'SonarQube' already registered"
    }
} catch (Throwable t) {
    println "[CI-SEED] ERROR registering SonarQube (non-fatal): ${t}"
}
