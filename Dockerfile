# SPDX-License-Identifier: LicenseRef-PolyForm-Strict-1.0.0 OR LicenseRef-PolyForm-Free-Trial-1.0.0
# Copyright (c) 2026 Onibex, LLC. All rights reserved.
#
# Part of Onibex OneConnect.
# Source-available under PolyForm Strict 1.0.0 / PolyForm Free Trial 1.0.0.
# Commercial licenses: contact@onibex.com - see LICENSE.md.
#
# ===========================
# STAGE 1: Build the app
# ===========================
FROM maven:3.9.3-eclipse-temurin-17 AS compilator

WORKDIR /app

# Copiar pom.xml primero para cachear dependencias
COPY pom.xml ./

# Descargar dependencias sin compilar
RUN mvn dependency:go-offline -B

# Copiar el código fuente
COPY src ./src

# Compilar el proyecto y generar el JAR
RUN mvn clean package -DskipTests


# ===========================
# STAGE 2: Runtime
# ===========================
FROM eclipse-temurin:17.0.20.1_1-jre-jammy

# SOC 2 (C-MC.2): parches de seguridad del SO (p. ej. OpenSSL) que la imagen base aún no incluye
RUN apt-get update && apt-get upgrade -y --no-install-recommends && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Crear usuario no-root
RUN useradd -r -u 1001 appuser

# Copiar el JAR compilado
COPY --from=compilator /app/target/*.jar app.jar

# Dar permisos al usuario no-root
RUN chown -R appuser:appuser /app

# Usar usuario no-root por defecto
USER appuser

# Ejecutar la aplicación
ENTRYPOINT ["java", "-jar", "app.jar"]
