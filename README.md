# Sistema de Gestión — Concesionaria Multimarcas

Aplicación de consola en Java para administrar el inventario de una concesionaria que vende **Automóviles**, **Camionetas** y **Motocicletas**, tanto **nuevos (0 Km)** como **usados**. Además permite **registrar clientes** y **vincular una unidad con un cliente al concretar la venta**, dejando el historial de operaciones. Toda la información se guarda automáticamente en archivos de texto dentro de la carpeta `datos/`, sin necesidad de instalar ni configurar una base de datos.

> **¿Solo querés usar el programa?** Consultá la **[Guía de uso paso a paso (ayuda.md)](ayuda.md)**: requisitos, compilación, cada opción del menú, valores permitidos, rangos válidos, mensajes de error y archivos de datos.
>
> **¿Buscás una clase, un método o cómo se relacionan?** Abrí la **[Referencia de la API (docs/api/index.html)](docs/api/index.html)**: los 30 tipos (clases, interfaces y enumeraciones) documentados con sus métodos, campos y un mapa de relaciones generado desde el código fuente.

---

## 1. Cómo funciona

El programa funciona a través de un **menú interactivo por consola** donde el usuario elige qué acción realizar escribiendo un número del `0` al `13`:

1. **Inicio automático**: Al abrir el programa, busca el archivo `datos/vehiculos.csv`. Si ya existe, carga los vehículos guardados; si es la primera vez que se ejecuta, crea automáticamente un lote inicial de 6 vehículos y 2 clientes de ejemplo.
2. **Informe para Directivos (Opción 1)**: Muestra en pantalla un cuadro resumido con los datos clave solicitados por la dirección: **Marca**, **Modelo**, **Año**, **Color**, **Carrocería (o Tipo de Motocicleta)** y si la unidad es **Nueva (0 Km) o Usada**.
3. **Gestión del inventario (Opciones 2 a 7)**:
   - Listar todos los vehículos con su detalle completo y cálculo de gastos administrativos.
   - Registrar un vehículo nuevo o usado paso a paso (el sistema guía al usuario y valida cada dato ingresado para evitar errores, como cargar kilometraje en un 0 Km).
   - Buscar un vehículo por su código o patente.
   - Filtrar vehículos por condición (0 Km / Usado), por marca o por categoría.
   - Modificar el color, kilometraje o precio de una unidad.
   - Dar de baja un vehículo existente.
4. **Gestión comercial (Opciones 10 a 13)**:
   - Registrar clientes con DNI único y datos validados (teléfono y email incluidos).
   - Registrar una venta: se vincula una unidad disponible con un cliente, se confirma la operación y **la unidad sale del stock activo**.
   - Consultar un cliente con todas sus operaciones e informar el historial de ventas completo o por cliente.
5. **Guardado y exportación en archivos (Opciones 8, 9 y 0)**:
   - Cada alta, baja, modificación o venta actualiza automáticamente los archivos `datos/vehiculos.csv`, `datos/clientes.csv` y `datos/ventas.csv`.
   - Cada guardado escribe un archivo temporal y lo reemplaza de forma atómica: si la escritura falla, el archivo anterior queda intacto.
   - Si un archivo de datos tiene una línea corrupta o registros repetidos, el sistema lo informa, bloquea el guardado y no sobrescribe nada hasta que se corrija y recargue con la opción 9.
   - Permite exportar el informe de los directivos a un archivo de texto listo para imprimir o compartir (`datos/informe_directivos.txt`).

---

## 2. Cómo compilarlo

