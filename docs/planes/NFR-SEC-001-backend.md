# Plan ejecutado — NFR-SEC-001 · Almacenamiento seguro de contraseñas

**Requisito:** [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas)  
**Parte:** backend  
**Fecha:** 2026-12-10  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Contraseñas con hash adecuado; nunca en texto plano ni en logs.

Parte backend: hash de contraseñas y filtrado de logs. Pruebas: ninguna contraseña legible en datos ni logs.

## Dependencias

- [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros): hecho. El módulo `access` ya está en la lista de ADR-001 y en `ModuleBoundaryRules`.

## Decisiones aprobadas (responsable, 2026-12-10)

| Tema | Decisión | Motivo |
|---|---|---|
| ADR | Nuevo [ADR-003](../adr/ADR-003-almacenamiento-contrasenas.md), solo para el almacenamiento de contraseñas. | PROJECT_RULES deja la autenticación para un ADR; la sesión y los tokens van en el ADR de autenticación y sesión. |
| Algoritmo | Argon2id, 19 MiB, 2 iteraciones, 1 hilo, sal de 16 bytes y hash de 32. | Mínimos de OWASP. bcrypt descartado: corta en 72 bytes y no exige memoria. |
| Biblioteca | `Argon2PasswordEncoder` de Spring Security Crypto con BouncyCastle, sin el resto de Spring Security. | Solo hace falta el codificador. |
| Puerto | `PasswordHasherPort` (`hash` y `matches`, con `Mono`) en `access.port.out`. | Los casos de uso no conocen el algoritmo. |
| Hilo | El cálculo corre en `Schedulers.boundedElastic()`. | Es CPU pesada y la sal sale de `SecureRandom`, que bloquea. |
| Logs | `RawPassword` con `toString()` `***`, y un conversor de Logback que oculta los campos "password". | Defensa en dos capas: el modelo nunca muestra la contraseña y el filtro cubre DTO, mapas y JSON. |

## Tareas

1. [x] Escribir primero `RawPasswordTests`, `Argon2PasswordHasherAdapterTests`, `SensitiveDataMaskingConverterTests` y `SensitiveDataLoggingTests`, y verlas fallar.
2. [x] Agregar Spring Security Crypto y BouncyCastle a `build.gradle.kts`.
3. [x] Implementar `RawPassword`, `PasswordHasherPort`, `Argon2PasswordHasherAdapter`, `SensitiveDataMaskingConverter` y `logback-spring.xml`.
4. [x] Escribir ADR-003 y actualizar el índice de ADR y PROJECT_RULES.
5. [x] Actualizar ficha, glosario, guía senior y README del backend.
6. [x] Ejecutar `./gradlew clean build` completo.

## Diseño

```text
backend/src/main/java/co/hielosgm/
├── SensitiveDataMaskingConverter.java      conversor de Logback para %m, %msg y %message
└── access/
    ├── model/RawPassword.java              contraseña escrita; toString() = "***"
    ├── port/out/PasswordHasherPort.java    hash(RawPassword) y matches(RawPassword, hash)
    └── adapter/security/
        └── Argon2PasswordHasherAdapter.java   Argon2id en boundedElastic
backend/src/main/resources/logback-spring.xml   consola de Spring Boot con el conversor
```

`SensitiveDataMaskingConverter` va en el paquete raíz, junto a `TimeConfiguration`, porque es configuración técnica de toda la aplicación y no pertenece a un módulo de dominio; `shared` no puede usar Logback.

## Pasos ejecutados

1. Se instaló OpenJDK 25 y se arrancó Docker en el contenedor. El build de `main` pasó: 270 pruebas.
2. Se escribieron primero las 4 clases de prueba; no compilaban porque las clases no existían.
3. Se implementó el código. Pasaron todas las pruebas; Checkstyle marcó 5 líneas de más de 120 caracteres en una prueba, que se acortaron.
4. Se comprobó que `boundedElastic` es necesario: sin él, la prueba "hashing runs off the event loop" falla con `BlockingOperationError: java.io.FileInputStream#readBytes` (la lectura de `SecureRandom`). Se restauró.

## Decisiones tomadas durante la ejecución

- `RawPassword` rechaza solo una contraseña nula o vacía y conserva los espacios. El largo mínimo y otras reglas de contraseña son de `FR-ACC-002`; no se inventaron aquí.
- `matches` con un hash nulo, vacío, dañado o de otro algoritmo devuelve `false`, nunca un error, como `Argon2PasswordEncoder`. Sin `RawPassword`, `hash` y `matches` devuelven `IllegalArgumentException`, como `Money`.
- La prueba de logs carga `logback-spring.xml` con el `LoggingSystem` de Spring Boot, igual que al arrancar, sin levantar la aplicación ni PostgreSQL.
- La prueba de tiempo exige menos de 1 segundo por cálculo. En este entorno, ya en caliente, cada cálculo toma de 30 a 130 ms.

## Archivos creados o modificados

