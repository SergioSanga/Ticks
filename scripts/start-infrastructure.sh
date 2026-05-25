#!/bin/bash

set -e

echo "Starting infrastructure services..."

docker-compose up -d auth-db message-db workspace-db notification-db redis zookeeper kafka

echo "Waiting for services to be healthy..."
sleep 30

echo "Infrastructure is ready!"
echo ""
echo "PostgreSQL Databases:"
echo "  - Auth DB:         localhost:5433"
echo "  - Message DB:      localhost:5434"
echo "  - Workspace DB:    localhost:5435"
echo "  - Notification DB: localhost:5436"
echo ""
echo "Message Broker:"
echo "  - Kafka:           localhost:9092"
echo ""
echo "Cache:"
echo "  - Redis:           localhost:6379"
