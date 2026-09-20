#!/usr/bin/env groovy
/* Jenkins init hook: assigns the 'maven-java21' label to the built-in node
 * (the controller), whose image ships JDK 21 + Maven and has Docker via the
 * mounted host socket. All pipelines (`agent { label 'maven-java21' }`) are
 * pinned to this node so they can never land on an executor without Docker/
 * Maven. Idempotent: only sets/saves when the label is missing. */
import jenkins.model.*

try {
    def jenkins = Jenkins.get()
    if (!jenkins.getLabelString().contains('maven-java21')) {
        jenkins.setLabelString('maven-java21')
        jenkins.save()
        println "[CI-SEED] Assigned label 'maven-java21' to the built-in node"
    } else {
        println "[CI-SEED] Label 'maven-java21' already set on the built-in node"
    }
} catch (Throwable t) {
    println "[CI-SEED] ERROR assigning built-in node label (non-fatal): ${t}"
}