- `backend/build.gradle.kts`: Spring Security Crypto y BouncyCastle 1.87.
- `backend/src/main/java/co/hielosgm/access/model/RawPassword.java` (nuevo).
- `backend/src/main/java/co/hielosgm/access/port/out/PasswordHasherPort.java` (nuevo).
- `backend/src/main/java/co/hielosgm/access/adapter/security/Argon2PasswordHasherAdapter.java` (nuevo).
- `backend/src/main/java/co/hielosgm/SensitiveDataMaskingConverter.java` (nuevo).
- `backend/src/main/resources/logback-spring.xml` (nuevo).
- `backend/src/test/java/co/hielosgm/access/model/RawPasswordTests.java` (nuevo).
- `backend/src/test/java/co/hielosgm/access/adapter/security/Argon2PasswordHasherAdapterTests.java` (nuevo).
- `backend/src/test/java/co/hielosgm/SensitiveDataMaskingConverterTests.java` (nuevo).
- `backend/src/test/java/co/hielosgm/SensitiveDataLoggingTests.java` (nuevo).
- `backend/README.md`: sección "Contraseñas y logs" y versiones.
- `docs/adr/ADR-003-almacenamiento-contrasenas.md` (nuevo) y `docs/adr/README.md`.
- `docs/PROJECT_RULES.md`: estado con ADR-003.
- `docs/requisitos/00-no-funcionales.md`: ficha marcada y nota.
- `docs/GLOSARIO-TECNICO.md`: Argon2id, BouncyCastle, enmascaramiento, hash de contraseña, OWASP, sal y Spring Security Crypto.
- `docs/GUIA-SENIOR.md`: tema 2.4.
- `docs/planes/NFR-SEC-001-backend.md` (este plan).

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Hash adecuado (Argon2id con los parámetros de ADR-003) | `Argon2PasswordHasherAdapterTests`: "the hash is Argon2id with the parameters of ADR-003 and does not contain the password" |
| Nunca en texto plano en los datos: el hash no contiene la contraseña y cambia con la sal | `Argon2PasswordHasherAdapterTests`: la anterior y "the same password gives a different hash each time, because of the salt" |
| La contraseña se comprueba sin guardarla | `Argon2PasswordHasherAdapterTests`: "only the right password matches its hash", "a missing, empty, damaged or non-Argon2 hash never matches", "hashing or checking without a password is rejected" |
| Nunca en los logs | `SensitiveDataLoggingTests` (3: un `record` con la contraseña, un JSON y un comando con `RawPassword`); `SensitiveDataMaskingConverterTests` (9 formas y 3 casos de borde); `RawPasswordTests` (4) |
| Sin bloquear WebFlux y con un tiempo apto para iniciar sesión | `Argon2PasswordHasherAdapterTests`: "hashing runs off the event loop, so a non-blocking caller is not blocked" y "hashing and checking a password take less than one second each, enough for a login" |

## Resultados

En un contenedor Linux con OpenJDK 25 y Docker, desde `backend/`:

- Rojo: `./gradlew test` no compiló (las clases no existían).
- `./gradlew clean build`: BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; **296 pruebas, 296 aprobadas**, 0 fallos, 0 omitidas (270 anteriores y 26 nuevas); cobertura de líneas **100 %** (194 de 194) y de ramas **100 %** (64 de 64).

## Riesgos y pendientes

- **No se ejecutó en Windows** ni en GitHub Actions; la verificación automática del PR lo confirmará.
- **"Ninguna contraseña legible en datos"** se prueba hoy sobre el hash. La prueba contra la tabla `users` llega con `FR-ACC-009`, que crea la tabla.
- **Memoria:** 19 MiB por cálculo; 30 inicios de sesión simultáneos ocuparían unos 570 MiB por un instante. Se revisa en `NFR-OPS-003`.
- **El filtro de logs** no cubre trazas de excepciones, campos con otro nombre ni más de la primera palabra de un valor sin comillas. La primera regla sigue siendo no escribir contraseñas en el log.
- **Log a archivo:** `logback-spring.xml` reemplaza la configuración de Spring Boot; si un entorno usa `logging.file.name`, hay que agregar el appender.
- Fuera de alcance: la parte frontend, el hash de los tokens de recuperación y sesión (`FR-ACC-002`, ADR de autenticación) y las reglas de contraseña.

## Commit sugerido

```
git add backend/build.gradle.kts backend/src/main/java/co/hielosgm/access backend/src/main/java/co/hielosgm/SensitiveDataMaskingConverter.java backend/src/main/resources/logback-spring.xml backend/src/test/java/co/hielosgm/access backend/src/test/java/co/hielosgm/SensitiveDataMaskingConverterTests.java backend/src/test/java/co/hielosgm/SensitiveDataLoggingTests.java backend/README.md docs/adr docs/PROJECT_RULES.md docs/requisitos/00-no-funcionales.md docs/GLOSARIO-TECNICO.md docs/GUIA-SENIOR.md docs/planes/NFR-SEC-001-backend.md
git commit -m "feat(NFR-SEC-001): hash passwords with Argon2id and mask them in logs"
```
