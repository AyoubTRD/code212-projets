# Contrôleur Jenkins servant aussi d'agent Linux de TP : Git, JDK 21, Maven, curl et client Docker.
FROM maven:3.9.16-eclipse-temurin-17 AS maven
FROM docker:cli AS docker

FROM jenkins/jenkins:2.580.3-lts-jdk21
USER root
COPY --from=maven /usr/share/maven /usr/share/maven
RUN ln -s /usr/share/maven/bin/mvn /usr/local/bin/mvn
COPY --from=docker /usr/local/bin/docker /usr/local/bin/docker
USER jenkins
COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt
