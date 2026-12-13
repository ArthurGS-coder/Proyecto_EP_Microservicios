# TIENDA VIRTUAL · Arquitectura de Microservicios (Equipo 1)

Plataforma de comercio electrónico distribuida desarrollada para la Evaluación Final del curso **Arquitectura de Microservicios** (Universidad Autónoma del Perú, Ciclo IX — Semestre 2026-2). Implementa un ecosistema de microservicios desacoplados con enrutamiento centralizado mediante **API Gateway**, comunicación síncrona (**REST/HTTP**) y asíncrona orientada a eventos (**RabbitMQ**), tolerancia a fallos con **Resilience4j** (Circuit Breaker, Retry y Fallback), orquestación local reproducible con **Docker Compose**, integración continua en **GitHub Actions** y observabilidad distribuida con **Fluent Bit, Loki y Grafana** mediante propagación de `X-Correlation-ID`.

---

## 1. Descripción del proyecto

El sistema gestiona el ciclo completo de compra en una tienda virtual (consulta de catálogo oficial, creación de pedidos, cálculo de totales con precios validados, procesamiento de pagos y actualización automática del estado del pedido) evitando los cuellos de botella y puntos únicos de fallo propios de una arquitectura monolítica.

Cada microservicio posee su propia base de datos aislada (**Database per Service**), reglas de negocio delimitadas y manejo resiliente ante caídas: si `payment-service` deja de responder, `order-service` activa un mecanismo de degradación controlada (`Fallback`) registrando el pedido en estado `PENDIENTE_PAGO` para su posterior reprocesamiento sin interrumpir la atención al cliente.

---

## 2. Equipo y roles

* **Arturo Alberto Garamendi Sánchez** — Diseño de arquitectura y Bounded Contexts, implementación de microservicios (`api-gateway`, `catalog-service`, `order-service`, `payment-service`), integración síncrona/asíncrona con RabbitMQ, patrones de resiliencia con Resilience4j, pipeline CI en GitHub Actions, stack de observabilidad (Fluent Bit + Loki + Grafana) y pruebas funcionales/negativas.
* **José Luis Nicolás Estrada** — Validación de reproducibilidad del entorno mediante Docker Compose siguiendo la documentación oficial, pruebas de integración de extremo a extremo, elaboración del informe técnico y sustentación funcional.
* **Adrian Josue Lulo Chumbipuma** — Apoyo en el modelado inicial de diagramas arquitectónicos, revisión de casos de prueba, validación de documentación técnica y sustentación del proyecto.

---

## 3. Tecnologías utilizadas

- **Lenguaje y Framework:** Java 17, Spring Boot 3, Spring Cloud Gateway (WebFlux), Spring Data JPA, Spring AMQP.
- **Persistencia aislada (Database per Service):** Bases de datos independientes en memoria H2 (`catalogdb`, `ordersdb`, `paymentsdb`).
- **Mensajería asíncrona:** RabbitMQ 3.13 Management (`payments.exchange`, cola `orders.payment-processed`, routing key `payment.processed`).
- **Resiliencia y tolerancia a fallos:** Resilience4j (`CircuitBreaker`, `Retry` y método `fallbackPayment`).
- **Contenedorización y Orquestación:** Docker y Docker Compose (8 contenedores integrados en red interna `tienda-net` con `healthcheck`).
- **Observabilidad y Trazabilidad:** Logs estructurados en JSON (`logstash-logback-encoder`), propagación de `X-Correlation-ID` vía MDC/Headers, Fluent Bit 3.1, Grafana Loki 2.9.8 y Grafana 11.1.0.
- **Pruebas y CI/CD:** JUnit 5, Mockito, colección automatizada de Postman y GitHub Actions (`.github/workflows/ci.yml`).

---

## 4. Arquitectura y estructura del proyecto

```text
Proyecto_EP_Microservicios/
├── .github/
│   └── workflows/
│       └── ci.yml                                        # Pipeline CI: build, pruebas unitarias y validación Compose
├── api-gateway/                                          # Punto único de entrada (Puerto 8080) y filtro X-Correlation-ID
├── catalog-service/                                      # Gestión de productos y precios oficiales (catalogdb - 8082)
├── order-service/                                        # Gestión de pedidos, Resilience4j y consumidor RabbitMQ (ordersdb - 8081)
├── payment-service/                                      # Procesamiento de cobros y publicador de eventos (paymentsdb - 8083)
├── observability/
│   ├── fluent-bit/                                       # Recolección y envío de logs JSON de contenedores hacia Loki
│   ├── grafana/                                          # Provisionamiento automático del datasource Loki
│   └── loki/                                             # Configuración de almacenamiento e indexación de logs
├── postman/
│   └── Tienda_Microservicios_EF.postman_collection.json  # Colección con 8 escenarios funcionales, negativos y de negocio
├── .env.example                                          # Plantilla de variables de entorno sin secretos expuestos
├── .gitignore                                            # Exclusión de artefactos compilados y archivos locales
├── compose.yaml                                          # Orquestación local de los 8 servicios con healthchecks
└── README.md                                             # Documentación oficial del proyecto
```

