#!/usr/bin/env groovy
/* Jenkins init hook: assigns the 'maven-java21' and 'node22' labels to the
 * built-in node (the controller), whose image ships JDK 21 + Maven + Node and
 * has Docker via the mounted host socket. Pipelines pin to these labels
 * (`agent { label 'maven-java21' }` backend, `agent { label 'node22' }`
 * frontend) so they never land on an executor without Docker/Maven/Node.
 * Idempotent: only sets/saves when a label is missing. */
import jenkins.model.*

try {
    def jenkins = Jenkins.get()
    def required = 'maven-java21 node22'
    if (!jenkins.getLabelString().contains('maven-java21') ||
        !jenkins.getLabelString().contains('node22')) {
        jenkins.setLabelString(required)
        jenkins.save()
        println "[CI-SEED] Assigned labels '${required}' to the built-in node"
    } else {
        println "[CI-SEED] Labels '${required}' already set on the built-in node"
    }
} catch (Throwable t) {
    println "[CI-SEED] ERROR assigning built-in node labels (non-fatal): ${t}"
}