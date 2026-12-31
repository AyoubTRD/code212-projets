FROM eclipse-temurin:17-jre-jammy
ARG COMMIT
LABEL org.opencontainers.image.revision=$COMMIT
COPY target/code212-projets-1.0.0.jar /app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-Dcode212.host=0.0.0.0","-jar","/app.jar"]
HEALTHCHECK --interval=2s --timeout=3s --retries=5 CMD bash -ec 'exec 3<>/dev/tcp/127.0.0.1/8080; printf "GET /health HTTP/1.0\r\n\r\n" >&3; response=$(cat <&3); [[ $response == HTTP/*" 200 "* && ${response##*$'"'"'\n'"'"'} == ok ]]'
