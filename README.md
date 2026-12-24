# Kata 7 — DevOps: integración y entrega continuas con GitHub Actions

Práctica de Ingeniería del Software 2 (ULPGC). El proyecto automatiza la ejecución de pruebas, la generación de archivos JAR y la publicación de versiones en GitHub utilizando GitHub Actions.

Se reutiliza el cliente y el servicio de divisores de la Kata 5. El planteamiento se basa en los materiales de clase del profesor, ante la ausencia de un enunciado disponible. La actividad repetida consiste en verificar, empaquetar y publicar distintas versiones del software, no en reescribir la lógica de negocio.

Repositorio: [C-nizo/kata7](https://github.com/C-nizo/kata7).

## Requisitos y dependencias

- Java 25 o posterior compatible (el workflow utiliza Java 25).
- Maven e IntelliJ IDEA (o un IDE compatible con Maven).
- JUnit Jupiter 5.11.4, para las pruebas automatizadas.
- Javalin 7.2.4 y Gson 2.15.0, para el servicio HTTP.
- Git y GitHub Actions.
- Docker y Docker Compose, únicamente si se desea ejecutar el sistema completo de balanceo heredado de la Kata 5.

Las dependencias están declaradas en los archivos `pom.xml`. No es necesario instalar Docker ni arrancar NGINX o Consul para ejecutar los tests y generar los JAR.

## Arquitectura y estructura

El proyecto Maven raíz agrupa dos módulos. Se conserva la separación de responsabilidades de la Kata 5.

| Componente | Responsabilidad |
| --- | --- |
| `applications/divisors-service` | Servicio HTTP de cálculo de divisores; mantiene la separación entre dominio, caso de uso, puerto y adaptadores. |
| `applications/divisors-client` | Cliente HTTP que consulta los dos upstreams y muestra la réplica y la respuesta. |
| `src/test/java` de ambos módulos | Pruebas automáticas de cálculo, HTTP, registro en Consul y construcción de peticiones del cliente. |
| `load-balancer/` | Configuración de NGINX y Consul heredada de la Kata 5. |
| `pom.xml` raíz | Agrupa los módulos y configura Java, el compilador y la ejecución de pruebas. |
| `.github/workflows/tests-and-release.yaml` | Define el proceso de integración y publicación automáticas. |

## Compilación y pruebas

Clona el repositorio:

```bash
git clone https://github.com/C-nizo/kata7.git
cd kata7
```

Abre el proyecto Maven en IntelliJ IDEA y carga los módulos. Desde el panel Maven del proyecto raíz se pueden ejecutar las fases `test` y `package`.

También se puede utilizar Maven desde una terminal:

```bash
mvn test
mvn package -DskipTests
```

La primera orden ejecuta las pruebas; la segunda empaqueta los módulos sin repetirlas. Alternativamente, `mvn clean package` realiza las pruebas y genera los JAR en una única ejecución.

Las pruebas utilizan servidores HTTP de prueba locales cuando es necesario, sin depender de un Consul o NGINX reales. Se comprueban:

- Cálculo de divisores y rechazo de números no positivos.
- Respuestas HTTP válidas e inválidas, JSON, cabecera `X-Node` y endpoint de salud.
- Solicitud de registro en Consul y tratamiento de errores.
- Construcción de peticiones y presentación de respuestas en el cliente.

La versión final genera los siguientes ejecutables:

```text
applications/divisors-service/target/divisors-service-1.2.jar
applications/divisors-client/target/divisors-client-1.2.jar
```

El servicio utiliza Maven Shade Plugin para incluir sus dependencias en un único JAR. El cliente utiliza Maven Jar Plugin para definir su clase principal.

## Automatización con GitHub Actions

El workflow se activa al subir cambios a `master` o al publicar una etiqueta que empiece por `v`.

| Trabajo | Acciones |
| --- | --- |
| `test` | Descarga el repositorio, configura Java 25, ejecuta `mvn test`, genera los JAR con `mvn package -DskipTests` y guarda los ficheros como artefacto `distribution`. |
| `release` | Solo se ejecuta al crear una nueva etiqueta de versión y después de que `test` haya terminado correctamente. Descarga los artefactos y publica los JAR mediante GitHub CLI. |

El trabajo de publicación dispone del permiso `contents: write`; las pruebas solo necesitan acceso de lectura. Si los tests fallan, la publicación no se realiza.

Para consultar las ejecuciones y los artefactos, accede a [Actions](https://github.com/C-nizo/kata7/actions). Para descargar los JAR publicados, accede a [Releases](https://github.com/C-nizo/kata7/releases).

## Ejecución del sistema

La automatización no necesita arrancar el sistema distribuido. Si se desea ejecutarlo, se utiliza la configuración heredada de la Kata 5. Desde la raíz:

```bash
docker compose -f load-balancer/compose.yaml up -d
```

Inicia las cuatro réplicas del servidor, cada una en una terminal independiente. Los argumentos son puerto, identificador, nombre de servicio y dirección de Consul.

```bash
java -jar applications/divisors-service/target/divisors-service-1.2.jar 8081 v1-x divisors-v1 http://localhost:8500
java -jar applications/divisors-service/target/divisors-service-1.2.jar 8082 v1-y divisors-v1 http://localhost:8500
java -jar applications/divisors-service/target/divisors-service-1.2.jar 8083 v2-x divisors-v2 http://localhost:8500
java -jar applications/divisors-service/target/divisors-service-1.2.jar 8084 v2-y divisors-v2 http://localhost:8500
```

Ejecuta el cliente:

```bash
java -jar applications/divisors-client/target/divisors-client-1.2.jar
```

El cliente consulta ambos upstreams a través de NGINX en el puerto 8090 y muestra los divisores recibidos, el código HTTP y la réplica que responde. También pueden utilizarse las configuraciones de ejecución de IntelliJ IDEA, con las clases `software.ulpgc.katas.infrastructure.Main` del servicio y `software.ulpgc.katas.Main` del cliente.

Para detener el sistema, finaliza el cliente y las réplicas, y ejecuta:

```bash
docker compose -f load-balancer/compose.yaml down
```

## Repeticiones y verificación

Se realizaron tres repeticiones del flujo de integración y publicación, conservando el mismo servicio, cliente y workflow:

1. **Primera repetición:** configuración del proyecto, pruebas, empaquetado y workflow; publicación de [v1.0](https://github.com/C-nizo/kata7/releases/tag/v1.0).
2. **Segunda repetición:** cambio de versión Maven y publicación de [v1.1](https://github.com/C-nizo/kata7/releases/tag/v1.1).
3. **Tercera repetición (versión final):** cambio de versión Maven y publicación de [v1.2](https://github.com/C-nizo/kata7/releases/tag/v1.2).

Se verificó la primera ejecución local con Maven y la ejecución automática de pruebas y empaquetado en GitHub Actions. Las tres releases se generaron automáticamente tras publicar sus etiquetas.

Los commits de cada repetición y las etiquetas permiten consultar las configuraciones anteriores sin alterar el proyecto:

```bash
git log --oneline
git tag --list
git show v1.0:pom.xml
git show v1.1:pom.xml
git show v1.2:pom.xml
```

La rama `master` contiene la tercera repetición, que constituye la versión final evaluable. `develop` se utiliza como rama de trabajo.

