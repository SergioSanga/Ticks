#!/bin/bash

set -e

echo "Starting all services with Docker Compose..."

docker-compose up --build

echo "All services started!"
