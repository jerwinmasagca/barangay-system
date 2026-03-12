#!/bin/bash

# Barangay System - Run Script for Linux/macOS

echo "=========================================="
echo "Building Barangay System..."
echo "=========================================="

mvn clean package -q

if [ $? -eq 0 ]; then
    echo ""
    echo "✓ Build successful!"
    echo ""
    echo "=========================================="
    echo "Starting Barangay System..."
    echo "=========================================="
    echo ""
    
    java -jar target/barangay-system.jar
else
    echo ""
    echo "✗ Build failed. Please check the errors above."
    exit 1
fi
