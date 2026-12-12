# Tienda virtual con microservicios: gestion de catalogo, pedidos y pagos

Proyecto integrador del curso **Arquitectura de Microservicios** (Universidad Autonoma del Peru, 2026-2 - Equipo 1).

## Arquitectura y servicios

- **api-gateway (8080)**: punto de entrada unico (/api/catalog/**, /api/orders/**, /api/payments/**) y generacion/propagacion de X-Correlation-ID.
- **order-service (8081 interno)**: gestion de pedidos (ordersdb), calculo con precios oficiales del catalogo, resiliencia con Resilience4j y consumidor de eventos de pago.
- **catalog-service (8082 interno)**: catalogo oficial de productos (catalogdb).
- **payment-service (8083 interno)**: registro de pagos (paymentsdb) y publicacion del evento PaymentProcessedEvent.
- **rabbitmq (5672 / panel 15672)**: mensajeria asincrona (payments.exchange -> orders.payment-processed).
- **Observabilidad (fluent-bit, loki, grafana en 3000)**: logs estructurados en JSON correlacionados por correlationId.

## Requisitos previos

- Git
- JDK 17
- Docker Desktop con Docker Compose

## Ejecucion reproducible

1. Clonar el repositorio y configurar variables de entorno:

    git clone [https://github.com/ArthurGS-coder/Proyecto_EP_Microservicios.git](https://github.com/ArthurGS-coder/Proyecto_EP_Microservicios.git)
    cd Proyecto_EP_Microservicios
    copy .env.example .env

2. Empaquetar los cuatro modulos Java (en Windows con Maven Wrapper):

    cd api-gateway; .\mvnw.cmd clean package -DskipTests; cd ..
    cd catalog-service; .\mvnw.cmd clean package -DskipTests; cd ..
    cd order-service; .\mvnw.cmd clean package -DskipTests; cd ..
    cd payment-service; .\mvnw.cmd clean package -DskipTests; cd ..

3. Levantar todo el ecosistema con Docker Compose:

    docker compose up --build -d
    docker compose ps

## Ejecutar pruebas automatizadas (T-01 a T-10)

    cd api-gateway; .\mvnw.cmd test; cd ..
    cd catalog-service; .\mvnw.cmd test; cd ..
    cd order-service; .\mvnw.cmd test; cd ..
    cd payment-service; .\mvnw.cmd test; cd ..