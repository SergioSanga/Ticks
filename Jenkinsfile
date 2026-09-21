#!/usr/bin/env groovy

def APP_NAME = 'ticks-frontend'
def REPO_URL = 'https://git.digitalharborbolivia.com:8081/bootcampv8/syncro/ticks-frontend.git'
def SONARQUBE_SERVER = 'SonarQube'

pipeline {
    agent { label 'node22' }

    options {
        skipDefaultCheckout(true)
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
        timestamps()
    }

    parameters {
        string(name: 'BRANCH', defaultValue: 'main', description: 'Branch to checkout, build and deploy')
        booleanParam(name: 'RUN_SONAR', defaultValue: false, description: 'Run SonarQube static analysis?')
        string(name: 'GIT_CREDENTIALS', defaultValue: '', description: 'Jenkins credential ID for repo access')
        booleanParam(name: 'DOCKER_PUSH', defaultValue: false,
            description: 'Push Docker image to the registry?')
        booleanParam(name: 'DEPLOY', defaultValue: false,
            description: 'Deploy the service in the environment? Opt-in and requires manual approval.')
        string(name: 'DOCKER_REGISTRY', defaultValue: 'docker.io',
            description: 'Registry host (docker.io for Docker Hub, or a private registry host/prefix)')
        string(name: 'DOCKERHUB_USERNAME', defaultValue: '',
            description: 'Docker Hub namespace (your Docker Hub username). Required when DOCKER_REGISTRY is docker.io')
        string(name: 'DOCKER_CREDENTIALS_ID', defaultValue: 'docker-registry',
            description: 'Jenkins Username/password credential ID used for docker login')
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    def credId = params.GIT_CREDENTIALS
                    if (credId) {
                        git branch: params.BRANCH, url: REPO_URL, poll: false, credentialsId: credId
                    } else {
                        git branch: params.BRANCH, url: REPO_URL, poll: false
                    }
                }
            }
        }

        stage('Build & Test') {
            steps {
                sh 'npm ci'
                sh 'npm run lint'
                sh 'npm test'
                sh 'npm run build'
            }
            post {
                success {
                    archiveArtifacts artifacts: 'dist/ticks-app/browser/**', fingerprint: true
                    archiveArtifacts artifacts: 'coverage/lcov-report/**', fingerprint: true
                }
            }
        }

        stage('Sonar') {
            when {
                expression { params.RUN_SONAR }
            }
            steps {
                withSonarQubeEnv(SONARQUBE_SERVER) {
                    sh """
                        docker run --rm -u 1000:1000 --network ticks-backend_ticks-network \\
                            -v ticks-backend_jenkins-data:/var/jenkins_home \\
                            -e SONAR_HOST_URL="\$SONAR_HOST_URL" \\
                            -e SONAR_TOKEN="\$SONAR_AUTH_TOKEN" \\
                            -w "\${WORKSPACE}" sonarsource/sonar-scanner-cli \\
                            -Dsonar.projectKey=${APP_NAME} \\
                            -Dsonar.projectName=${APP_NAME} \\
                            -Dsonar.sources=src \\
                            -Dsonar.tests=src \\
                            -Dsonar.test.inclusions=**/*.spec.ts \\
                            -Dsonar.typescript.tsconfigPath=tsconfig.app.json \\
                            -Dsonar.javascript.lcov.reportPaths=coverage/lcov.info \\
                            -Dsonar.exclusions=src/environments/**,src/main.ts,src/polyfills.ts
                    """
                }
            }
        }

        stage('Docker Build') {
            steps {
                script {
                    env.GIT_SHA = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                    env.IMAGE = "${APP_NAME}:${env.BUILD_NUMBER}"
                    sh "docker build -t ${env.IMAGE} -t ${APP_NAME}:${env.GIT_SHA} -t ${APP_NAME}:latest ."
                }
            }
        }

        stage('Publish Image') {
            when {
                expression { params.DOCKER_PUSH }
            }
            steps {
                script {
                    def registryHost = (params.DOCKER_REGISTRY ?: 'docker.io').trim()
                    def namespace = params.DOCKERHUB_USERNAME ?: ''
                    env.REGISTRY_HOST = registryHost.split('/')[0]
                    env.PUBLISH_PREFIX = namespace ? "${registryHost}/${namespace}" : registryHost
                }
                withCredentials([usernamePassword(
                    credentialsId: params.DOCKER_CREDENTIALS_ID,
                    usernameVariable: 'REGISTRY_USER',
                    passwordVariable: 'REGISTRY_PASS')]) {
                    sh """
                        echo "\$REGISTRY_PASS" | docker login \$REGISTRY_HOST -u "\$REGISTRY_USER" --password-stdin
                        docker tag ${env.IMAGE} \$PUBLISH_PREFIX/${APP_NAME}:${env.BUILD_NUMBER}
                        docker tag ${APP_NAME}:${env.GIT_SHA} \$PUBLISH_PREFIX/${APP_NAME}:${env.GIT_SHA}
                        docker tag ${APP_NAME}:latest \$PUBLISH_PREFIX/${APP_NAME}:latest
                        docker push \$PUBLISH_PREFIX/${APP_NAME}:${env.BUILD_NUMBER}
                        docker push \$PUBLISH_PREFIX/${APP_NAME}:${env.GIT_SHA}
                        docker push \$PUBLISH_PREFIX/${APP_NAME}:latest
                    """
                }
            }
        }

        stage('Deploy') {
            when {
                beforeInput true
                expression { params.DEPLOY }
            }
            input {
                message "Deploy ${APP_NAME}:${env.BUILD_NUMBER} to production? Approve to continue."
                ok "Deploy"
                submitterParameter 'APPROVER'
            }
            steps {
                echo "Deploying ${APP_NAME}"
                sh """
                    set -eu
                    docker network create ticks-backend_ticks-network >/dev/null 2>&1 || true
                    docker rm -f ${APP_NAME} >/dev/null 2>&1 || true
                    docker run -d --name ${APP_NAME} --network ticks-backend_ticks-network --restart unless-stopped \\
                        -p 80:8080 \\
                        ${env.IMAGE}
                """
                sh """
                    set +e
                    for i in \$(seq 1 30); do
                        if [ "\$(docker inspect -f '{{.State.Running}}' ${APP_NAME} 2>/dev/null)" = true ] && \\
                           docker exec ${APP_NAME} wget -q -O /dev/null http://localhost:8080/ 2>/dev/null; then
                            echo "${APP_NAME} is up and serving."
                            exit 0
                        fi
                        sleep 5
                    done
                    echo "${APP_NAME} did not become ready. Last 50 log lines:"
                    docker logs --tail 50 ${APP_NAME}
                    exit 1
                """
            }
        }
    }

    post {
        always {
            cleanWs()
        }
        failure {
            echo "Pipeline FAILED for ${APP_NAME} (branch: ${params.BRANCH}, build: ${env.BUILD_NUMBER})"
        }
        success {
            echo "Pipeline succeeded for ${APP_NAME} (branch: ${params.BRANCH}, build: ${env.BUILD_NUMBER})"
        }
    }
}