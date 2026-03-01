# Sistema de Monitoreo de Transporte Público en Tiempo Real
### Experiencia 3 — Consumiendo Stream de Datos con Apache Kafka

---

## Arquitectura

```
BUS-01, BUS-02, BUS-03
        |  (cada 10s)
        v
[producer-ubicacion :8081]
   Scheduler -> KafkaTemplate
        |
        v  topic: ubicaciones_vehiculos
   ┌────┴──────────────────────┐
   v                           v
[producer-horario :8082]  [ms-monitor-oracle :8083]
  KafkaListener               KafkaListener
  Calcula paradero/ETA        Persiste en Oracle Cloud
  KafkaTemplate               (UBICACION_EVENTO)
        |                           |
        v  topic: horarios          v
   [ms-monitor-oracle]        [HORARIO_EVENTO]
        |                           |
        v                           v (23:59 cron)
   [HORARIO_EVENTO]           [RESUMEN_DIA]
```

---

## Requisitos EC2

- **SO**: Ubuntu 22.04 / Amazon Linux 2023
- **CPU**: t3.medium o superior (4 GB RAM mínimo para el cluster Kafka)
- **Disco**: 20 GB
- **Puertos abiertos en Security Group**:
  - 22 (SSH)
  - 8081, 8082, 8083 (microservicios)
  - 8085 (Kafka UI)
  - 9092–9094, 29092–29094 (Kafka, solo si acceso externo necesario)

---

## Paso a Paso — Despliegue en EC2

### 1. Instalar dependencias en EC2

```bash
# Actualizar sistema
sudo apt-get update && sudo apt-get upgrade -y

# Instalar Docker
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
newgrp docker

# Instalar Docker Compose v2
sudo curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" \
  -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose

# Verificar
docker --version
docker-compose --version
```

### 2. Clonar / subir el proyecto

```bash
# Opcion A: clonar desde Git
git clone https://github.com/TU_USUARIO/transporte-kafka.git
cd transporte-kafka

# Opcion B: subir por SCP desde tu maquina local
scp -i tu-key.pem -r ./proyecto-final ubuntu@EC2_IP:/home/ubuntu/
ssh -i tu-key.pem ubuntu@EC2_IP
cd /home/ubuntu/proyecto-final
```

### 3. Copiar el Oracle Wallet al microservicio monitor

```bash
# El wallet debe estar en ms-monitor-oracle/wallet/
# Copiar los archivos: cwallet.sso, ewallet.p12, keystore.jks,
#                      ojdbc.properties, sqlnet.ora, tnsnames.ora, truststore.jks
ls ms-monitor-oracle/wallet/
```

### 4. Configurar las variables de entorno

```bash
# Crear .env a partir del ejemplo
cp .env.example .env

# Obtener IP publica de EC2
PUBLIC_IP=$(curl -s http://169.254.169.254/latest/meta-data/public-ipv4)
echo "Tu IP publica es: $PUBLIC_IP"

# Editar .env con tus datos reales
nano .env
```

Contenido del `.env`:
```env
EXTERNAL_IP=TU_IP_PUBLICA_EC2
ORACLE_USER=ADMIN
ORACLE_PASSWORD=TuPasswordSeguro
ORACLE_SERVICE=(description=...tu cadena de Oracle Cloud...)
```

### 5. Crear tablas en Oracle Cloud

Acceder a Oracle Cloud Console -> SQL Worksheet y ejecutar:
```sql
-- Contenido del archivo db/oracle.sql
```

### 6. Levantar el cluster completo

```bash
# Primera vez (construye imagenes + levanta todo)
docker-compose up --build -d

# Ver logs en tiempo real
docker-compose logs -f

# Ver estado de todos los contenedores
docker-compose ps
```

### 7. Verificar que todo funciona

```bash
# 1. Verificar Kafka UI: http://EC2_IP:8085
# 2. Verificar microservicios:
curl http://localhost:8081/api/ubicaciones/health
curl http://localhost:8082/api/health
curl http://localhost:8083/api/health

# 3. Ver logs del producer (debe mostrar ubicaciones publicadas)
docker-compose logs -f producer-ubicacion

# 4. Ver logs del procesador (debe mostrar horarios calculados)
docker-compose logs -f producer-horario

# 5. Ver logs del monitor (debe mostrar datos guardados en Oracle)
docker-compose logs -f ms-monitor-oracle
```

---

## API REST

### producer-ubicacion (puerto 8081)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/ubicaciones/health` | Health check |
| GET | `/api/ubicaciones/status` | Estado del productor |
| POST | `/api/ubicaciones` | Publicar ubicación manual |
| PUT | `/api/ubicaciones/config` | Actualizar configuración |
| DELETE | `/api/ubicaciones/cache` | Limpiar caché |

**POST /api/ubicaciones** (body):
```json
{
  "vehiculoId": "BUS-01",
  "lat": -33.4489,
  "lng": -70.6593,
  "timestamp": "2026-03-01T14:30:00Z"
}
```

### producer-horario (puerto 8082)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/health` | Health check |
| GET | `/api/procesador/ultimo` | Último horario procesado |
| POST | `/api/horarios` | Publicar horario manual |
| PUT | `/api/procesador/reglas` | Actualizar reglas |
| DELETE | `/api/procesador/cache` | Limpiar caché |

### ms-monitor-oracle (puerto 8083)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/health` | Health check |
| GET | `/api/ubicaciones?vehiculoId=BUS-01&fecha=2026-03-01` | Consultar ubicaciones |
| GET | `/api/ubicaciones/{id}` | Ubicación por ID |
| PUT | `/api/ubicaciones/{id}` | Actualizar ubicación |
| DELETE | `/api/ubicaciones/{id}` | Eliminar ubicación |
| GET | `/api/horarios?vehiculoId=BUS-01&fecha=2026-03-01` | Consultar horarios |
| GET | `/api/horarios/{id}` | Horario por ID |
| PUT | `/api/horarios/{id}` | Actualizar horario |
| DELETE | `/api/horarios/{id}` | Eliminar horario |
| POST | `/api/resumen/generar?fecha=2026-03-01` | Generar resumen manual |
| GET | `/api/resumen?fecha=2026-03-01` | Consultar resumen |
| DELETE | `/api/resumen/{id}` | Eliminar resumen |

---

## Comandos Útiles

```bash
# Detener todo
docker-compose down

# Detener y limpiar volumenes (reset completo de Kafka)
docker-compose down -v

# Reiniciar solo un servicio
docker-compose restart producer-ubicacion

# Escalar (mas instancias del producer)
docker-compose up --scale producer-ubicacion=2

# Ver topics Kafka desde CLI
docker exec -it kafka-1 kafka-topics \
  --bootstrap-server kafka-1:9092 --list

# Consumir mensajes en tiempo real
docker exec -it kafka-1 kafka-console-consumer \
  --bootstrap-server kafka-1:9092 \
  --topic ubicaciones_vehiculos --from-beginning

# Ver uso de recursos
docker stats
```

---

## Estructura del Proyecto

```
proyecto-final/
├── docker-compose.yml          ← Orquestacion completa
├── .env.example                ← Template variables (copiar a .env)
├── .gitignore
├── db/
│   └── oracle.sql              ← DDL Oracle Cloud
├── producer-ubicacion/         ← MS Productor GPS (puerto 8081)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
├── producer-horario/           ← MS Procesador Horarios (puerto 8082)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
└── ms-monitor-oracle/          ← MS Monitor Oracle (puerto 8083)
    ├── Dockerfile
    ├── pom.xml
    ├── wallet/                 ← Oracle Wallet (NO subir a Git)
    └── src/
```
