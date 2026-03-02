FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

# Copiar JAR
COPY --from=build /app/target/*.jar app.jar

# Copiar Oracle Wallet (certificados de conexion)
COPY wallet/ /app/wallet/

# Crear directorio para reportes JSON
RUN mkdir -p /app/reportes

# Variables de entorno del wallet
ENV TNS_ADMIN=/app/wallet

EXPOSE 8083

# Volumen para persistir reportes JSON fuera del contenedor
VOLUME ["/app/reportes"]

ENTRYPOINT ["java", \
  "-Doracle.net.tns_admin=/app/wallet", \
  "-jar", "/app/app.jar"]
