# credit-service
Reactive loans and credit cards, port 8083. Java 17, Boot 4.2, Maven. Run `mvn clean verify`, then `mvn spring-boot:run`. MongoDB defaults to credit_db; Customer Service must run on port 8081.
REST contract: src/main/resources/openapi/credit-api.yaml. DTO records and controller are handwritten to match contract.
- POST /api/v1/credits or /api/v1/credit-cards : {"customerId":"...","creditLimit":1000}
- GET collection, /{id}, /customer/{customerId}; PUT /{id} with creditLimit; DELETE /{id} closes when debt is zero.
- POST /{id}/payments, /{id}/purchases (cards only): {"amount":100}
- GET /{id}/movements, /{id}/movements/latest
Personal loans: deterministic unique ID prevents a second loan including after closure (reopening not implemented). Business loans use UUID. Movements embedded with versioned atomic document writes; suitable for demo, not unbounded production histories. No interest, billing cycle or due dates in this increment.
JaCoCo report: target/site/jacoco/index.html. 90% target is not yet verified. Cloud configuration optional locally; EUREKA_ENABLED=true registers the service.
