#!/bin/bash

# Build all microservices independently
# Each service is a standalone Maven project

echo ""
echo "Building Ticks Microservices Platform"
echo "=========================================="
echo ""

cd "$(dirname "$0")/.." || exit 1

SERVICES=(
    "eureka-server"
    "api-gateway"
    "auth-service"
    "message-service"
    "workspace-service"
    "notification-service"
)

BUILD_FAILED=0

for service in "${SERVICES[@]}"; do
    echo "Building $service..."
    cd "$service" || exit 1

    if mvn clean package -DskipTests; then
        echo "[SUCCESS] $service built successfully"
    else
        echo "[ERROR] $service build failed"
        BUILD_FAILED=1
    fi

    cd ..
    echo ""
done

echo "=========================================="
if [ $BUILD_FAILED -eq 0 ]; then
    echo "All services built successfully!"
    echo ""
    echo "JAR files location:"
    for service in "${SERVICES[@]}"; do
        echo "  - $service/target/$service-1.0.0.jar"
    done
else
    echo "Some services failed to build"
    exit 1
fi
