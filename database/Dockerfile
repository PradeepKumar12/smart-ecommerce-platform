FROM maven:3.9-eclipse-temurin-11 AS h2-dependency

WORKDIR /workspace
COPY backend/pom.xml ./pom.xml
RUN mvn -B -ntp dependency:copy-dependencies \
    -DincludeArtifactIds=h2 \
    -DincludeScope=runtime \
    -DoutputDirectory=/h2

FROM eclipse-temurin:11-jre-jammy

RUN groupadd --system --gid 10002 h2 \
    && useradd --system --uid 10002 --gid h2 --home-dir /data \
        --shell /usr/sbin/nologin h2 \
    && mkdir -p /data /opt/h2 \
    && chown -R h2:h2 /data /opt/h2

COPY --from=h2-dependency --chown=h2:h2 /h2/h2-*.jar /opt/h2/h2.jar

USER 10002:10002
WORKDIR /data
EXPOSE 9092

HEALTHCHECK --interval=10s --timeout=3s --start-period=15s --retries=10 \
    CMD ["java", "-cp", "/opt/h2/h2.jar", "org.h2.tools.Shell", \
        "-url", "jdbc:h2:tcp://127.0.0.1:9092/ecommerce;MODE=MySQL;DB_CLOSE_ON_EXIT=FALSE", \
        "-user", "sa", "-password", "", "-sql", "SELECT 1"]

ENTRYPOINT ["java", "-cp", "/opt/h2/h2.jar", "org.h2.tools.Server", \
    "-tcp", "-tcpAllowOthers", "-tcpPort", "9092", "-baseDir", "/data", "-ifNotExists"]
