FROM jenkins/jenkins:lts-jdk21

USER root

# Docker CLI so pipeline jobs can docker build/push (daemon stays on the host;
# the socket is mounted by docker-compose.yml and group_add gives access).
# On Debian trixie the client is its own package (docker.io is daemon-only).
RUN apt-get update \
    && apt-get install -y --no-install-recommends docker.io docker-cli \
    && rm -rf /var/lib/apt/lists/*

# Maven 3.9.x (reuses the image's own JDK 21 - no extra JDK installed)
ARG MAVEN_VERSION=3.9.9
RUN curl -fsSL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" -o /tmp/maven.tgz \
    && mkdir -p /opt/maven \
    && tar -xzf /tmp/maven.tgz -C /opt/maven --strip-components=1 \
    && ln -s /opt/maven/bin/mvn /usr/local/bin/mvn \
    && rm /tmp/maven.tgz
ENV MAVEN_HOME=/opt/maven

# Plugins required by the per-service Jenkinsfiles:
# - sonar: provides withSonarQubeEnv() used in the Sonar stage
# - docker-workflow: docker build/push steps for the Deploy stage
COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli -f /usr/share/jenkins/ref/plugins.txt

USER jenkins
