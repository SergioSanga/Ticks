#!/usr/bin/env groovy
/* Jenkins init hook: creates (or refreshes) the 'nexus-settings' file
 * credential used by the per-service Jenkinsfiles' Deploy Maven stage.
 *
 * The settings.xml provides:
 *   - Server credentials for the maven-releases / maven-snapshots repos
 *     (must match the IDs in each service's pom.xml distributionManagement).
 *   - A mirror that routes all outbound dependency downloads through Maven Central.
 *
 * Credentials are read from environment variables (with safe defaults) so the
 * same image works across dev/CI without extra configuration.
 *
 * Upserts on every startup: replaces any pre-existing entry named
 * 'nexus-settings' so a wrong config can never shadow this one. */
import jenkins.model.*
import com.cloudbees.plugins.credentials.CredentialsScope
import com.cloudbees.plugins.credentials.SecretBytes
import com.cloudbees.plugins.credentials.SystemCredentialsProvider
import com.cloudbees.plugins.credentials.domains.Domain
import org.jenkinsci.plugins.plaincredentials.impl.FileCredentialsImpl

try {
    def nexusUser = System.getenv('NEXUS_USERNAME') ?: 'admin'
    def nexusPass = System.getenv('NEXUS_PASSWORD') ?: 'P@ssw0rd'

    def settingsContent = """\
<?xml version="1.0" encoding="UTF-8"?>
<settings xmlns="http://apache.org"
          xmlns:xsi="http://w3.org"
          xsi:schemaLocation="http://apache.org http://apache.org">

  <!-- Authentication for Nexus repositories -->
  <servers>
    <server>
      <id>maven-releases</id>
      <username>${nexusUser}</username>
      <password>${nexusPass}</password>
    </server>
    <server>
      <id>maven-snapshots</id>
      <username>${nexusUser}</username>
      <password>${nexusPass}</password>
    </server>
  </servers>

  <!-- Route all outbound dependency downloads through Maven Central -->
  <mirrors>
    <mirror>
      <id>maven-central</id>
      <mirrorOf>*</mirrorOf>
      <name>Maven Central</name>
      <url>https://repo1.maven.org/maven2/</url>
    </mirror>
  </mirrors>

</settings>
"""

    def instance = Jenkins.get()
    def provider = SystemCredentialsProvider.getInstance()

    def hadPrevious = false
    def existing = provider.getCredentials()
    if (existing) {
        def match = existing.find { it instanceof FileCredentialsImpl && it.getId() == 'nexus-settings' }
        if (match) {
            hadPrevious = true
            provider.removeCredentials(Domain.global(), match)
        }
    }

    // FileCredentialsImpl(scope, id, description, fileName: String, secretBytes)
    def credential = new FileCredentialsImpl(
        CredentialsScope.GLOBAL,
        'nexus-settings',
        'Maven settings.xml for Nexus artifact deployment',
        'settings.xml',
        SecretBytes.fromBytes(settingsContent.getBytes('UTF-8'))
    )

    provider.addCredentials(Domain.global(), credential)
    instance.save()

    if (hadPrevious) {
        println "[CI-SEED] Refreshed file credential 'nexus-settings' (user: ${nexusUser})"
    } else {
        println "[CI-SEED] Created file credential 'nexus-settings' (user: ${nexusUser})"
    }
} catch (Throwable t) {
    println "[CI-SEED] ERROR registering nexus-settings credential (non-fatal): ${t}"
}
