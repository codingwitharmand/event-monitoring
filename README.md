# Event Monitoring

A Spring Boot 3 application that demonstrates real‑time event monitoring using Kafka and WebSockets. It exposes REST endpoints to publish events, consumes them from Kafka, and streams the most recent events to a web UI over WebSocket. Includes tests and a docker-compose file to run Kafka locally.

## Features
- Publish events via REST API and forward them to Kafka
- Consume events from Kafka and retain a recent in‑memory list
- WebSocket endpoint to push updates to connected clients
- Simple web UI to visualize events in real time
- Integration and unit tests

## Tech Stack
- Java 21, Spring Boot 3
- Spring Web, WebSocket
- Apache Kafka (via spring-kafka)
- Lombok for boilerplate reduction
- JUnit 5 and Mockito for testing

## Project Structure
- src/main/java/com/cwa/eventmonitoring
  - controller/EventController.java: REST endpoints to create and list events
  - service/EventProducerService.java: Sends events to Kafka
  - service/EventConsumerService.java: Consumes events and maintains recent events
  - config/KafkaTopicConfig.java: Kafka topic configuration
  - config/WebSocketConfig.java: WebSocket configuration
  - dto/Event.java: Event DTO
- src/main/resources
  - application.yml: App configuration (Kafka, etc.)
  - static/index.html and static/app.js: Simple UI
- docker-compose.yml: Local Kafka/kRaft setup
- pom.xml: Maven configuration

## Prerequisites
- Java 21+
- Maven 3.9+
- Docker and Docker Compose (if running Kafka locally using docker-compose)

## Getting Started

### 1. Clone and build
```
git clone https://github.com/codingwitharmand/event-monitoring.git
cd event-monitoring
mvn clean package
```

### 2. Start Kafka locally (optional but recommended)
Use the provided docker-compose file to spin up Kafka (and kRaft if configured there):
```
docker compose up -d
```
This will start the Kafka broker on the ports defined in docker-compose.yml.

### 3. Configure application
Review src/main/resources/application.yml and adjust Kafka bootstrap servers, topics, and other settings as needed.

### 4. Run the application
```
mvn spring-boot:run
```
The app will start on http://localhost:8080 by default.

## Usage

### REST API
- POST /api/events
  - Body: { "message": "Your event message" }
  - The server will assign id and timestamp, send to Kafka, and return the created event.
- GET /api/events
  - Returns the list of recent events collected by the consumer.

Example with curl:
```
curl -X POST http://localhost:8080/api/events \
  -H 'Content-Type: application/json' \
  -d '{"message":"Hello Kafka"}'

curl http://localhost:8080/api/events
```

### Web UI
Open http://localhost:8080 in a browser to see events stream in real time. The page uses a WebSocket connection to receive updates.

## Testing
Run all tests:
```
mvn test
```

## Notes and Caveats
- The in‑memory storage for recent events is not persistent and is intended for demo purposes only.
- Make sure Kafka is reachable by the application; otherwise, producer/consumer operations will fail.
