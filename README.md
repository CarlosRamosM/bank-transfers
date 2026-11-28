# Bank Transfers

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-brightgreen?logo=spring-boot)
![Maven](https://img.shields.io/badge/Maven-3.10+-C71A36?logo=apache-maven)
![H2](https://img.shields.io/badge/H2-2.5.2-brightgreen?logo=h2)

Este repositorio contiene la solución al desafío propuesto por YP para la transferencia entre cuentas bancarias, basada en microservicios construida con Spring Boot 4.x y Java 17.

## 🚀 Descripción General

El sistema está compuesto por 2 servicios independientes que se comunican entre sí para gestionar la autenticación y la transferencia entre cuentas bancarias.

### 🏗️ Arquitectura

- **Servicio de Autorización** Gestiona la autenticación de los usuarios.
- **Servicio de Transferencia** Gestiona la transferencia entre cuentas bancarias.

```mermaid
flowchart TD
User(["👤 Usuario\n(Cliente HTTP)"])

    User -->|"HTTP :8080"| AS
    User -->|"HTTP :8081"| AT

    subgraph Servicios de negocio
        AT["🏦 Account Transfer Service"]
        AS["🔐 Authorization Service"]
    end

    AS --> H2UsrDB[("UsersDB")]
    AT --> H2TxDB[("TransfersDB")]
```

---

## 🛠️ Stack Tecnológico

- **Lenguaje:** Java 17
- **Framework:** Spring Boot 4.2.0
- **Gestor de Paquetes:** Maven
- **Bases de Datos:** H2
- **Otros:** MapStruct

---

## 📁 Estructura del Proyecto

```text
.
├── authorization-server/ # Servicio de autenticación
├── transfer-service/     # Servicio de transferencias bancarias
├── testing/              # Collection de pruebas compatible con Postman y Bruno
├── CHALLENGE.md          # Desafío propuesto por YP
└── README.md             # Documentación del proyecto
```
---

## ⚙️ Requisitos

Para ejecutar este proyecto, necesitas:

- **Java JDK 17**
- **Maven 3.10+**
- **IDE:** IntelliJ IDEA (recomendado) o VS Code

---
