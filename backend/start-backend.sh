#!/bin/bash

# Build and run the Spring Boot application with environment support

echo "DataSyncerX Backend Startup Script"
echo "=================================="

# Set default profile to dev if not specified
if [ -z "$SPRING_PROFILE" ]; then
    export SPRING_PROFILE=dev
fi

echo "Selected Profile: $SPRING_PROFILE"
echo "Building DataSyncerX Backend..."
mvn clean compile

if [ $? -eq 0 ]; then
    echo "Build successful! Starting application with profile: $SPRING_PROFILE"
    mvn spring-boot:run -Dspring-boot.run.profiles=$SPRING_PROFILE
else
    echo "Build failed!"
    exit 1
fi
