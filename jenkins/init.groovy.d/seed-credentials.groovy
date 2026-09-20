#!/usr/bin/env groovy
/* Jenkins init hook: seeds the credentials referenced by the per-service
 * Jenkinsfiles' Deploy stages:
 *   - ticks-db                  Username/password  <- DB_USERNAME / DB_PASSWORD
 *   - jwt-secret                Secret text       <- JWT_SECRET_KEY
 *   - s3-credentials            Username/password <- S3_ACCESS_KEY / S3_SECRET_KEY
 *     (username = access key, password = secret key)
 *   - config-repo-credentials   Username/password <- CONFIG_REPO_USERNAME /
 *     CONFIG_REPO_PASSWORD (skipped unless both are set)
 *
 * Values come from environment variables (with dev defaults matching this
 * compose file) so the same image works across dev/CI. Upserts on every
 * startup: a stale entry with the same ID can never shadow these, mirroring
 * nexus-settings.groovy. */
import jenkins.model.*
import com.cloudbees.plugins.credentials.CredentialsScope
import com.cloudbees.plugins.credentials.SystemCredentialsProvider
import com.cloudbees.plugins.credentials.domains.Domain
import com.cloudbees.plugins.credentials.impl.UsernamePasswordCredentialsImpl
import org.jenkinsci.plugins.plaincredentials.impl.StringCredentialsImpl
import hudson.util.Secret

try {
    def env = System.getenv()
    def provider = SystemCredentialsProvider.getInstance()

    def removeIfPresent = { id ->
        def removed = false
        def existing = provider.getCredentials()
        if (existing) {
            def match = existing.find { it.getId() == id }
            if (match) {
                provider.removeCredentials(Domain.global(), match)
                removed = true
            }
        }
        removed
    }

    def addUserPass = { id, description, username, password ->
        if (removeIfPresent(id)) {
            println "[CI-SEED] Refreshed credential '${id}' (user: ${username})"
        } else {
            println "[CI-SEED] Created credential '${id}' (user: ${username})"
        }
        provider.addCredentials(Domain.global(),
            new UsernamePasswordCredentialsImpl(CredentialsScope.GLOBAL, id, description, username, password))
    }

    def addSecretText = { id, description, value ->
        if (removeIfPresent(id)) {
            println "[CI-SEED] Refreshed credential '${id}'"
        } else {
            println "[CI-SEED] Created credential '${id}'"
        }
        provider.addCredentials(Domain.global(),
            new StringCredentialsImpl(CredentialsScope.GLOBAL, id, description, Secret.fromString(value)))
    }

    def dbUser   = env['DB_USERNAME'] ?: 'postgres'
    def dbPass   = env['DB_PASSWORD'] ?: 'postgres'
    def jwtKey   = env['JWT_SECRET_KEY'] ?: 'AE4MmrfIyD0+gEhZ0mYSfybvWE2zCh8cMe1/+T54eKQ='
    def s3Key    = env['S3_ACCESS_KEY'] ?: 'minioadmin'
    def s3Secret = env['S3_SECRET_KEY'] ?: 'minioadmin'

    addUserPass('ticks-db', 'Service database credentials', dbUser, dbPass)
    addSecretText('jwt-secret', 'JWT signing key', jwtKey)
    addUserPass('s3-credentials', 'S3/MinIO access key + secret key', s3Key, s3Secret)

    def repoUser = env['CONFIG_REPO_USERNAME']
    def repoPass = env['CONFIG_REPO_PASSWORD']
    if (repoUser && repoPass) {
        addUserPass('config-repo-credentials', 'Config Git repository credentials', repoUser, repoPass)
    } else {
        println "[CI-SEED] Skipped credential 'config-repo-credentials' (CONFIG_REPO_USERNAME/CONFIG_REPO_PASSWORD not set)"
    }

    Jenkins.get().save()
} catch (Throwable t) {
    println "[CI-SEED] ERROR seeding credentials (non-fatal): ${t}"
}