### Mapa de contenedores y puertos expuestos

| Contenedor | Rol en la arquitectura | Puerto Host | Puerto Interno |
| :--- | :--- | :---: | :---: |
| `api-gateway` | Enrutamiento `/api/catalog/**`, `/api/orders/**`, `/api/payments/**` | `8080` | `8080` |
| `order-service` | Creación/consulta de pedidos, Resilience4j y consumidor AMQP | — | `8081` |
| `catalog-service` | Catálogo oficial de productos y precios unitarios | — | `8082` |
| `payment-service` | Validación de pago (`<= 1000.0`) y publicación de eventos | — | `8083` |
| `rabbitmq` | Broker de mensajería y panel web (`guest` / `guest`) | `15672` | `5672` / `15672` |
| `grafana` | Visualización de trazas y consultas LogQL (`admin` / `admin`) | `3000` | `3000` |
| `loki` | Motor de almacenamiento de logs distribuidos | — | `3100` |
| `fluent-bit` | Agente recolector de logs estructurados de Docker | `24224` | `24224` |

---

## 5. Instalación y ejecución

### Requisitos previos

- **Git** instalado para clonar y actualizar el repositorio.
- **Docker Desktop** instalado y en ejecución (con soporte WSL 2 o Hyper-V activo).
- **Postman** (o navegador web / `curl`) para ejecutar las peticiones de prueba.

### Paso 1: Clonar el repositorio y configurar variables de entorno

```bash
git clone [https://github.com/ArthurGS-coder/Proyecto_EP_Microservicios.git](https://github.com/ArthurGS-coder/Proyecto_EP_Microservicios.git)
cd Proyecto_EP_Microservicios
cp .env.example .env
```

*(En Windows PowerShell usa `Copy-Item .env.example .env` en lugar de `cp`).*

### Paso 2: Construir imágenes y levantar los 8 contenedores

```bash
docker compose up --build -d
docker compose ps
```

Espera entre 30 y 45 segundos hasta verificar que `api-gateway`, `catalog-service`, `order-service`, `payment-service`, `rabbitmq` y `loki` aparezcan en estado `Up (healthy)`, junto con `fluent-bit` y `grafana` en estado `Up`.

### Paso 3: Probar el flujo de negocio y los escenarios negativos en Postman

1. Abre **Postman**, haz clic en **Import** e importa el archivo `postman/Tienda_Microservicios_EF.postman_collection.json`.
2. Ejecuta **`1. GET Catalogo oficial`** (`GET http://localhost:8080/api/catalog`) -> responde `200 OK` con los productos y precios oficiales.
3. Ejecuta **`2. POST Crear pedido valido`** (`POST http://localhost:8080/api/orders`) -> responde `201 Created` con `"status": "PENDIENTE"` y devuelve el encabezado `X-Correlation-ID`.
4. Ejecuta **`3. GET Consultar pedido`** (`GET http://localhost:8080/api/orders/1`) -> responde `200 OK` con `"status": "PAGADO"` tras procesarse el evento en RabbitMQ.
5. Ejecuta **`4. GET Consultar pago por orderId`** (`GET http://localhost:8080/api/payments/1`) -> responde `200 OK` con `"status": "APROBADO"`.
6. *(Opcional)* Ejecuta las peticiones **`5` a `8`** para validar respuestas de error (`400 Bad Request`, `404 Not Found`) y rechazo por monto mayor a `1000.0` (`CANCELADO`).

### Paso 4: Validar RabbitMQ, resiliencia (Resilience4j) y trazabilidad (Grafana)

1. **Panel de RabbitMQ:** Ingresa a `http://localhost:15672` (usuario `guest`, contraseña `guest`) para verificar el exchange `payments.exchange` y la cola `orders.payment-processed` con consumidor activo.
2. **Falla controlada (Resilience4j):**
   ```bash
   docker stop payment-service
   ```
   Envía nuevamente **`2. POST Crear pedido valido`** en Postman -> el sistema responde `201 Created` con `"status": "PENDIENTE_PAGO"` activando `fallbackPayment()` sin interrumpir el servicio. Luego vuelve a encenderlo con:
   ```bash
   docker start payment-service
   ```
3. **Trazabilidad distribuida (Grafana + Loki):** Ingresa a `http://localhost:3000` (usuario `admin`, contraseña `admin`), ve a **Explore > Loki (Code)** y reconstruye el recorrido completo de cualquier petición pegando su `X-Correlation-ID`:
   ```logql
   {job="tienda"} | json | correlationId="<PEGAR_X_CORRELATION_ID>"
   ```

### Paso 5: Detener el ecosistema al finalizar

```bash
docker compose down
```

---

## 6. Video de demostración

- **Enlace de sustentación y demo funcional:** *[Pendiente de adjuntar enlace final de YouTube / Google Drive]*