Desde la terminal, ubicado en la carpeta raíz del proyecto, ejecute los siguientes comandos para crear la carpeta de salida `out` y compilar el código fuente:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -d out (Get-ChildItem src -Recurse -Filter *.java).FullName
```

> En Linux, macOS o Git Bash el equivalente es:
> `javac -d out $(find src -name "*.java")`.

> **Nota**: la carpeta `out/` no se incluye en el repositorio porque contiene archivos compilados. Para ejecutar el programa, primero hay que crearla y compilar con los comandos anteriores.

---

## 3. Cómo ejecutarlo

Una vez compilado, inicie el programa con el siguiente comando desde la raíz del proyecto:

```bash
java -cp out negocio.Main
```

### Comandos adicionales útiles

| Acción | Comando |
|--------|---------|
| Ejecutar las pruebas automatizadas | `javac -d out (Get-ChildItem src -Recurse -Filter *.java).FullName test/ConcesionariaTest.java && java -cp out ConcesionariaTest` |
| Generar documentación Javadoc | `javadoc -encoding UTF-8 -charset UTF-8 -d docs/javadoc -quiet (Get-ChildItem src -Recurse -Filter *.java).FullName` |
| Regenerar la referencia de la API en HTML | `python3 tools/generar-docs-api.py` |
| Regenerar el diagrama UML completo (30 cajas) | `python3 tools/generar-uml.py --render ruta/al/plantuml.jar` |

---

## 4. Arquitectura general explicada de forma sencilla

Para que el programa sea ordenado y fácil de mantener, está dividido en **dos grandes capas** (esquema **Diseño vs. Negocio**), de forma similar a cómo se organiza la construcción de un edificio. Dentro de cada capa, los archivos se agrupan en **subpaquetes por responsabilidad**:

| Capa | Subpaquete | Carpeta | ¿Qué contiene? |
|------|------------|---------|----------------|
| `diseno` | `diseno.entidades` | `src/diseno/entidades/` | `Vehiculo`, `Cliente` y `Venta`: los moldes del dominio. |
| `diseno` | `diseno.interfaces` | `src/diseno/interfaces/` | `IDescriptibleDirectivo`, `IGestionConcesionaria` e `IPersistibleArchivo`: los contratos. |
| `diseno` | `diseno.enums` | `src/diseno/enums/` | `Marca`, `Color`, `CondicionVehiculo`, `TipoCarroceria` y `TipoMotocicleta`. |
| `diseno` | `diseno.excepciones` | `src/diseno/excepciones/` | `ConcesionariaException` y sus 8 subclases. |
| `negocio` | `negocio` (raíz) | `src/negocio/` | `Main`: el punto de entrada que arma el programa. |
| `negocio` | `negocio.vehiculos` | `src/negocio/vehiculos/` | `Automovil`, `Camioneta` y `Motocicleta`: los vehículos reales. |
| `negocio` | `negocio.servicios` | `src/negocio/servicios/` | `GestorConcesionaria` y los 3 persistidores (`ArchivoVehiculosPersistidor`, `ArchivoClientesPersistidor` y `ArchivoVentasPersistidor`). |
| `negocio` | `negocio.consola` | `src/negocio/consola/` | `MenuConsola` y `ValidadorDataEntry`: la conversación con el usuario. |

En palabras simples: `diseno` define **qué es** cada cosa y **qué reglas** cumple; `negocio` define **cómo se usa** esa base para atender la concesionaria todos los días.

### Cómo fluye la información paso a paso

1. **El Menú (`MenuConsola` y `ValidadorDataEntry`)**: Recibe lo que el usuario escribe en el teclado y controla que no haya errores de carga (por ejemplo, que un año o un precio sean números válidos).
2. **El Encargado de la Concesionaria (`GestorConcesionaria`)**: Recibe el pedido del menú, busca o agrega vehículos y clientes en las colecciones en memoria, concreta la venta (vincula comprador y unidad, retira la unidad del stock) y prepara los informes para los directivos.
3. **El Archivador (`ArchivoVehiculosPersistidor`, `ArchivoClientesPersistidor` y `ArchivoVentasPersistidor`)**: Cada vez que cambian las colecciones, las escribe en `datos/vehiculos.csv`, `datos/clientes.csv` y `datos/ventas.csv` para que nada se pierda al cerrar el programa.

---

## 5. Documentación disponible

| Documento | Para qué sirve |
|-----------|----------------|
| [`ayuda.md`](ayuda.md) | Guía de uso paso a paso para quien ejecuta el programa (menú, valores válidos, errores, archivos de datos). |
| [`docs/api/index.html`](docs/api/index.html) | Referencia navegable de la API: clases, métodos, campos y relaciones, generada con `tools/generar-docs-api.py`. |
| [`docs/javadoc/index.html`](docs/javadoc/index.html) | Javadoc oficial del código fuente, generado con el comando indicado en la sección 3. |
| [`docs/mapa-relaciones-uml.html`](docs/mapa-relaciones-uml.html) | Mapa UML de relaciones entre las capas `diseno` y `negocio`, más el diagrama de clases completo con las 30 cajas. |
| [`docs/uml/clases.svg`](docs/uml/clases.svg) | Diagrama de clases UML completo: una caja por clase, interfaz, enumeración y excepción, agrupadas por paquete. |
| [`docs/uml/clases.puml`](docs/uml/clases.puml) | Fuente PlantUML del diagrama completo, por si se quiere editar o volver a renderizar. |
| [`explicacion/index.html`](explicacion/index.html) | Recorrido interactivo de la arquitectura (diseño vs. negocio, jerarquía y flujo). |
| [`INFORME_IAG.md`](INFORME_IAG.md) | Informe de uso de IAG y reflexión crítica solicitado por la cátedra. |

La referencia de la API se **genera automáticamente** desde los comentarios Javadoc y las firmas del código en `src/`. Si cambiás una clase, volvé a generarla:

```bash
python3 tools/generar-docs-api.py
```

El script no necesita dependencias externas: solo lee `src/**/*.java` y reescribe `docs/api/` (`index.html`, `relaciones.html`, `arbol-jerarquia.html`, `indice-general.html` y una página por tipo). Para comprobar si la documentación está al día **sin** reescribirla: `python3 tools/generar-docs-api.py --check`.

El **diagrama de clases UML completo** (`docs/uml/clases.svg`) también se genera desde `src/` con `tools/generar-uml.py`: dibuja cada tipo como una caja independiente, con sus constantes, atributos y operaciones. El SVG ya está incluido en el repositorio, así que no hace falta regenerarlo para entregar; solo si cambiás las clases. Para volver a renderizarlo necesitás Python y el JAR de [PlantUML](https://plantuml.com/download): `python3 tools/generar-uml.py --render ruta/al/plantuml.jar`.
