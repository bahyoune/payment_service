# ----------- BUILD IMAGE -----------
FROM eclipse-temurin:21-jre-alpine

# Create app directory
WORKDIR /app

# Copy jar + agent
# Agent is use for Observability
COPY target/PaymentService-3.0.1-SNAPSHOT.jar app.jar
COPY opentelemetry-javaagent.jar /app/opentelemetry-javaagent.jar

# Expose port
EXPOSE 8081

# Set environment variables
ENV OTEL_EXPORTER_OTLP_ENDPOINT=http://otel-collector:4317
ENV OTEL_EXPORTER_OTLP_PROTOCOL=grpc
ENV OTEL_SERVICE_NAME=payment-service
ENV OTEL_RESOURCE_ATTRIBUTES="service.name=payment-service,env=docker"
ENV OTEL_INSTRUMENTATION_JVM_METRICS_ENABLED=true



# Run app
ENTRYPOINT ["java", "-javaagent:/app/opentelemetry-javaagent.jar","-jar","app.jar"]

