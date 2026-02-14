#!/bin/bash
set -e

echo "Building shared module..."
./gradlew shared:build -x test 2>&1 | tail -30

echo ""
echo "Running tests..."
./gradlew shared:test 2>&1 | tail -100
