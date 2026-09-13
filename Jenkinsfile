// Agent requirements: Git, JDK 21, Maven 3.9+, sha256sum and Docker for Testcontainers.
// Jenkins plugins: Pipeline, Git, Credentials Binding, JUnit, Timestamper and SonarQube Scanner.
// Load this file from a trusted SCM branch, independently of the BRANCH parameter.
// Configure SONARQUBE_INSTALLATION (default: SonarQube) and its analysis credential.
// Configure MAVEN_DEPLOY_URL, MAVEN_DEPLOY_REPOSITORY_ID and
// MAVEN_SETTINGS_CREDENTIAL_ID (Secret file containing settings.xml with that server ID).
// DEPLOY_BRANCH defaults to develop. Restrict job configuration to trusted maintainers.
// Deploy publishes existing JARs and POMs; it does not start application services.
// Release versions must be unique in an immutable repository; do not enable overwrites.

def projects = [
    'eureka-server', 'config-server', 'api-gateway', 'auth-service',
    'message-service', 'workspace-service', 'notification-service', 'file-service'
]

pipeline {
    agent { label 'maven-java21' }

    parameters {
        string(name: 'BRANCH', defaultValue: 'develop', description: 'Git branch to build.')
        booleanParam(name: 'RUN_SONAR', defaultValue: true,
            description: 'Run SonarQube analysis and require a passing Quality Gate.')
    }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        timeout(time: 120, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '15', artifactNumToKeepStr: '5'))
        timestamps()
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    if (!params.BRANCH?.trim() || params.BRANCH != params.BRANCH.trim()) {
                        error('BRANCH must be a non-empty Git branch without surrounding whitespace.')
                    }
                    withEnv(["REQUESTED_BRANCH=${params.BRANCH}"]) {
                        sh 'git check-ref-format "refs/heads/$REQUESTED_BRANCH"'
                    }
                    // Only the requested head is fetched; tags and fallback branches are excluded.
                    deleteDir()
                    checkout([
                        $class: 'GitSCM',
                        branches: [[name: "refs/remotes/origin/${params.BRANCH}"]],
                        userRemoteConfigs: [[
                            url: scm.userRemoteConfigs[0].url,
                            credentialsId: scm.userRemoteConfigs[0].credentialsId,
                            refspec: "+refs/heads/${params.BRANCH}:refs/remotes/origin/${params.BRANCH}"
                        ]],
                        extensions: [[$class: 'CloneOption', honorRefspec: true, noTags: true]]
                    ])
                    env.SOURCE_COMMIT = sh(script: 'git rev-parse HEAD', returnStdout: true).trim()
                    echo "Building ${params.BRANCH} at ${env.SOURCE_COMMIT}"
                    projects.each { project ->
                        if (!fileExists("${project}/pom.xml")) {
                            error("Missing Maven project: ${project}/pom.xml")
                        }
                    }
                }
            }
        }

        stage('Build') {
            steps {
                sh 'java -version && mvn --version && docker info > /dev/null'
                script {
                    // Older Testcontainers clients need an explicit API version on recent Docker engines.
                    env.DOCKER_API_VERSION = sh(
                        script: "docker version --format '{{.Server.APIVersion}}'", returnStdout: true
                    ).trim()
                    projects.each { project ->
                        dir(project) {
                            sh 'mvn --batch-mode --no-transfer-progress "-Dapi.version=$DOCKER_API_VERSION" -Dspring.cloud.config.enabled=false clean verify'
                            sh '''
                                set -eu
                                set -- target/*.jar
                                test "$#" -eq 1 && test -f "$1"
                                sha256sum "$1" pom.xml > target/build.sha256
                            '''
                        }
                    }
                }
            }
            post {
                always {
                    junit testResults: '**/target/surefire-reports/TEST-*.xml,**/target/failsafe-reports/TEST-*.xml',
                        allowEmptyResults: true
                }
                success {
                    archiveArtifacts artifacts: '*/target/*.jar,*/target/build.sha256,*/pom.xml', fingerprint: true
                }
            }
        }

        stage('Sonar') {
            when { expression { params.RUN_SONAR } }
            steps {
                script {
                    // Separate branch projects also work without commercial branch-analysis support.
                    withEnv(["REQUESTED_BRANCH=${params.BRANCH}"]) {
                        env.SONAR_BRANCH_KEY = sh(
                            script: 'printf "%s" "$REQUESTED_BRANCH" | sha256sum | cut -d " " -f 1',
                            returnStdout: true
                        ).trim()
                    }
                    projects.each { project ->
                        dir(project) {
                            withSonarQubeEnv(env.SONARQUBE_INSTALLATION ?: 'SonarQube') {
                                withEnv(["SONAR_PROJECT_KEY=ticks-backend:${project}:${env.SONAR_BRANCH_KEY}"]) {
                                    // Each scan waits for its own gate before the next project starts.
                                    sh '''
                                        set +x
                                        export SONAR_TOKEN="$SONAR_AUTH_TOKEN"
                                        mvn --batch-mode --no-transfer-progress \
                                            org.sonarsource.scanner.maven:sonar-maven-plugin:5.7.0.6970:sonar \
                                            "-Dsonar.projectKey=$SONAR_PROJECT_KEY" \
                                            -Dsonar.qualitygate.wait=true \
                                            -Dsonar.qualitygate.timeout=300
                                    '''
                                }
                            }
                        }
                    }
                }
            }
        }

        stage('Deploy') {
            steps {
                script {
                    if (currentBuild.currentResult != 'SUCCESS') {
                        error('Deployment requires a successful build and all requested checks.')
                    }
                    if (params.BRANCH != (env.DEPLOY_BRANCH ?: 'develop')) {
                        error('Publication is restricted to DEPLOY_BRANCH (default: develop).')
                    }
                    ['MAVEN_DEPLOY_URL', 'MAVEN_DEPLOY_REPOSITORY_ID', 'MAVEN_SETTINGS_CREDENTIAL_ID'].each { name ->
                        if (!env."${name}"?.trim()) {
                            error("Configure ${name} in Jenkins before publishing Maven artifacts.")
                        }
                    }
                    if (!env.MAVEN_DEPLOY_URL.startsWith('https://')) {
                        error('MAVEN_DEPLOY_URL must use HTTPS; configure certificates on the agent.')
                    }
                    // Validate every artifact before starting any remote publication.
                    projects.each { project ->
                        dir(project) { sh 'sha256sum --check target/build.sha256' }
                    }
                    withCredentials([file(credentialsId: env.MAVEN_SETTINGS_CREDENTIAL_ID, variable: 'MAVEN_SETTINGS')]) {
                        projects.each { project ->
                            dir(project) {
                                sh '''
                                    set +x
                                    set -eu
                                    set -- target/*.jar
                                    test "$#" -eq 1 && test -f "$1"
                                    mvn --batch-mode --no-transfer-progress --settings "$MAVEN_SETTINGS" \
                                        org.apache.maven.plugins:maven-deploy-plugin:3.1.4:deploy-file \
                                        "-Dfile=$1" -DpomFile=pom.xml \
                                        "-DrepositoryId=$MAVEN_DEPLOY_REPOSITORY_ID" \
                                        "-Durl=$MAVEN_DEPLOY_URL"
                                '''
                            }
                        }
                    }
                }
            }
        }
    }
}
