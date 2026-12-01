# Guía de uso — Sistema de Gestión Concesionaria Multimarcas

Esta guía explica, paso a paso, cómo instalar, ejecutar y usar el sistema para administrar el
inventario de vehículos de la concesionaria: **Automóviles**, **Camionetas** y **Motocicletas**,
nuevos (0 Km) y usados. Además permite **registrar clientes** y **vincular un vehículo con un
cliente al concretar una venta**, dejando el historial de operaciones en archivos de texto.

Si buscás la explicación técnica de cómo está construido el programa, consultá el
[README](README.md). Si querés saber **cómo se usa**, este es el archivo correcto.

---

## Índice

1. [Requisitos](#1-requisitos)
2. [Compilar el programa](#2-compilar-el-programa)
3. [Iniciar el programa](#3-iniciar-el-programa)
4. [La pantalla principal](#4-la-pantalla-principal)
5. [Cómo usar cada opción del menú](#5-cómo-usar-cada-opción-del-menú)
6. [Valores permitidos (marcas, colores, carrocerías, tipos)](#6-valores-permitidos-marcas-colores-carrocerías-tipos)
7. [Rangos y validaciones](#7-rangos-y-validaciones)
8. [Cómo se calculan los gastos administrativos](#8-cómo-se-calculan-los-gastos-administrativos)
9. [Los archivos de datos](#9-los-archivos-de-datos)
10. [Mensajes frecuentes y qué hacer](#10-mensajes-frecuentes-y-qué-hacer)
11. [Preguntas frecuentes](#11-preguntas-frecuentes)
12. [Ejecutar las pruebas automatizadas](#12-ejecutar-las-pruebas-automatizadas)

---

## 1. Requisitos

- **Java (JDK) 8 o superior** instalado y disponible en la terminal.
- Una terminal (Terminal de macOS, PowerShell, CMD, bash, etc.).
- La carpeta del proyecto completa (no hace falta base de datos ni conexión a internet).

Comprobá que Java esté instalado:

```bash
java -version
javac -version
```

Si ambos comandos muestran una versión, estás listo. Si `javac` no existe, falta el JDK
(el JRE solo no alcanza para compilar).

---

## 2. Compilar el programa

Ubicate en la carpeta raíz del proyecto (donde están `src/`, `datos/` y `README.md`) y ejecutá:

```bash
mkdir -p out
javac -d out $(find src -name "*.java")
```

- `mkdir -p out` crea la carpeta de salida si no existe. Esa carpeta no se incluye en el repositorio,
  así que hay que compilar al menos una vez antes de ejecutar el programa.
- Si la compilación no muestra mensajes, terminó bien. Si aparece un error, el código fuente fue
  modificado: revisalo o volvé a la versión original antes de continuar.

En Windows con CMD/PowerShell, creá la carpeta de salida primero:

```powershell
mkdir out
javac -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
```

---

## 3. Iniciar el programa

Siempre desde la carpeta raíz del proyecto:

```bash
java -cp out negocio.Main
```

> **Importante**: ejecutá el comando desde la raíz del proyecto. El programa busca y guarda los
> archivos en la ruta relativa `datos/`. Si lo iniciás desde otra carpeta, no encontrará los datos.

Al arrancar vas a ver el encabezado y uno de estos dos mensajes:

- `[Info] No se detecto archivo previo. Se genero un lote inicial de vehiculos y clientes de prueba...`
  (primera ejecución: se crean 6 vehículos y 2 clientes de ejemplo para que puedas practicar).
- `[Info] Datos cargados exitosamente desde archivo: datos/vehiculos.csv (N unidades, M clientes, K ventas).`
  (ejecuciones siguientes: se cargan los datos guardados).

Después aparece el **MENÚ PRINCIPAL**.

---

## 4. La pantalla principal

```
------------------------------ MENU PRINCIPAL ------------------------------
 1) Ver Informe para Directivos (Marca, Modelo, Anio, Color, Carroceria/Tipo)
 2) Listar Inventario Completo (con detalles tecnicos y gastos admin.)
 3) Registrar un Nuevo Vehiculo (Automovil, Camioneta o Motocicleta)
 4) Buscar un Vehiculo por Codigo / Patente
 5) Filtrar Vehiculos (por Condicion 0 Km/Usado, Marca o Categoria)
 6) Modificar Precio, Color o Kilometraje de un Vehiculo
 7) Eliminar / Dar de Baja un Vehiculo por Codigo
 8) Exportar Informe de Directivos a Archivo de Texto (datos/informe_directivos.txt)
 9) Recargar Vehiculos, Clientes y Ventas desde los Archivos
 10) Registrar Cliente (Comprador / Particular que entrega un usado)
 11) Listar / Buscar Clientes Registrados
 12) Registrar Venta (Vincular Vehiculo con Cliente)
 13) Historial de Ventas (Todas o por Cliente)
 0) Guardar Cambios en Archivo y Salir
----------------------------------------------------------------------------
Seleccione una opcion (0-13):
```

**Cómo responder**: escribí el número de la opción y presioná **Enter**. Si escribís algo que no
sea un número entre 0 y 13, el sistema lo rechaza y vuelve a preguntar; no se rompe nada.

| Opción | Qué hace |
|--------|----------|
| `1` | Muestra el informe resumido para directivos en pantalla |
| `2` | Lista todos los vehículos con su detalle completo y gastos administrativos |
| `3` | Da de alta un vehículo nuevo o usado, guiándote dato por dato |
| `4` | Busca un vehículo por su código o patente |
| `5` | Filtra por condición, marca o categoría |
| `6` | Modifica el color, la condición/kilometraje o el precio de una unidad |
| `7` | Da de baja un vehículo (pide confirmación) |
| `8` | Exporta el informe de directivos a `datos/informe_directivos.txt` |
| `9` | Vuelve a leer vehículos, clientes y ventas desde los archivos (descarta lo que esté solo en memoria) |
| `10` | Registra un cliente nuevo (DNI, nombre, apellido, teléfono, email y dirección) |
| `11` | Lista todos los clientes o busca uno por DNI, con sus operaciones |
| `12` | Registra la venta: vincula una unidad con un cliente y la retira del stock |
| `13` | Muestra el historial de ventas completo o filtrado por cliente |
| `0` | Guarda todo en el archivo y cierra el programa |

---

## 5. Cómo usar cada opción del menú

### Opción 1 — Informe para Directivos

No pide ningún dato: muestra una tabla con **código, categoría, marca, modelo, año, color,
carrocería o tipo de moto y condición** (nuevo/usado con su kilometraje), más un resumen final con
totales por tipo y el valor total del inventario.

Usala cuando necesités una vista rápida y ejecutiva, sin detalles técnicos.

### Opción 2 — Listar Inventario Completo

Muestra cada unidad numerada con **todos** sus datos (incluidos los atributos particulares de cada
categoría) y el **gasto administrativo calculado**. Si el inventario está vacío, lo indica con
`[!] El inventario se encuentra vacio.`

### Opción 3 — Registrar un Nuevo Vehículo

Es la operación más larga. El sistema te va guiando y **no te deja avanzar con un dato inválido**.

1. **Categoría**: `1` Automóvil, `2` Camioneta, `3` Motocicleta.
2. **Código interno o patente** (por ejemplo `AUT-105`). Es **único**: si ya existe, el alta se
   rechaza con `[Error de Negocio/Persistencia]`.
3. **Marca**: elegí el número de la lista o escribí el nombre (`Toyota`, `ford`, etc.).
4. **Modelo**: texto libre (por ejemplo `Corolla`, `Ranger`, `CB500F`).
5. **Año de fabricación**: entre `1950` y el año próximo.
6. **Color**: número o nombre de la lista.
7. **Condición**: `1` Nuevo (0 Km) o `2` Usado.
   - Si elegís **Nuevo**, el kilometraje se fija automáticamente en `0` y no se pregunta.
   - Si elegís **Usado**, se pide el kilometraje entre `1` y `2.000.000`.
8. **Precio de venta en USD**: entre `100` y `1.000.000`. Podés usar punto o coma decimal
   (`25000.50` o `25000,50`).
9. **Datos propios de la categoría**:

   | Categoría | Datos que se piden |
   |-----------|--------------------|
   | Automóvil | Carrocería (lista de compatibles), cantidad de puertas (`2` a `5`), ¿transmisión automática? (`S`/`N`) |
   | Camioneta | Carrocería (lista de compatibles), capacidad de carga en kg (`200` a `5000`), ¿tracción 4x4? (`S`/`N`) |
   | Motocicleta | Tipo de motocicleta (lista), cilindrada en cc (`49` a `2500`) |

10. Al finalizar, muestra `[OK] Vehiculo registrado y persistido exitosamente:` con la ficha del
    vehículo y **lo guarda inmediatamente** en el archivo.

Ejemplo de secuencia de respuestas para un usado:

```
3        (Registrar)
2        (Camioneta)
CAM-777
2        (Ford)
Ranger XLT
2021
3        (Gris Plata)
2        (Usado) -> pide kilometraje
45000
32500,75
4        (Pick-up Doble Cabina)
1200
S        (4x4)
```

> Ojo con la numeración de la carrocería: para Camioneta la lista tiene **4** opciones y para
> Automóvil **5**. Mirá siempre la lista que el programa muestra en ese momento.

### Opción 4 — Buscar por Código / Patente

Pedís el código y muestra la **ficha para directivos** y el **detalle completo**. Si no existe:

```
[!] No se encontro ningun vehiculo con el codigo: <codigo>
```

La búsqueda no distingue mayúsculas de minúsculas (`aut-101` encuentra `AUT-101`).

### Opción 5 — Filtrar Vehículos

Primero elegís el criterio:

1. **Por condición**: `1` Nuevo (0 Km) o `2` Usado.
2. **Por marca**: elegís de la lista.
3. **Por categoría**: `1` Automóvil, `2` Camioneta, `3` Motocicleta.

Muestra cuántos resultados hay y la ficha de cada uno. Si no hay coincidencias:
`[!] No se hallaron vehiculos que coincidan con el filtro seleccionado.`

### Opción 6 — Modificar un Vehículo

1. Pedís el código del vehículo.
2. Elegís qué dato cambiar:

   | Opción | Qué podés cambiar |
   |--------|-------------------|
   | `1` | **Color** |
   | `2` | **Condición y kilometraje** (si pasás a Nuevo, el kilometraje se fija en 0) |
   | `3` | **Precio de venta** (entre `100` y `1.000.000`) |

3. El cambio se guarda automáticamente y se muestra la ficha actualizada.

> El código, la marca, el modelo, el año y los datos propios de la categoría **no se modifican**
> desde esta opción.

### Opción 7 — Eliminar / Dar de Baja

1. Pedís el código del vehículo.
2. El sistema muestra la ficha de la unidad encontrada y pregunta
   `Confirma la baja definitiva de esta unidad? (S/N)`.
3. Solo si respondés `S` se elimina y se actualiza el archivo. Con `N` se cancela:
   `[Info] Operacion cancelada por el usuario.`

> La baja es **definitiva** en el archivo. Si te equivocaste, tendrías que volver a cargar la unidad
> con la opción 3.

### Opción 8 — Exportar el Informe de Directivos

Genera (o sobrescribe) el archivo `datos/informe_directivos.txt` con el mismo informe de la
opción 1, listo para imprimir o enviar. Confirma con:
`[OK] Informe para directivos exportado exitosamente en: datos/informe_directivos.txt`.

### Opción 9 — Recargar los Datos desde los Archivos

Vuelve a leer `datos/vehiculos.csv`, `datos/clientes.csv` y `datos/ventas.csv`, y reemplaza lo que
hay en memoria. Útil si editaste un archivo manualmente o si querés descartar cambios que no se
guardaron. Informa cuántos vehículos, clientes y ventas se recargaron.

### Opción 10 — Registrar un Cliente

Da de alta un cliente paso a paso. El sistema pide, en este orden:

1. **DNI**: 7 u 8 dígitos. Podés escribirlo con puntos (`30.111.222`); se guarda normalizado.
2. **Nombre** y **Apellido**.
3. **Teléfono**: entre 6 y 15 dígitos; acepta espacios, guiones, paréntesis y `+`.
4. **Email**: formato `nombre@dominio.com`.
5. **Dirección**.

El DNI es la clave única: si ya existe un cliente con ese documento, el alta se rechaza. Al
confirmar, el cliente queda guardado en `datos/clientes.csv`.

### Opción 11 — Listar / Buscar Clientes

- `1` Listar todos: muestra DNI, nombre completo, teléfono, email y dirección.
- `2` Buscar por DNI: muestra la ficha del cliente y **todas sus ventas** registradas.

### Opción 12 — Registrar una Venta (Vehículo + Cliente)

1. El sistema muestra las unidades **disponibles** en el inventario.
2. Pedís el **código** de la unidad y el **DNI** del comprador.
3. Muestra la unidad y el comprador para que revises, y pide confirmación (`S`/`N`).
4. Si confirmás, la venta se registra en `datos/ventas.csv` con número correlativo (`VTA-0001`),
   fecha, comprador, unidad y precio; y **la unidad se retira del inventario activo**.

> Una unidad ya vendida no está en el stock, por lo que no se puede volver a vender. El historial
> conserva la descripción de la unidad aunque ya no figure en el inventario.

### Opción 13 — Historial de Ventas

- `1` Ver todas las ventas, con el total operado.
- `2` Ver las ventas de un cliente por DNI.

### Opción 0 — Guardar y Salir

Guarda el estado actual de vehículos, clientes y ventas, muestra
`[OK] Datos guardados en 'datos/vehiculos.csv'. Gracias por utilizar el sistema.` y cierra.

> Aunque cada operación ya guarda sola, **usá siempre la opción `0`** para salir de forma ordenada.

---

## 6. Valores permitidos (marcas, colores, carrocerías, tipos)

En las listas podés responder con el **número** o con el **nombre**. Los nombres se reconocen sin
distinguir mayúsculas/minúsculas.

### Marcas y país de origen

| # | Marca | Origen |
|---|-------|--------|
| 1 | Toyota | Japón |
| 2 | Ford | Estados Unidos |
| 3 | Volkswagen | Alemania |
| 4 | Chevrolet | Estados Unidos |
| 5 | Renault | Francia |
| 6 | Peugeot | Francia |
| 7 | Fiat | Italia |
| 8 | Honda | Japón |
| 9 | Yamaha | Japón |
| 10 | Kawasaki | Japón |
| 11 | Suzuki | Japón |
| 12 | BMW | Alemania |
| 13 | Ducati | Italia |
| 14 | Bajaj | India |

### Colores

1. Blanco · 2. Negro · 3. Gris Plata · 4. Rojo · 5. Azul Metalizado · 6. Verde ·
7. Amarillo · 8. Bordo

### Condición

1. Nuevo (0 Km) · 2. Usado

### Carrocerías para Automóvil

1. Sedán · 2. Hatchback · 3. Coupé · 4. Rural / Station Wagon · 5. SUV / Todo Terreno

### Carrocerías para Camioneta

1. SUV / Todo Terreno · 2. Pick-up · 3. Furgón / Utilitario · 4. Pick-up Doble Cabina

> La lista de carrocerías **cambia según la categoría**: cada categoría solo muestra las
> compatibles, y la numeración se reinicia para esa lista.

### Tipos de Motocicleta

1. Street / Urbana · 2. Scooter · 3. Naked · 4. Deportiva / Sport · 5. Enduro / Cross ·
6. Touring / Viajera · 7. Custom / Cruiser

---

## 7. Rangos y validaciones

| Dato | Regla |
|------|-------|
| Código / patente | Obligatorio, no vacío, **único** en el inventario (sin distinguir mayúsculas) |
| Texto (modelo, código, etc.) | Obligatorio, no vacío, sin el carácter `;` |
| Año | Entero entre `1950` y el año actual + 1 |
| Kilometraje (usado) | Entero entre `1` y `2.000.000` |
| Kilometraje (nuevo) | Siempre `0`, automático |
| Precio | Decimal entre `100` y `1.000.000` (acepta `.` o `,`) |
| Puertas | Entero entre `2` y `5` |
| Capacidad de carga | Decimal entre `200` y `5000` kg |
| Cilindrada | Entero entre `49` y `2500` cc |
| Confirmaciones (S/N) | `S`, `s`, `SI`, `si` = sí; `N`, `n`, `NO`, `no` = no |
| DNI del cliente | 7 u 8 dígitos; **único**; acepta puntos al escribirlo (se normaliza) |
| Nombre, apellido y dirección | Obligatorios, no vacíos, sin el carácter `;` |
| Teléfono | Entre 6 y 15 dígitos; acepta espacios, guiones, paréntesis y `+` |
| Email | Obligatorio, formato `nombre@dominio.com`, sin `;` |

Si un dato es inválido, el sistema muestra un `[Error Data-Entry]` explicando el motivo y **vuelve
a pedir el mismo dato**. No se pierde lo ya cargado.

---

## 8. Cómo se calculan los gastos administrativos

El gasto administrativo se muestra en la opción 2 (listado completo) y depende de la categoría:

| Categoría | Nuevo (0 Km) | Usado | Adicional |
|-----------|--------------|-------|-----------|
| Automóvil | 3,5 % del precio | 2,0 % del precio | + USD 150 si es automático |
| Camioneta | 4,0 % del precio | 2,5 % del precio | + USD 250 si es 4x4 |
| Motocicleta | 2,0 % del precio | 1,2 % del precio | + USD 90 si la cilindrada es 500 cc o más |

Ejemplo: una camioneta usada de USD 32.500 que es 4x4 paga
`32.500 × 0,025 + 250 = USD 1.062,50`.

---

## 9. Los archivos de datos

Todos los datos viven en la carpeta `datos/`, en archivos de texto plano:

| Archivo | Contenido | ¿Se modifica solo? |
|---------|-----------|--------------------|
| `datos/vehiculos.csv` | Inventario activo, una línea por vehículo | Sí, en cada alta, baja, modificación, venta y al salir |
| `datos/clientes.csv` | Clientes registrados, una línea por persona (DNI, nombre, apellido, teléfono, email, dirección) | Sí, en cada alta de cliente y al salir |
| `datos/ventas.csv` | Historial de ventas: número, fecha, comprador, unidad vendida y precio | Sí, en cada venta y al salir |
| `datos/informe_directivos.txt` | Informe para directivos | Sí, al usar la opción 8 |

Recomendaciones:

- **Hacé copias de respaldo** de `datos/vehiculos.csv`, `datos/clientes.csv` y `datos/ventas.csv`
  antes de editar archivos o probar cambios.
- Si `vehiculos.csv` no existe, el programa crea el lote de 6 vehículos de ejemplo; si
  `clientes.csv` no existe, crea 2 clientes de ejemplo.
- Si editás un archivo a mano, respetá el separador `;` y la primera línea de encabezado, y después
  usá la **opción 9** para recargar.
- Si un archivo tiene una línea corrupta o registros repetidos (mismo DNI, mismo código de unidad o
  mismo número de venta), el programa lo informa, **no toca los archivos** y bloquea el guardado
  hasta que corrijas el archivo y recargues con la **opción 9**. Así nunca se sobrescribe un archivo
  que no se pudo leer.
- Cada guardado escribe primero un archivo temporal y recién después reemplaza el anterior: si la
  escritura falla, el archivo previo queda intacto y no se pierde información.
- El código de una unidad vendida queda reservado en el historial: no se puede registrar otra unidad
  con ese código, así el historial no se vuelve ambiguo.
- Para empezar de cero, cerrá el programa y borrá (o renombrá) los archivos de `datos/`; la próxima
  ejecución generará los lotes iniciales otra vez.

---

## 10. Mensajes frecuentes y qué hacer

| Mensaje | Significado | Qué hacer |
|---------|-------------|-----------|
| `[Error Data-Entry] El campo es obligatorio...` | Dejaste un texto vacío | Escribí un valor |
| `[Error Data-Entry] El texto no puede contener el caracter reservado ';'` | Usaste el separador del archivo | Quitá el `;` del texto |
| `[Error Data-Entry] Debe ingresar un numero entero entre X y Y` | Número fuera de rango | Respetá el rango indicado |
| `[Error Data-Entry] Entrada invalida ('...')` | Letras donde se espera un número | Escribí solo dígitos |
| `[Error de Negocio/Persistencia] Ya existe un vehiculo registrado con el codigo: X` | El código está repetido | Usá otro código |
| `[Error de Negocio/Persistencia] Ya existe un cliente registrado con el DNI: X` | El documento está repetido | Buscá al cliente con la opción 11 |
| `[Error de Negocio/Persistencia] El email '...' no respeta el formato esperado` | Email mal escrito | Corregilo con formato `nombre@dominio.com` |
| `[!] No se encontro ningun cliente con el DNI: X` | El cliente no está registrado | Daló de alta con la opción 10 |
| `[!] No hay unidades disponibles en el inventario para vender.` | Ya se vendió todo el stock | Cargá unidades con la opción 3 |
| `[!] No hay clientes registrados. Registre un cliente (opcion 10) antes de vender.` | Falta el comprador | Usá la opción 10 |
| `[!] No se encontro ningun vehiculo con el codigo: X` | El código no está en el inventario | Verificá el código con la opción 2 o 5 |
| `[Error de Archivo] ...` | No se pudo leer/escribir en `datos/` | Verificá permisos y que la carpeta `datos/` exista |
| `[Advertencia] El guardado queda bloqueado para no sobrescribir datos existentes...` | Un archivo de `datos/` tiene una línea corrupta o registros repetidos | Corregí o restaurá el archivo y usá la opción 9 |
| `[!] Opcion no reconocida.` | Número fuera de 0-13 | Elegí una opción válida |

---

## 11. Preguntas frecuentes

**¿Necesito instalar una base de datos?**
No. Toda la persistencia es en archivos de texto dentro de `datos/`.

**¿Puedo tener varias unidades con el mismo código?**
No. El código identifica al vehículo y es único. Si intentás duplicarlo, el alta se rechaza.

**¿Qué pasa si cierro la ventana sin usar la opción 0?**
Cada operación individual ya se guarda al confirmarse, pero los cambios que no llegaron a guardarse
se pierden. Salí siempre con `0`.

**¿Puedo cambiar el código, la marca o el modelo de un vehículo?**
No desde el menú. Solo color, condición/kilometraje y precio (opción 6). Para el resto: dá de baja
la unidad y cargala de nuevo.

**¿Los precios son en pesos o en dólares?**
Se cargan y muestran en **USD**.

**¿Puedo cargar un vehículo nuevo con kilometraje?**
No. Si la condición es Nuevo (0 Km), el kilometraje se fija en `0` automáticamente.

**¿Cómo registro una venta?**
Primero dá de alta al comprador con la opción `10`. Después usá la opción `12`, indicá el código de
la unidad y el DNI del cliente, revisá los datos y confirmá con `S`.

**¿La unidad vendida desaparece del inventario?**
Sí. Deja de estar disponible, pero queda registrada en `datos/ventas.csv` con su descripción, el
comprador, la fecha y el precio. Podés consultarla con la opción `13`.

**¿Puedo vender la misma unidad dos veces?**
No. Al venderse sale del stock y el sistema la rechaza como unidad inexistente.

**¿Puedo dar de baja un cliente?**
No desde el menú. El historial de ventas conserva los datos del comprador al momento de la
operación, aunque el cliente ya no esté registrado.

---

## 12. Ejecutar las pruebas automatizadas

Si querés comprobar que el sistema funciona correctamente:

```powershell
javac -d out (Get-ChildItem src -Recurse -Filter *.java).FullName test/ConcesionariaTest.java
java -cp out ConcesionariaTest
```

El resultado indica cuántas pruebas pasaron. Este comando no modifica tu inventario real.

---

## ¿Y si quiero entender el código?

- [README](README.md) — arquitectura general explicada de forma sencilla.
- `src/diseno/` — reglas y moldes base, ordenados en `entidades/`, `interfaces/`, `enums/` y `excepciones/`.
- `src/negocio/` — operación diaria: `vehiculos/`, `servicios/` (gestor y persistencia) y `consola/`.
