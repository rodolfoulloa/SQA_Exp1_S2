# SonarQube · S8-inicial

## Backend (API REST) — `pixelmeet-api`

Quality Gate: **ERROR** · Líneas: 3344 · Cobertura: 99.0% · Duplicación: 0.0%

| Métrica | Valor |
|---|---|
| vulnerabilities | 0 |
| bugs | 1 |
| code_smells | 0 |
| security_hotspots | 0 |

### Issues abiertos

| Severidad | Tipo | Regla | Archivo:línea | Mensaje |
|---|---|---|---|---|
| HIGH | BUG | java:S5845 | src/test/java/com/duoc/pixelmeet/api/service/ComunidadServiceTest.java:771 | Change the assertion arguments to not compare dissimilar types. |

### Security Hotspots

| Prioridad | Estado | Regla | Archivo:línea | Mensaje |
|---|---|---|---|---|

## Frontend (Thymeleaf) — `pixelmeet-web`

Quality Gate: **ERROR** · Líneas: 2911 · Cobertura: 99.4% · Duplicación: 0.6%

| Métrica | Valor |
|---|---|
| vulnerabilities | 0 |
| bugs | 3 |
| code_smells | 0 |
| security_hotspots | 0 |

### Issues abiertos

| Severidad | Tipo | Regla | Archivo:línea | Mensaje |
|---|---|---|---|---|
| HIGH | BUG | java:S5845 | src/test/java/com/duoc/pixelmeet/web/client/ApiDtosTest.java:79 | Change the assertion arguments to not compare dissimilar types. |
| MEDIUM | BUG | Web:InputWithoutLabelCheck | src/main/resources/templates/admin-comentarios.html:65 | Add an "id" attribute to this input field and associate it with a label. |
| MEDIUM | BUG | Web:InputWithoutLabelCheck | src/main/resources/templates/evento-detalle.html:155 | Add an "id" attribute to this input field and associate it with a label. |

### Security Hotspots

| Prioridad | Estado | Regla | Archivo:línea | Mensaje |
|---|---|---|---|---|
