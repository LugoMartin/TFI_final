/* Interactive explainer for the Concesionaria Multimarcas TFI (Java). */
(() => {
  'use strict';

  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => [...root.querySelectorAll(sel)];
  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
  const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  const money = (n) => 'USD ' + Number(n).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  const CURRENT_YEAR = new Date().getFullYear();

  /* ---------- Tiny Java highlighter ---------- */
  const KW = 'public|private|protected|static|final|abstract|class|interface|enum|extends|implements|new|return|if|else|for|throw|throws|try|catch|void|this|super|do|while|switch|case|break|null|true|false|int|double|boolean';
  function highlight(code) {
    const re = new RegExp(`(\\/\\/.*$)|("(?:[^"\\\\]|\\\\.)*")|\\b(${KW})\\b|\\b([A-Z][A-Za-z0-9_]*)\\b`, 'gm');
    let out = '';
    let last = 0;
    code.replace(re, (m, com, str, kw, ty, idx) => {
      out += esc(code.slice(last, idx));
      const cls = com ? 'com' : str ? 'str' : kw ? 'kw' : 'ty';
      out += `<span class="${cls}">${esc(m)}</span>`;
      last = idx + m.length;
      return m;
    });
    return out + esc(code.slice(last));
  }

  /* ---------- Domain catalogs (mirrors diseno/*.java enums) ---------- */
  const MARCAS = { TOYOTA: 'Toyota', FORD: 'Ford', VOLKSWAGEN: 'Volkswagen', CHEVROLET: 'Chevrolet', RENAULT: 'Renault', PEUGEOT: 'Peugeot', FIAT: 'Fiat', HONDA: 'Honda', YAMAHA: 'Yamaha', KAWASAKI: 'Kawasaki', SUZUKI: 'Suzuki', BMW: 'BMW', DUCATI: 'Ducati', BAJAJ: 'Bajaj' };
  const COLORES = { BLANCO: 'Blanco', NEGRO: 'Negro', GRIS: 'Gris Plata', ROJO: 'Rojo', AZUL: 'Azul Metalizado', VERDE: 'Verde', AMARILLO: 'Amarillo', BORDO: 'Bordo' };
  const CARROCERIAS = {
    SEDAN: ['Sedan', true, false], HATCHBACK: ['Hatchback', true, false], COUPE: ['Coupe', true, false],
    RURAL: ['Rural / Station Wagon', true, false], SUV: ['SUV / Todo Terreno', true, true],
    PICKUP: ['Pick-up', false, true], FURGON: ['Furgon / Utilitario', false, true], DOBLE_CABINA: ['Pick-up Doble Cabina', false, true],
  };
  const TIPOS_MOTO = { STREET: 'Street / Urbana', SCOOTER: 'Scooter', NAKED: 'Naked', DEPORTIVA: 'Deportiva / Sport', ENDURO: 'Enduro / Cross', TOURING: 'Touring / Viajera', CUSTOM: 'Custom / Cruiser' };
  const TIPO_LABEL = { AUTOMOVIL: 'Automovil', CAMIONETA: 'Camioneta', MOTOCICLETA: 'Motocicleta' };
  const TIPO_EMOJI = { AUTOMOVIL: '🚗', CAMIONETA: '🛻', MOTOCICLETA: '🏍️' };

  /* ---------- In-memory inventory (same 6 rows as datos/vehiculos.csv) ---------- */
  let inventario = [
    { tipo: 'CAMIONETA', codigo: 'CAM-201', marca: 'FORD', modelo: 'Ranger Limited', anio: 2024, color: 'GRIS', condicion: 'NUEVO', km: 0, precio: 48900, carroceria: 'DOBLE_CABINA', carga: 1050, t4x4: true },
    { tipo: 'MOTOCICLETA', codigo: 'MOT-301', marca: 'HONDA', modelo: 'XR 250 Tornado', anio: 2024, color: 'ROJO', condicion: 'NUEVO', km: 0, precio: 6100, tipoMoto: 'ENDURO', cc: 249 },
    { tipo: 'CAMIONETA', codigo: 'CAM-202', marca: 'RENAULT', modelo: 'Kangoo Express', anio: 2019, color: 'BLANCO', condicion: 'USADO', km: 74200, precio: 16400, carroceria: 'FURGON', carga: 750, t4x4: false },
    { tipo: 'AUTOMOVIL', codigo: 'AUT-101', marca: 'TOYOTA', modelo: 'Corolla SEG', anio: 2024, color: 'BLANCO', condicion: 'NUEVO', km: 0, precio: 29500, carroceria: 'SEDAN', puertas: 4, automatica: true },
    { tipo: 'AUTOMOVIL', codigo: 'AUT-102', marca: 'VOLKSWAGEN', modelo: 'Golf GTI', anio: 2021, color: 'AZUL', condicion: 'USADO', km: 38500, precio: 26800, carroceria: 'HATCHBACK', puertas: 5, automatica: true },
    { tipo: 'MOTOCICLETA', codigo: 'MOT-302', marca: 'YAMAHA', modelo: 'MT-07', anio: 2022, color: 'NEGRO', condicion: 'USADO', km: 11400, precio: 10800, tipoMoto: 'NAKED', cc: 689 },
  ];

  // Vehiculo.compareTo(): brand display name -> model -> code (case-insensitive)
  const cmp = (a, b) => a.localeCompare(b, 'en', { sensitivity: 'base' });
  const compareTo = (a, b) => cmp(MARCAS[a.marca], MARCAS[b.marca]) || cmp(a.modelo, b.modelo) || cmp(a.codigo, b.codigo);
  const sortInv = () => inventario.sort(compareTo);

  // Polymorphic calcularGastoAdministrativo() of each subclass
  function gastoAdministrativo(v) {
    const nuevo = v.condicion === 'NUEVO';
    if (v.tipo === 'AUTOMOVIL') return v.precio * (nuevo ? 0.035 : 0.020) + (v.automatica ? 150 : 0);
    if (v.tipo === 'CAMIONETA') return v.precio * (nuevo ? 0.040 : 0.025) + (v.t4x4 ? 250 : 0);
    return v.precio * (nuevo ? 0.020 : 0.012) + (v.cc >= 500 ? 90 : 0);
  }
  function detalle(v) {
    return v.tipo === 'MOTOCICLETA' ? `${TIPOS_MOTO[v.tipoMoto]} · ${v.cc} cc`
      : v.tipo === 'AUTOMOVIL' ? `${CARROCERIAS[v.carroceria][0]} · ${v.puertas}p · ${v.automatica ? 'Automático' : 'Manual'}`
        : `${CARROCERIAS[v.carroceria][0]} · ${v.carga} kg · ${v.t4x4 ? '4x4' : '4x2'}`;
  }
  // aRegistroArchivo(): one CSV line per vehicle
  function aRegistroArchivo(v) {
    const base = [v.tipo, v.codigo, v.marca, v.modelo, v.anio, v.color, v.condicion, v.km, Number(v.precio).toFixed(2)];
    if (v.tipo === 'AUTOMOVIL') return [...base, v.carroceria, v.puertas, String(v.automatica)].join(';');
    if (v.tipo === 'CAMIONETA') return [...base, v.carroceria, Number(v.carga).toFixed(2), String(v.t4x4)].join(';');
    return [...base, v.tipoMoto, v.cc].join(';');
  }

  /* ---------- Section reveal + active nav ---------- */
  const io = new IntersectionObserver((entries) => {
    entries.forEach((e) => {
      if (!e.isIntersecting) return;
      e.target.classList.add('visible');
      $$('.topnav .links a').forEach((a) => a.classList.toggle('active', a.getAttribute('href') === '#' + e.target.id));
    });
  }, { threshold: 0.15 });
  $$('main section').forEach((s) => io.observe(s));

  /* =====================================================================
     1. ARCHITECTURE: class catalog
     ===================================================================== */
  const CLASSES = {
    Vehiculo: {
      group: 'abstract', kind: 'abstract class', pkg: 'diseno.entidades',
      role: 'El molde común de todos los vehículos. Guarda los datos que comparten (código, marca, modelo, año, color, condición, kilometraje, precio) y protege sus reglas: cada setter valida antes de asignar.',
      analogy: 'Es el “formulario base” que cualquier vehículo tiene que completar bien para poder existir.',
      methods: ['validarYAsignarCondicionYKilometraje() → regla: Nuevo = 0 Km, Usado > 0 Km', 'calcularGastoAdministrativo() → abstracto, cada hijo lo resuelve', 'obtenerFichaDirectivo() → resumen de una línea', 'compareTo() → ordena por marca, modelo, código', 'equals()/hashCode() → dos vehículos son iguales si tienen el mismo código'],
      rel: ['Automovil', 'Camioneta', 'Motocicleta', 'IDescriptibleDirectivo', 'Marca', 'Color', 'CondicionVehiculo', 'DatosVehiculoInvalidosException'],
      code: `public abstract class Vehiculo
        implements Serializable, Comparable<Vehiculo>, IDescriptibleDirectivo {

    // Regla central del negocio
    if (nuevaCondicion.getEsCeroKilometro() && km != 0)
        throw new DatosVehiculoInvalidosException(
            "Un vehiculo NUEVO (0 Km) no puede registrar kilometraje...");

    public abstract Double calcularGastoAdministrativo();
}`,
    },
    Cliente: {
      group: 'entity', kind: 'class', pkg: 'diseno.entidades',
      role: 'Representa al comprador (o al particular que entrega un usado). Normaliza el DNI a solo digitos, valida telefono (6 a 15 digitos), email y textos obligatorios, y sabe convertirse a y desde una linea CSV.',
      analogy: 'La ficha del cliente: si el DNI no tiene 7 u 8 digitos, no entra.',
      methods: ['getDni() / setDni() → normaliza a solo digitos (7 u 8)', 'getNombre() · getApellido() · getTelefono() · getEmail() · getDireccion()', 'obtenerApellidoNombre() → "Apellido, Nombre"', 'aRegistroArchivo() / desdeRegistroArchivo() → CSV', 'compareTo() → apellido, nombre, DNI', 'equals()/hashCode() → dos clientes son iguales si tienen el mismo DNI'],
      rel: ['GestorConcesionaria', 'Venta', 'DatosClienteInvalidosException', 'ClienteDuplicadoException', 'ClienteNoEncontradoException', 'ArchivoClientesPersistidor', 'MenuConsola'],
      code: `public class Cliente implements Serializable, Comparable<Cliente> {

    public static final Integer DIGITOS_MINIMOS_DNI = Integer.valueOf(7);
    public static final Integer DIGITOS_MAXIMOS_DNI = Integer.valueOf(8);

    public String aRegistroArchivo() {
        return dni + ";" + nombre + ";" + apellido + ";"
             + telefono + ";" + email + ";" + direccion;
    }

    public int compareTo(Cliente otro) {
        // apellido -> nombre -> DNI
    }
}`,
    },
    Venta: {
      group: 'entity', kind: 'class', pkg: 'diseno.entidades',
      role: 'Representa una operacion cerrada. Guarda una foto historica: codigo y descripcion del vehiculo, DNI y nombre del cliente, fecha y precio. Asi la venta sigue siendo legible aunque la unidad ya no este en el inventario.',
      analogy: 'La factura: aunque el auto ya salio del salon, la operacion queda registrada.',
      methods: ['getIdVenta() / setIdVenta() → identificador único (el gestor genera VTA-0001)', 'getFecha() / setFecha(LocalDate)', 'getDniCliente() · getNombreCliente() · getCodigoVehiculo() · getDescripcionVehiculo() · getPrecioVenta()', 'aRegistroArchivo() / desdeRegistroArchivo() → CSV', 'compareTo() → fecha, luego ID', 'equals()/hashCode() → dos ventas son iguales si tienen el mismo ID'],
      rel: ['GestorConcesionaria', 'Cliente', 'Vehiculo', 'VentaInvalidaException', 'ArchivoVentasPersistidor', 'MenuConsola'],
      code: `public class Venta implements Serializable, Comparable<Venta> {

    public String aRegistroArchivo() {
        return idVenta + ";" + fecha + ";" + dniCliente + ";"
             + nombreCliente + ";" + codigoVehiculo + ";"
             + descripcionVehiculo + ";" + precioVenta;
    }

    public int compareTo(Venta otro) {
        // fecha -> idVenta
    }
}`,
    },
    IGestionConcesionaria: {
      group: 'interface', kind: 'interface', pkg: 'diseno.interfaces',
      role: 'El contrato de “qué puede hacer” la concesionaria con inventario, clientes y ventas: registrar, buscar, eliminar, listar, filtrar, vender, generar el informe, guardar y cargar. No dice cómo, solo promete.',
      analogy: 'Es la descripción del puesto de “Gerente”. GestorConcesionaria es la persona contratada que lo cumple.',
      methods: ['registrarVehiculo(Vehiculo) · buscarPorCodigo(String) · eliminarPorCodigo(String)', 'listarTodos() · filtrarPorCondicion() · filtrarPorMarca()', 'registrarCliente(Cliente) · buscarClientePorDni(String) · listarClientes()', 'registrarVenta(codigo, dni) · listarVentas() · listarVentasDeCliente(dni)', 'generarInformeDirectivos()', 'guardarEnArchivo() · cargarDesdeArchivo()'],
      rel: ['GestorConcesionaria', 'Cliente', 'Venta'],
      code: `public interface IGestionConcesionaria {
    void registrarVehiculo(Vehiculo vehiculo)
        throws DatosVehiculoInvalidosException, VehiculoDuplicadoException;
    Vehiculo buscarPorCodigo(String codigo) throws VehiculoNoEncontradoException;
    String generarInformeDirectivos();
    void guardarEnArchivo() throws PersistenciaArchivoException;
}`,
    },
    'IPersistibleArchivo<T>': {
      group: 'interface', kind: 'interface genérica', pkg: 'diseno.interfaces',
      role: 'Contrato para guardar y leer una lista de objetos en un archivo. Es genérica (<T>): se usa con Vehiculo, Cliente y Venta.',
      analogy: 'Es el “manual del archivista”. Si mañana quisieras guardar en JSON, harías otro archivista que cumpla este mismo manual y el Gestor ni se enteraría.',
      methods: ['guardarTodos(List<T>)', 'cargarTodos() → List<T>', 'exportarTexto(ruta, contenido)', 'getRutaArchivo()'],
      rel: ['ArchivoVehiculosPersistidor', 'ArchivoClientesPersistidor', 'ArchivoVentasPersistidor', 'GestorConcesionaria', 'Main'],
      code: `public interface IPersistibleArchivo<T> {
    void guardarTodos(List<T> elementos) throws PersistenciaArchivoException;
    List<T> cargarTodos() throws PersistenciaArchivoException;
    void exportarTexto(String rutaDestino, String contenido)
        throws PersistenciaArchivoException;
}`,
    },
    IDescriptibleDirectivo: {
      group: 'interface', kind: 'interface', pkg: 'diseno.interfaces',
      role: 'Contrato que obliga a cada vehículo a saber describirse para los directivos (Marca, Modelo, Año, Color, Carrocería/Tipo) y a convertirse en una línea de CSV.',
      analogy: 'Es como exigir que cada vehículo traiga su propia “etiqueta de vidriera”.',
      methods: ['obtenerTipoVehiculo()', 'obtenerDetalleCarroceriaOTipo()', 'obtenerFichaDirectivo()', 'aRegistroArchivo() → línea CSV'],
      rel: ['Vehiculo', 'Automovil', 'Camioneta', 'Motocicleta'],
      code: `public interface IDescriptibleDirectivo {
    String obtenerTipoVehiculo();
    String obtenerDetalleCarroceriaOTipo();
    String obtenerFichaDirectivo();
    String aRegistroArchivo();
}`,
    },
    Marca: {
      group: 'enum', kind: 'enum', pkg: 'diseno.enums',
      role: 'Lista cerrada de marcas permitidas (Toyota, Ford, Honda, Yamaha…), cada una con su nombre para mostrar y país de origen.',
      analogy: 'Es un menú fijo: no podés inventar una marca, solo elegir una de la lista.',
      methods: ['getNombreMostrar()', 'getPaisOrigen()', 'desdeTextoOIndice(String) → convierte "TOYOTA" o "1" en Marca.TOYOTA'],
      rel: ['Vehiculo', 'ValidadorDataEntry', 'ArchivoVehiculosPersistidor'],
      code: `public enum Marca {
    TOYOTA("Toyota", "Japon"),
    FORD("Ford", "Estados Unidos"),
    HONDA("Honda", "Japon"),
    // ... 14 marcas en total
}`,
    },
    Color: {
      group: 'enum', kind: 'enum', pkg: 'diseno.enums',
      role: 'Lista cerrada de colores disponibles con su descripción.',
      analogy: 'La carta de colores de fábrica.',
      methods: ['getDescripcion()', 'desdeTextoOIndice(String)'],
      rel: ['Vehiculo'],
      code: `public enum Color {
    BLANCO("Blanco"), NEGRO("Negro"), GRIS("Gris Plata"),
    ROJO("Rojo"), AZUL("Azul Metalizado"), // ...
}`,
    },
    CondicionVehiculo: {
      group: 'enum', kind: 'enum', pkg: 'diseno.enums',
      role: 'Solo dos valores: NUEVO (0 Km) o USADO. Cada uno sabe si es cero kilómetro, y eso usa Vehiculo para validar el kilometraje.',
      analogy: 'La etiqueta “0 Km” o “Usado” pegada en el parabrisas.',
      methods: ['getEtiqueta()', 'getEsCeroKilometro()', 'desdeTextoOIndice(String)'],
      rel: ['Vehiculo', 'GestorConcesionaria'],
      code: `public enum CondicionVehiculo {
    NUEVO("Nuevo (0 Km)", Boolean.TRUE),
    USADO("Usado", Boolean.FALSE);
}`,
    },
    TipoCarroceria: {
      group: 'enum', kind: 'enum', pkg: 'diseno.enums',
      role: 'Carrocerías posibles. Cada una indica si es apta para Automóvil y/o para Camioneta (por ejemplo, SUV sirve para los dos; Pick-up solo para camioneta).',
      analogy: 'Un catálogo con “sirve para autos ✔ / sirve para camionetas ✔”.',
      methods: ['getDescripcion()', 'getAptoAutomovil()', 'getAptoCamioneta()'],
      rel: ['Automovil', 'Camioneta', 'ValidadorDataEntry'],
      code: `public enum TipoCarroceria {
    SEDAN("Sedan", Boolean.TRUE, Boolean.FALSE),
    SUV("SUV / Todo Terreno", Boolean.TRUE, Boolean.TRUE),
    PICKUP("Pick-up", Boolean.FALSE, Boolean.TRUE),
    // ...
}`,
    },
    TipoMotocicleta: {
      group: 'enum', kind: 'enum', pkg: 'diseno.enums',
      role: 'Tipos de moto: Street, Scooter, Naked, Deportiva, Enduro, Touring, Custom. Es el equivalente a la “carrocería” pero para motos.',
      analogy: 'El estilo de la moto.',
      methods: ['getDescripcion()', 'desdeTextoOIndice(String)'],
      rel: ['Motocicleta'],
      code: `public enum TipoMotocicleta {
    STREET("Street / Urbana"), SCOOTER("Scooter"),
    NAKED("Naked"), ENDURO("Enduro / Cross"), // ...
}`,
    },
    ConcesionariaException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'La “madre” de todos los errores propios del sistema. Hereda de Exception, por eso es checked: Java obliga a atraparla o declararla.',
      analogy: 'La categoría general “problema en la concesionaria”.',
      methods: ['ConcesionariaException(mensaje)', 'ConcesionariaException(mensaje, causa)'],
      rel: ['DatosVehiculoInvalidosException', 'VehiculoDuplicadoException', 'VehiculoNoEncontradoException', 'PersistenciaArchivoException', 'DatosClienteInvalidosException', 'ClienteDuplicadoException', 'ClienteNoEncontradoException', 'VentaInvalidaException'],
      code: `public class ConcesionariaException extends Exception {
    public ConcesionariaException(String mensaje) { super(mensaje); }
}`,
    },
    DatosVehiculoInvalidosException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza cuando un dato rompe una regla: año fuera de rango, precio ≤ 0, código con “;”, un 0 Km con kilómetros, carrocería incompatible…',
      analogy: '“Este formulario está mal completado”.',
      methods: ['La lanzan los setters de Vehiculo y de sus subclases'],
      rel: ['Vehiculo', 'Automovil', 'Camioneta', 'Motocicleta', 'MenuConsola'],
      code: `throw new DatosVehiculoInvalidosException(
    "El precio del vehiculo debe ser un valor mayor a cero.");`,
    },
    VehiculoDuplicadoException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza al registrar un vehículo cuyo código ya existe en el inventario.',
      analogy: '“Ya tenemos un auto con esa patente”.',
      methods: ['La lanza GestorConcesionaria.registrarVehiculo()'],
      rel: ['GestorConcesionaria', 'MenuConsola'],
      code: `super("Ya existe un vehiculo registrado con el codigo: " + codigo);`,
    },
    VehiculoNoEncontradoException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza al buscar, modificar o eliminar un código que no existe.',
      analogy: '“No encuentro esa ficha en el fichero”.',
      methods: ['La lanza GestorConcesionaria.buscarPorCodigo()'],
      rel: ['GestorConcesionaria', 'MenuConsola'],
      code: `super("No se encontro ningun vehiculo con el codigo: " + codigo);`,
    },
    PersistenciaArchivoException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza si falla leer o escribir el archivo, o si una línea del CSV está corrupta. Envuelve la causa original.',
      analogy: '“Se trabó el cajón del archivo” o “esta hoja está ilegible”.',
      methods: ['La lanzan los tres persistidores y GestorConcesionaria al guardar o cargar'],
      rel: ['ArchivoVehiculosPersistidor', 'ArchivoClientesPersistidor', 'ArchivoVentasPersistidor', 'GestorConcesionaria', 'MenuConsola'],
      code: `throw new PersistenciaArchivoException(
    "Datos corruptos en la linea " + numeroLinea + " del archivo: " + ex.getMessage(), ex);`,
    },
    DatosClienteInvalidosException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza cuando un dato del cliente rompe una regla: DNI fuera de 7 u 8 digitos, telefono fuera de 6 a 15 digitos, email invalido o un texto obligatorio vacio.',
      analogy: '“Esta ficha de cliente esta mal completada”.',
      methods: ['La lanzan los setters y el constructor de Cliente'],
      rel: ['Cliente', 'ArchivoClientesPersistidor', 'MenuConsola'],
      code: `throw new DatosClienteInvalidosException(
    "El DNI debe contener entre 7 y 8 digitos numericos.");`,
    },
    ClienteDuplicadoException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza al registrar un cliente cuyo DNI ya existe en la lista de clientes.',
      analogy: '“Ese DNI ya esta en el registro de clientes”.',
      methods: ['La lanza GestorConcesionaria.registrarCliente()'],
      rel: ['GestorConcesionaria', 'Cliente', 'MenuConsola'],
      code: `throw new ClienteDuplicadoException(cliente.getDni());`,
    },
    ClienteNoEncontradoException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza al buscar un DNI que no existe: al consultar un cliente, al vender o al pedir su historial de ventas.',
      analogy: '“No encuentro esa ficha en el registro de clientes”.',
      methods: ['La lanza GestorConcesionaria.buscarClientePorDni()'],
      rel: ['GestorConcesionaria', 'Cliente', 'Venta', 'MenuConsola'],
      code: `throw new ClienteNoEncontradoException(
    "No se encontro ningun cliente con el DNI: " + dni);`,
    },
    VentaInvalidaException: {
      group: 'exception', kind: 'exception', pkg: 'diseno.excepciones',
      role: 'Se lanza cuando los datos de la operacion no cierran: ID, fecha, DNI, codigo, descripcion o precio de venta invalidos.',
      analogy: '“Esta factura no se puede emitir”.',
      methods: ['La lanzan el constructor y los setters de Venta; la propaga registrarVenta()'],
      rel: ['Venta', 'GestorConcesionaria', 'MenuConsola'],
      code: `throw new VentaInvalidaException(
    "El precio de venta debe ser un valor mayor a cero.");`,
    },
    Automovil: {
      group: 'vehicle', kind: 'class', pkg: 'negocio.vehiculos',
      role: 'Un Vehiculo con carrocería de auto, cantidad de puertas (2 a 5) y tipo de transmisión. Rechaza carrocerías que no son aptas para auto.',
      analogy: 'Una ficha de “auto” que hereda todo el formulario base y agrega sus casilleros.',
      methods: ['calcularGastoAdministrativo() → 3.5% nuevo / 2% usado + USD 150 si es automático', 'aRegistroArchivo() → "AUTOMOVIL;..."', 'obtenerTipoVehiculo() → "Automovil"'],
      rel: ['Vehiculo', 'TipoCarroceria', 'GestorConcesionaria'],
      code: `public class Automovil extends Vehiculo {
    @Override
    public Double calcularGastoAdministrativo() {
        double alicuota = getCondicion().getEsCeroKilometro() ? 0.035 : 0.020;
        double recargoCaja = transmisionAutomatica ? 150.0 : 0.0;
        return getPrecio() * alicuota + recargoCaja;
    }
}`,
    },
    Camioneta: {
      group: 'vehicle', kind: 'class', pkg: 'negocio.vehiculos',
      role: 'Un Vehiculo con carrocería de camioneta, capacidad de carga (200 a 5000 kg) y tracción 4x4 sí/no.',
      analogy: 'La ficha de “camioneta”.',
      methods: ['calcularGastoAdministrativo() → 4% nuevo / 2.5% usado + USD 250 si es 4x4', 'aRegistroArchivo() → "CAMIONETA;..."'],
      rel: ['Vehiculo', 'TipoCarroceria', 'GestorConcesionaria'],
      code: `public class Camioneta extends Vehiculo {
    @Override
    public Double calcularGastoAdministrativo() {
        double alicuota = getCondicion().getEsCeroKilometro() ? 0.040 : 0.025;
        double adicional4x4 = traccion4x4 ? 250.0 : 0.0;
        return getPrecio() * alicuota + adicional4x4;
    }
}`,
    },
    Motocicleta: {
      group: 'vehicle', kind: 'class', pkg: 'negocio.vehiculos',
      role: 'Un Vehiculo con tipo de moto y cilindrada (49 a 2500 cc). En vez de carrocería, informa su tipo.',
      analogy: 'La ficha de “moto”.',
      methods: ['calcularGastoAdministrativo() → 2% nueva / 1.2% usada + USD 90 si tiene 500 cc o más', 'aRegistroArchivo() → "MOTOCICLETA;..."'],
      rel: ['Vehiculo', 'TipoMotocicleta', 'GestorConcesionaria'],
      code: `public class Motocicleta extends Vehiculo {
    @Override
    public Double calcularGastoAdministrativo() {
        double alicuota = getCondicion().getEsCeroKilometro() ? 0.020 : 0.012;
        double adicional = cilindradaCc >= 500 ? 90.0 : 0.0;
        return getPrecio() * alicuota + adicional;
    }
}`,
    },
    GestorConcesionaria: {
      group: 'service', kind: 'class', pkg: 'negocio.servicios',
      role: 'El corazón del sistema. Tiene tres listas (inventario, clientes y ventas) y tres persistidores, y cumple IGestionConcesionaria: registra sin duplicados, busca, elimina, filtra, vende descontando stock, arma el informe para directivos y coordina guardado y carga.',
      analogy: 'El gerente: tiene los tres ficheros en el escritorio y decide qué entra y qué sale.',
      methods: ['registrarVehiculo() → contains() usa equals(); si no está, add() y sort()', 'registrarCliente() → equals() por DNI', 'buscarPorCodigo() · eliminarPorCodigo() · buscarClientePorDni()', 'filtrarPorCondicion() · filtrarPorMarca() · filtrarPorTipoVehiculo()', 'registrarVenta() → busca cliente y unidad, descuenta stock, guarda y hace rollback si falla', 'generarInformeDirectivos() → StringBuilder con tabla y totales', 'guardarEnArchivo() → ventas, vehículos y clientes, en ese orden'],
      rel: ['IGestionConcesionaria', 'IPersistibleArchivo<T>', 'Vehiculo', 'Cliente', 'Venta', 'MenuConsola', 'Main', 'ArchivoVehiculosPersistidor', 'ArchivoClientesPersistidor', 'ArchivoVentasPersistidor'],
      code: `public class GestorConcesionaria implements IGestionConcesionaria {
    private final List<Vehiculo> inventario;
    private final List<Cliente> clientes;
    private final List<Venta> ventas;

    private final IPersistibleArchivo<Vehiculo> persistidor;
    private final IPersistibleArchivo<Cliente> persistidorClientes;
    private final IPersistibleArchivo<Venta> persistidorVentas;

    public void registrarVehiculo(Vehiculo vehiculo) throws ... {
        if (inventario.contains(vehiculo))           // usa equals()
            throw new VehiculoDuplicadoException(vehiculo.getCodigo());
        inventario.add(vehiculo);
        Collections.sort(inventario);                // usa compareTo()
    }
}`,
    },
    ArchivoVehiculosPersistidor: {
      group: 'service', kind: 'class', pkg: 'negocio.servicios',
      role: 'Implementa IPersistibleArchivo<Vehiculo>. Escribe cada vehículo como una línea “;” en datos/vehiculos.csv y, al leer, corta cada línea y reconstruye el objeto correcto (Automovil, Camioneta o Motocicleta).',
      analogy: 'El archivista: pasa las fichas a papel y del papel otra vez a fichas.',
      methods: ['guardarTodos() → escribe cabecera + v.aRegistroArchivo() por cada uno', 'cargarTodos() → lee línea por línea', 'parsearLinea() → split(";") y new Automovil/Camioneta/Motocicleta', 'exportarTexto() → informe de directivos a .txt'],
      rel: ['IPersistibleArchivo<T>', 'GestorConcesionaria', 'PersistenciaArchivoException', 'Main'],
      code: `private Vehiculo parsearLinea(String linea, Integer numeroLinea) {
    String[] campos = linea.split(";");
    String tipo = campos[0];
    Marca marca = Marca.desdeTextoOIndice(campos[2]);
    if ("AUTOMOVIL".equals(tipo))
        return new Automovil(codigo, marca, modelo, ...);
    // CAMIONETA / MOTOCICLETA ...
}`,
    },
    ArchivoClientesPersistidor: {
      group: 'service', kind: 'class', pkg: 'negocio.servicios',
      role: 'Implementa IPersistibleArchivo<Cliente>. Escribe y lee datos/clientes.csv. Cada linea guarda DNI;NOMBRE;APELLIDO;TELEFONO;EMAIL;DIRECCION y se reconstruye con Cliente.desdeRegistroArchivo().',
      analogy: 'El archivista de las fichas de clientes.',
      methods: ['getRutaArchivo() → datos/clientes.csv', 'guardarTodos() → encabezado + cliente.aRegistroArchivo()', 'cargarTodos() → Cliente.desdeRegistroArchivo() por linea', 'exportarTexto() → informe de texto', 'reemplazarArchivo() / asegurarDirectorioPadre() → privados'],
      rel: ['IPersistibleArchivo<T>', 'GestorConcesionaria', 'Cliente', 'PersistenciaArchivoException'],
      code: `public class ArchivoClientesPersistidor
        implements IPersistibleArchivo<Cliente> {

    public List<Cliente> cargarTodos() throws PersistenciaArchivoException {
        // ... por cada linea:
        resultado.add(Cliente.desdeRegistroArchivo(limpia));
    }
}`,
    },
    ArchivoVentasPersistidor: {
      group: 'service', kind: 'class', pkg: 'negocio.servicios',
      role: 'Implementa IPersistibleArchivo<Venta>. Escribe y lee datos/ventas.csv. Cada linea guarda ID;FECHA;DNI;NOMBRE;CODIGO;DESCRIPCION;PRECIO y se reconstruye con Venta.desdeRegistroArchivo().',
      analogy: 'El archivista del libro de ventas.',
      methods: ['getRutaArchivo() → datos/ventas.csv', 'guardarTodos() → encabezado + venta.aRegistroArchivo()', 'cargarTodos() → Venta.desdeRegistroArchivo() por linea', 'exportarTexto() → informe de texto', 'reemplazarArchivo() / asegurarDirectorioPadre() → privados'],
      rel: ['IPersistibleArchivo<T>', 'GestorConcesionaria', 'Venta', 'PersistenciaArchivoException'],
      code: `public class ArchivoVentasPersistidor
        implements IPersistibleArchivo<Venta> {

    public List<Venta> cargarTodos() throws PersistenciaArchivoException {
        // ... por cada linea:
        resultado.add(Venta.desdeRegistroArchivo(limpia));
    }
}`,
    },
    ValidadorDataEntry: {
      group: 'service', kind: 'class', pkg: 'negocio.consola',
      role: 'Lee del teclado (Scanner) y no deja pasar un dato mal escrito: si pedís un número entre 2 y 5 y escribís “hola” o “9”, te lo vuelve a preguntar. También muestra solo las carrocerías compatibles.',
      analogy: 'El control de calidad de la puerta: no te deja entrar con el formulario incompleto.',
      methods: ['leerTextoObligatorio()', 'leerEnteroEnRango(msg, min, max)', 'leerDecimalEnRango()', 'leerConfirmacionSiNo()', 'seleccionarMarca() · seleccionarColor() · seleccionarCondicion()', 'seleccionarCarroceriaCompatible(esAutomovil)', 'seleccionarTipoMotocicleta()'],
      rel: ['MenuConsola', 'Marca', 'Color', 'TipoCarroceria', 'TipoMotocicleta'],
      code: `Integer puertas = validador.leerEnteroEnRango(
        " Ingrese Cantidad de Puertas (2-5): ",
        Integer.valueOf(2), Integer.valueOf(5));
// Repite la pregunta hasta recibir un valor válido`,
    },
    MenuConsola: {
      group: 'ui', kind: 'class', pkg: 'negocio.consola',
      role: 'La cara del programa. Muestra el menú de 14 opciones, lee la elegida y llama al método correspondiente del Gestor. Es quien atrapa (catch) las excepciones y muestra el mensaje sin que el programa se cierre.',
      analogy: 'El recepcionista: atiende, pregunta y deriva al gerente.',
      methods: ['iniciar() → inicializa datos y entra al bucle while (continuar)', 'registrarNuevoVehiculoInteractivo()', 'buscar… · filtrar… · modificar… · eliminar…', 'registrarClienteInteractivo() · listarClientesInteractivo()', 'registrarVentaInteractiva() · listarVentasInteractivo()', 'guardarAlSalir()'],
      rel: ['GestorConcesionaria', 'ValidadorDataEntry', 'Cliente', 'Venta', 'Main'],
      code: `boolean continuar = true;
while (continuar) {
    mostrarOpcionesMenuPrincipal();
    opcion = validador.leerEnteroEnRango(" Opcion: ", 0, 13);
    switch (opcion) {
        case 1: mostrarInformeDirectivosEnConsola(); break;
        case 3: registrarNuevoVehiculoInteractivo(); break;
        case 12: registrarVentaInteractiva(); break;
        case 0: continuar = false; guardarAlSalir(); break;
        // ...
    }
}`,
    },
    Main: {
      group: 'ui', kind: 'class', pkg: 'negocio',
      role: 'El punto de entrada. Arma las piezas: decide la ruta, crea el persistidor de vehículos y se lo pasa al gestor; el gestor deriva los persistidores de clientes y ventas. Después crea el menú y lo inicia.',
      analogy: 'El que abre el local a la mañana y ubica a cada empleado en su puesto.',
      methods: ['main(String[] args)'],
      rel: ['ArchivoVehiculosPersistidor', 'GestorConcesionaria', 'MenuConsola'],
      code: `IPersistibleArchivo<Vehiculo> persistidor =
        new ArchivoVehiculosPersistidor(ruta);

// El gestor deriva clientes.csv y ventas.csv con rutaHermana()
GestorConcesionaria gestor = new GestorConcesionaria("...", persistidor);

MenuConsola menu = new MenuConsola(gestor, scanner);
menu.iniciar();`,
    },
  };

  Object.entries(CLASSES).forEach(([name, c]) => {
    const btn = document.createElement('button');
    btn.className = 'chip';
    btn.textContent = name;
    btn.dataset.name = name;
    btn.addEventListener('click', () => showClass(name));
    $(`.pkg [data-group="${c.group}"]`).appendChild(btn);
  });

  function showClass(name) {
    const c = CLASSES[name];
    $$('.chip').forEach((b) => {
      b.classList.toggle('sel', b.dataset.name === name);
      b.classList.toggle('related', c.rel.includes(b.dataset.name));
    });
    const box = $('#class-detail');
    box.classList.remove('empty');
    box.style.animation = 'none';
    void box.offsetWidth;
    box.style.animation = '';
    box.innerHTML = `
      <h3>${esc(name)}<span class="kind">${c.kind} · paquete ${c.pkg}</span></h3>
      <p><b>¿Qué hace?</b> ${esc(c.role)}</p>
      <p>💡 <i>${esc(c.analogy)}</i></p>
      <div class="grid">
        <div><b>Métodos clave</b><ul>${c.methods.map((m) => `<li><code>${esc(m)}</code></li>`).join('')}</ul>
          <p class="rel"><b>Se relaciona con</b> (resaltadas en naranja arriba): ${c.rel.map((r) => `<code>${esc(r)}</code>`).join(' ')}</p></div>
        <pre class="code">${c.code.split('\n').map((l) => `<span class="ln">${highlight(l) || ' '}</span>`).join('')}</pre>
      </div>`;
  }

  /* =====================================================================
     2. BOOT: Main wiring step by step
     ===================================================================== */
  const BOOT_LINES = [
    [1, 'public static void main(String[] args) {'],
    [1, '    String rutaArchivo = (args != null && args.length > 0'],
    [1, '            && !args[0].trim().isEmpty())'],
    [1, '        ? args[0].trim() : "datos/vehiculos.csv";'],
    [-1, ''],
    [2, '    IPersistibleArchivo<Vehiculo> persistidor ='],
    [2, '        new ArchivoVehiculosPersistidor(rutaArchivo);'],
    [-1, ''],
    [3, '    GestorConcesionaria gestor = new GestorConcesionaria('],
    [3, '        "Concesionaria Multimarcas Austral", persistidor);'],
    [3, '    // deriva clientes.csv y ventas.csv con rutaHermana()'],
    [-1, ''],
    [4, '    try (Scanner scanner ='],
    [4, '            new Scanner(System.in, StandardCharsets.UTF_8.name())) {'],
    [4, '        MenuConsola menu = new MenuConsola(gestor, scanner);'],
    [5, '        menu.iniciar();   // carga datos y muestra el menú'],
    [-1, '    }'],
    [-1, '}   // (código simplificado de Main.java)'],
  ];
  const BOOT_TEXT = [
    'Presioná <b>Siguiente</b> para ver cómo arranca el programa paso a paso.',
    '<b>Paso 1 · Elegir el archivo.</b> Si al ejecutar el programa le pasás una ruta, usa esa; si no, usa <code>datos/vehiculos.csv</code>. Todavía no existe ningún objeto.',
    '<b>Paso 2 · Nace el Archivista.</b> Se crea <code>ArchivoVehiculosPersistidor</code> con la ruta. Fijate que la variable es del tipo de la <b>interfaz</b> <code>IPersistibleArchivo</code>: al resto del programa solo le importa el contrato, no la clase concreta.',
    '<b>Paso 3 · Nace el Gerente.</b> Se crea <code>GestorConcesionaria</code> y <b>se le entrega</b> el persistidor de vehículos por el constructor. Eso es <b>inyección de dependencias</b> para ese archivista. Ojo: los persistidores de <b>clientes</b> y <b>ventas</b> sí los crea el propio gestor, derivando <code>clientes.csv</code> y <code>ventas.csv</code> de la ruta del de vehículos con <code>rutaHermana()</code>. Por dentro arranca con las tres listas vacías.',
    '<b>Paso 4 · Nace el Recepcionista.</b> Se crea <code>MenuConsola</code> con el gestor y el <code>Scanner</code> (el teclado). En su constructor el menú crea su propio <code>ValidadorDataEntry(scanner)</code>.',
    '<b>Paso 5 · Se cargan los datos.</b> <code>menu.iniciar()</code> llama a <code>gestor.inicializarInventarioConDatosDePruebaSiNoExisteArchivo()</code>. Si los CSV existen, el gestor les pide <code>cargarTodos()</code> a los tres persistidores; si no existen, carga los lotes de demostración de vehículos y clientes, y guarda los tres archivos.',
    '<b>Paso 6 · El bucle del menú.</b> Ahora el programa queda dando vueltas en un <code>while (continuar)</code> con un <code>switch</code> de 14 opciones (0 a 13): muestra opciones, lee un número y llama al método que corresponde. Con la opción <b>0</b> guarda los tres archivos y termina.',
  ];
  const bootCode = $('#boot-code');
  bootCode.innerHTML = BOOT_LINES.map(([s, l]) => `<span class="ln" data-step="${s}">${highlight(l) || ' '}</span>`).join('');
  let bootStep = 0;
  let bootTimer = null;
  function renderBoot() {
    $('#boot-counter').textContent = `Paso ${bootStep} / 6`;
    $('#boot-explain').innerHTML = BOOT_TEXT[bootStep];
    $$('.ln', bootCode).forEach((l) => {
      const s = +l.dataset.step;
      l.classList.toggle('on', s === bootStep || (bootStep === 6 && s === 5));
    });
    $$('.bnode, .boot-lines line').forEach((n) => n.classList.toggle('on', +n.dataset.step <= bootStep));
    $$('.bnode').forEach((n) => {
      const flash = +n.dataset.step === bootStep || (bootStep === 6 && n.textContent.includes('MenuConsola'));
      n.classList.toggle('flash', flash);
    });
  }
  const bootGo = (d) => { bootStep = Math.max(0, Math.min(6, bootStep + d)); renderBoot(); };
  $('#boot-next').addEventListener('click', () => bootGo(1));
  $('#boot-prev').addEventListener('click', () => bootGo(-1));
  $('#boot-play').addEventListener('click', () => {
    clearInterval(bootTimer);
    bootStep = 0;
    renderBoot();
    bootTimer = setInterval(() => { bootGo(1); if (bootStep >= 6) clearInterval(bootTimer); }, 2600);
  });
  renderBoot();

  /* =====================================================================
     3. INHERITANCE toggle
     ===================================================================== */
  const INHERITED = ['codigo', 'marca', 'modelo', 'anio', 'color', 'condicion', 'kilometraje', 'precio'];
  let showingInherited = false;
  $('#toggle-inherit').addEventListener('click', (e) => {
    showingInherited = !showingInherited;
    $$('.fields.inherited').forEach((ul) => {
      ul.innerHTML = showingInherited ? INHERITED.map((f, i) => `<li style="animation-delay:${i * 60}ms">${f}</li>`).join('') : '';
    });
    e.currentTarget.textContent = showingInherited ? '🙈 Ocultar lo heredado' : '👀 Mostrar lo que cada hijo hereda';
  });

  /* =====================================================================
     4. SIMULATOR
     ===================================================================== */
  const form = $('#sim-form');
  const fillSelect = (sel, obj) => { sel.innerHTML = Object.entries(obj).map(([k, v]) => `<option value="${k}">${esc(v)}</option>`).join(''); };
  fillSelect(form.marca, MARCAS);
  fillSelect(form.color, COLORES);
  form.marca.value = 'FIAT';
  form.color.value = 'ROJO';

  function renderExtra(values = {}) {
    const tipo = form.tipo.value;
    const box = $('#extra-fields');
    if (tipo === 'MOTOCICLETA') {
      box.innerHTML = `<div class="row2">
        <label>Tipo de moto <select name="tipoMoto">${Object.entries(TIPOS_MOTO).map(([k, v]) => `<option value="${k}">${v}</option>`).join('')}</select></label>
        <label>Cilindrada (cc) <input name="cc" type="number" value="${values.cc ?? 250}"></label></div>`;
      if (values.tipoMoto) form.tipoMoto.value = values.tipoMoto;
    } else {
      const auto = tipo === 'AUTOMOVIL';
      const opts = Object.entries(CARROCERIAS).map(([k, [d, a, c]]) => {
        const apta = auto ? a : c;
        return `<option value="${k}">${d}${apta ? '' : ' ⚠ no apta'}</option>`;
      }).join('');
      box.innerHTML = `<label>Carrocería <select name="carroceria">${opts}</select></label>
        <div class="row2">${auto
          ? `<label>Puertas (2–5) <input name="puertas" type="number" value="${values.puertas ?? 4}"></label>
             <label class="check" style="margin-top:22px"><input type="checkbox" name="automatica" ${values.automatica ? 'checked' : ''}> Automática</label>`
          : `<label>Carga kg (200–5000) <input name="carga" type="number" value="${values.carga ?? 1000}"></label>
             <label class="check" style="margin-top:22px"><input type="checkbox" name="t4x4" ${values.t4x4 ? 'checked' : ''}> Tracción 4x4</label>`}</div>`;
      form.carroceria.value = values.carroceria ?? (auto ? 'SEDAN' : 'PICKUP');
    }
    $('#ctor-name').textContent = `new ${TIPO_LABEL[tipo]}(…)`;
  }
  form.tipo.addEventListener('change', () => renderExtra());
  renderExtra();

  function nextFreeCode(prefix) {
    for (let n = 105; ; n++) {
      const c = `${prefix}-${n}`;
      if (!inventario.some((v) => v.codigo.toUpperCase() === c)) return c;
    }
  }
  const PRESETS = {
    ok: () => ({ tipo: 'AUTOMOVIL', codigo: nextFreeCode('AUT'), marca: 'FIAT', modelo: 'Cronos', anio: 2024, color: 'ROJO', condicion: 'NUEVO', km: 0, precio: 21000, skip: false, extra: { carroceria: 'SEDAN', puertas: 4, automatica: false } }),
    dup: () => ({ tipo: 'CAMIONETA', codigo: 'CAM-201', marca: 'FORD', modelo: 'Ranger XLT', anio: 2023, color: 'NEGRO', condicion: 'USADO', km: 20000, precio: 39000, skip: false, extra: { carroceria: 'DOBLE_CABINA', carga: 1000, t4x4: true } }),
    km: () => ({ tipo: 'AUTOMOVIL', codigo: nextFreeCode('AUT'), marca: 'PEUGEOT', modelo: '208', anio: 2024, color: 'GRIS', condicion: 'NUEVO', km: 15000, precio: 19000, skip: true, extra: { carroceria: 'HATCHBACK', puertas: 5, automatica: false } }),
    semi: () => ({ tipo: 'MOTOCICLETA', codigo: 'MOT;9', marca: 'KAWASAKI', modelo: 'Ninja 400', anio: 2023, color: 'VERDE', condicion: 'USADO', km: 3000, precio: 7200, skip: false, extra: { tipoMoto: 'DEPORTIVA', cc: 399 } }),
    carro: () => ({ tipo: 'AUTOMOVIL', codigo: nextFreeCode('AUT'), marca: 'CHEVROLET', modelo: 'Onix', anio: 2022, color: 'BLANCO', condicion: 'USADO', km: 40000, precio: 14000, skip: true, extra: { carroceria: 'PICKUP', puertas: 4, automatica: false } }),
  };
  $$('[data-preset]').forEach((b) => b.addEventListener('click', () => {
    const p = PRESETS[b.dataset.preset]();
    ['tipo', 'codigo', 'marca', 'modelo', 'anio', 'color', 'condicion', 'km', 'precio'].forEach((k) => { form[k].value = p[k]; });
    form.skipValidator.checked = p.skip;
    renderExtra(p.extra);
  }));

  function readForm() {
    const tipo = form.tipo.value;
    const v = {
      tipo, codigo: form.codigo.value.trim(), marca: form.marca.value, modelo: form.modelo.value.trim(),
      anio: Number(form.anio.value), color: form.color.value, condicion: form.condicion.value,
      km: Number(form.km.value), precio: Number(form.precio.value),
    };
    if (tipo === 'MOTOCICLETA') Object.assign(v, { tipoMoto: form.tipoMoto.value, cc: Number(form.cc.value) });
    else if (tipo === 'AUTOMOVIL') Object.assign(v, { carroceria: form.carroceria.value, puertas: Number(form.puertas.value), automatica: form.automatica.checked });
    else Object.assign(v, { carroceria: form.carroceria.value, carga: Number(form.carga.value), t4x4: form.t4x4.checked });
    return v;
  }

  // ValidadorDataEntry: returns a reason to re-ask, or null. It never throws, it repeats the question.
  function validadorCheck(v) {
    const inRange = (n, a, b) => Number.isFinite(n) && Number.isInteger(n) ? n >= a && n <= b : false;
    if (!v.codigo) return 'leerTextoObligatorio(): el código no puede quedar vacío.';
    if (!v.modelo) return 'leerTextoObligatorio(): el modelo no puede quedar vacío.';
    if (!inRange(v.anio, 1950, CURRENT_YEAR + 1)) return `leerEnteroEnRango(): el año debe estar entre 1950 y ${CURRENT_YEAR + 1}.`;
    if (v.condicion === 'USADO' && !inRange(v.km, 1, 2000000)) return 'leerEnteroEnRango(): el kilometraje de un usado debe estar entre 1 y 2,000,000.';
    if (!(v.precio >= 100 && v.precio <= 1000000)) return 'leerDecimalEnRango(): el precio debe estar entre 100 y 1,000,000 USD.';
    if (v.tipo === 'AUTOMOVIL') {
      if (!CARROCERIAS[v.carroceria][1]) return `seleccionarCarroceriaCompatible(): solo te ofrece carrocerías aptas para auto, “${CARROCERIAS[v.carroceria][0]}” ni siquiera aparece en la lista.`;
      if (!inRange(v.puertas, 2, 5)) return 'leerEnteroEnRango(): las puertas deben estar entre 2 y 5.';
    } else if (v.tipo === 'CAMIONETA') {
      if (!CARROCERIAS[v.carroceria][2]) return `seleccionarCarroceriaCompatible(): solo te ofrece carrocerías aptas para camioneta.`;
      if (!(v.carga >= 200 && v.carga <= 5000)) return 'leerDecimalEnRango(): la carga debe estar entre 200 y 5000 kg.';
    } else if (!inRange(v.cc, 49, 2500)) return 'leerEnteroEnRango(): la cilindrada debe estar entre 49 y 2500 cc.';
    return null;
  }

  // Vehiculo + subclass setters: returns {method, msg} for the first broken rule (DatosVehiculoInvalidosException)
  function domainCheck(v) {
    const year = CURRENT_YEAR + 1;
    const rules = [
      ['setCodigo()', !v.codigo, 'El codigo del vehiculo no puede estar vacio.'],
      ['setCodigo()', v.codigo.includes(';'), "El codigo no puede contener el caracter reservado ';'."],
      ['setModelo()', !v.modelo, 'El modelo del vehiculo no puede estar vacio.'],
      ['setModelo()', v.modelo.includes(';'), "El modelo no puede contener el caracter reservado ';'."],
      ['setAnio()', !(v.anio >= 1950 && v.anio <= year), `El anio de fabricacion debe estar comprendido entre 1950 y ${year}.`],
      ['validarYAsignarCondicionYKilometraje()', !(v.km >= 0), 'El kilometraje debe ser un numero entero mayor o igual a 0.'],
      ['validarYAsignarCondicionYKilometraje()', v.condicion === 'NUEVO' && v.km !== 0, `Un vehiculo NUEVO (0 Km) no puede registrar kilometraje recorrido (${v.km} Km).`],
      ['validarYAsignarCondicionYKilometraje()', v.condicion === 'USADO' && v.km <= 0, 'Un vehiculo USADO debe registrar un kilometraje recorrido mayor a 0 Km.'],
      ['setPrecio()', !(v.precio > 0), 'El precio del vehiculo debe ser un valor mayor a cero.'],
    ];
    if (v.tipo === 'AUTOMOVIL') rules.push(
      ['Automovil.setCarroceria()', !CARROCERIAS[v.carroceria][1], `La carroceria '${CARROCERIAS[v.carroceria][0]}' no corresponde a un Automovil.`],
      ['Automovil.setCantidadPuertas()', !(v.puertas >= 2 && v.puertas <= 5), 'La cantidad de puertas de un automovil debe estar entre 2 y 5.'],
    );
    else if (v.tipo === 'CAMIONETA') rules.push(
      ['Camioneta.setCarroceria()', !CARROCERIAS[v.carroceria][2], `La carroceria '${CARROCERIAS[v.carroceria][0]}' no corresponde a una Camioneta.`],
      ['Camioneta.setCapacidadCargaKg()', !(v.carga >= 200 && v.carga <= 5000), 'La capacidad de carga de la camioneta debe estar entre 200 kg y 5000 kg.'],
    );
    else rules.push(['Motocicleta.setCilindradaCc()', !(v.cc >= 49 && v.cc <= 2500), 'La cilindrada de la motocicleta debe estar entre 49 cc y 2500 cc.']);
    const broken = rules.find((r) => r[1]);
    return broken ? { method: broken[0], msg: broken[2] } : null;
  }

  const pipeline = $('#pipeline');
  const packet = $('#packet');
  const logBox = $('#sim-log');
  const node = (k) => $(`[data-node="${k}"]`, pipeline);
  let running = false;

  function log(who, msg, cls = '') {
    const d = document.createElement('div');
    d.className = 'tline ' + cls;
    d.innerHTML = (who ? `<span class="who">[${esc(who)}]</span> ` : '') + msg;
    logBox.appendChild(d);
    logBox.scrollTop = logBox.scrollHeight;
  }
  async function moveTo(k, wait = 750) {
    const n = node(k);
    packet.style.left = `${n.offsetLeft + n.offsetWidth / 2 - 14}px`;
    packet.style.top = `${n.offsetTop - 16}px`;
    packet.classList.add('show');
    $$('.pnode', pipeline).forEach((p) => p.classList.remove('active'));
    n.classList.add('active');
    await sleep(wait);
  }
  function resetPipeline() {
    $$('.pnode', pipeline).forEach((p) => { p.className = 'pnode' + (p.classList.contains('file') ? ' file' : ''); p.style.opacity = ''; });
    packet.classList.remove('err');
    packet.textContent = '📦';
    logBox.innerHTML = '';
  }
  async function bubbleBack(fromKey, exName, msg) {
    node(fromKey).classList.add('fail');
    packet.classList.add('err');
    packet.textContent = '💥';
    log(fromKey === 'gestor' ? 'GestorConcesionaria' : 'Vehiculo', `throw new <b>${exName}</b>("${esc(msg)}")`, 'err');
    await sleep(800);
    // Walk back up the real call stack: setters -> constructor -> menu, or gestor -> menu
    if (fromKey === 'vehiculo') {
      await moveTo('ctor', 500);
      log('', '↑ el constructor no la atrapa: declara <code>throws</code> y la deja subir', 'dim');
    }
    await moveTo('menu', 600);
    node('menu').classList.add('catch');
    log('MenuConsola', 'catch (VehiculoDuplicadoException | DatosVehiculoInvalidosException | PersistenciaArchivoException ex)', 'warn');
    log('MenuConsola', `System.out.println(" [Error de Negocio/Persistencia] " + ex.getMessage())`, 'warn');
    log('consola', `<b> [Error de Negocio/Persistencia] ${esc(msg)}</b>`, 'err');
    log('', '→ El programa NO se cierra: vuelve a mostrar el menú. Nada se guardó.', 'dim');
  }

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    if (running) return;
    running = true;
    resetPipeline();
    const v = readForm();
    const skip = form.skipValidator.checked;
    const clase = TIPO_LABEL[v.tipo];
    try {
      await moveTo('user');
      log('Usuario', `elige la opción <b>3</b> y escribe: ${esc(v.codigo)} · ${MARCAS[v.marca]} ${esc(v.modelo)} · ${v.condicion} · ${v.km} km · USD ${v.precio}`);
      node('user').classList.add('done');

      await moveTo('menu');
      log('MenuConsola', '<code>registrarNuevoVehiculoInteractivo()</code> pide cada dato uno por uno.');
      node('menu').classList.add('done');

      if (skip) {
        node('validador').style.opacity = '.35';
        log('', '⏭ Validador salteado (es lo que pasa al leer el CSV: los datos van directo al constructor).', 'dim');
      } else {
        await moveTo('validador');
        if (v.condicion === 'NUEVO' && v.km !== 0) {
          log('MenuConsola', `[Control Data-Entry] Unidad NUEVA (0 Km): Kilometraje fijado automaticamente en 0 Km. (escribiste ${v.km})`, 'warn');
          v.km = 0;
        }
        const reask = validadorCheck(v);
        if (reask) {
          node('validador').classList.add('warn');
          log('ValidadorDataEntry', `✋ ${esc(reask)}`, 'warn');
          log('', '→ No lanza excepción: muestra el error y <b>vuelve a preguntar</b> ese dato. El objeto nunca se crea. Corregí el valor y probá de nuevo.', 'dim');
          return;
        }
        log('ValidadorDataEntry', '✔ todos los datos tienen el formato y rango correctos.', 'ok');
        node('validador').classList.add('done');
      }

      await moveTo('ctor');
      $('#ctor-name').textContent = `new ${clase}(…)`;
      log(clase, `<code>new ${clase}(codigo, marca, modelo, anio, color, condicion, km, precio, …)</code> → primero llama a <code>super(…)</code>`);
      node('ctor').classList.add('done');

      await moveTo('vehiculo');
      log('Vehiculo', 'ejecuta setCodigo(), setMarca(), setModelo(), setAnio(), setColor(), validarYAsignarCondicionYKilometraje(), setPrecio() y luego los setters propios de ' + clase);
      const broken = domainCheck(v);
      if (broken) {
        log('Vehiculo', `✖ <code>${broken.method}</code> detecta un dato inválido`, 'err');
        await bubbleBack('vehiculo', 'DatosVehiculoInvalidosException', broken.msg);
        return;
      }
      log('Vehiculo', '✔ el objeto quedó creado y es válido.', 'ok');
      node('vehiculo').classList.add('done');

      await moveTo('gestor');
      log('GestorConcesionaria', '<code>registrarVehiculo(nuevo)</code> → <code>inventario.contains(nuevo)</code> (usa <code>equals()</code>: compara códigos sin importar mayúsculas)');
      if (inventario.some((x) => x.codigo.toUpperCase() === v.codigo.toUpperCase())) {
        await bubbleBack('gestor', 'VehiculoDuplicadoException', `Ya existe un vehiculo registrado con el codigo: ${v.codigo}`);
        return;
      }
      inventario.push(v);
      sortInv();
      log('GestorConcesionaria', '✔ <code>inventario.add(nuevo)</code> + <code>Collections.sort(inventario)</code> (usa <code>compareTo()</code>)', 'ok');
      node('gestor').classList.add('done');
      renderInventory(v.codigo);

      await moveTo('persist');
      log('MenuConsola', '<code>gestor.guardarEnArchivo()</code> → guarda los tres CSV en orden: ventas, vehículos y clientes');
      log('ArchivoVehiculosPersistidor', `reescribe <code>vehiculos.csv</code> completo: cabecera + ${inventario.length} líneas, cada una con <code>v.aRegistroArchivo()</code>`);
      log('', 'Los otros dos persistidores reescriben <code>clientes.csv</code> y <code>ventas.csv</code> en la misma operación.', 'dim');
      node('persist').classList.add('done');

      await moveTo('csv');
      log('vehiculos.csv', `<span style="color:#c3e88d">${esc(aRegistroArchivo(v))}</span>`, 'ok');
      node('csv').classList.add('done');
      log('consola', ` [OK] Vehiculo registrado y persistido exitosamente`, 'ok');
      log('consola', `      [${clase} | Cod: ${esc(v.codigo)}] Marca: ${MARCAS[v.marca]} | Modelo: ${esc(v.modelo)} | Anio: ${v.anio} | Estado: ${v.condicion === 'NUEVO' ? '0 Km (Nuevo)' : `Usado (${v.km.toLocaleString('en-US')} Km)`}`, 'ok');
      refreshCsvSelect();
    } finally {
      running = false;
    }
  });

  function renderInventory(highlightCode) {
    const t = $('#inv-table');
    t.innerHTML = `<tr><th>Código</th><th>Tipo</th><th>Marca</th><th>Modelo</th><th>Año</th><th>Color</th><th>Condición</th><th>Precio</th><th>Detalle</th><th>Gasto adm.</th><th></th></tr>` +
      inventario.map((v) => `<tr data-code="${esc(v.codigo)}" class="${v.codigo === highlightCode ? 'new' : ''}">
        <td><code>${esc(v.codigo)}</code></td><td>${TIPO_EMOJI[v.tipo]} ${TIPO_LABEL[v.tipo]}</td><td>${MARCAS[v.marca]}</td><td>${esc(v.modelo)}</td>
        <td>${v.anio}</td><td>${COLORES[v.color]}</td>
        <td><span class="badge ${v.condicion === 'NUEVO' ? 'n' : 'u'}">${v.condicion === 'NUEVO' ? '0 Km' : v.km.toLocaleString('en-US') + ' km'}</span></td>
        <td>${money(v.precio)}</td><td>${esc(detalle(v))}</td><td>${money(gastoAdministrativo(v))}</td>
        <td><button class="del" data-del="${esc(v.codigo)}">Eliminar</button></td></tr>`).join('');
  }
  $('#inv-table').addEventListener('click', async (e) => {
    const code = e.target.dataset?.del;
    if (!code || running) return;
    running = true;
    try {
      resetPipeline();
      ['validador', 'ctor', 'vehiculo'].forEach((k) => { node(k).style.opacity = '.35'; });
      await moveTo('menu', 500);
      log('MenuConsola', `opción 7 → <code>eliminarVehiculoInteractivo()</code> con código ${esc(code)}`);
      await moveTo('gestor', 600);
      log('GestorConcesionaria', '<code>eliminarPorCodigo()</code> → <code>buscarPorCodigo()</code> lo encuentra → <code>inventario.remove(v)</code>', 'ok');
      const row = $(`tr[data-code="${CSS.escape(code)}"]`);
      row?.classList.add('gone');
      await sleep(450);
      inventario = inventario.filter((v) => v.codigo !== code);
      renderInventory();
      await moveTo('persist', 500);
      log('ArchivoVehiculosPersistidor', `<code>guardarTodos()</code> reescribe los tres archivos; <code>vehiculos.csv</code> queda con ${inventario.length} vehículos.`);
      await moveTo('csv', 500);
      log('vehiculos.csv', `la línea de ${esc(code)} ya no está.`, 'ok');
      refreshCsvSelect();
    } finally {
      running = false;
    }
  });
  renderInventory();

  /* =====================================================================
     5. POLYMORPHISM
     ===================================================================== */
  const poly = { precio: 30000, cond: 'NUEVO' };
  const POLY_CODE = {
    AUTOMOVIL: 'alicuota = esCeroKm ? 0.035 : 0.020;\nrecargo  = automatica ? 150 : 0;\nreturn precio * alicuota + recargo;',
    CAMIONETA: 'alicuota = esCeroKm ? 0.040 : 0.025;\nadicional = traccion4x4 ? 250 : 0;\nreturn precio * alicuota + adicional;',
    MOTOCICLETA: 'alicuota = esCeroKm ? 0.020 : 0.012;\nadicional = cc >= 500 ? 90 : 0;\nreturn precio * alicuota + adicional;',
  };
  function polyVehicles() {
    const base = { precio: poly.precio, condicion: poly.cond };
    return [
      { ...base, tipo: 'AUTOMOVIL', automatica: $('#poly-auto').checked },
      { ...base, tipo: 'CAMIONETA', t4x4: $('#poly-4x4').checked },
      { ...base, tipo: 'MOTOCICLETA', cc: Number($('#poly-cc').value) },
    ];
  }
  function renderPoly() {
    $('#poly-precio-lbl').textContent = money(poly.precio).replace('.00', '');
    $('#poly-cc-lbl').textContent = $('#poly-cc').value + ' cc';
    $('#poly-cards').innerHTML = polyVehicles().map((v) => {
      const nuevo = v.condicion === 'NUEVO';
      const pct = { AUTOMOVIL: nuevo ? 3.5 : 2, CAMIONETA: nuevo ? 4 : 2.5, MOTOCICLETA: nuevo ? 2 : 1.2 }[v.tipo];
      const plus = v.tipo === 'AUTOMOVIL' ? (v.automatica ? 150 : 0) : v.tipo === 'CAMIONETA' ? (v.t4x4 ? 250 : 0) : (v.cc >= 500 ? 90 : 0);
      return `<div class="pcard" data-t="${v.tipo}">
        <h4>${TIPO_EMOJI[v.tipo]} ${TIPO_LABEL[v.tipo]}</h4>
        <pre>${highlight(POLY_CODE[v.tipo])}</pre>
        <div class="calc">${money(poly.precio)} × ${pct}% + ${plus}</div>
        <div class="result">${money(gastoAdministrativo(v))}</div></div>`;
    }).join('');
  }
  $('#poly-precio').addEventListener('input', (e) => { poly.precio = Number(e.target.value); renderPoly(); });
  $$('#poly-cond button').forEach((b) => b.addEventListener('click', () => {
    poly.cond = b.dataset.v;
    $$('#poly-cond button').forEach((x) => x.classList.toggle('on', x === b));
    renderPoly();
  }));
  ['#poly-auto', '#poly-4x4', '#poly-cc'].forEach((s) => $(s).addEventListener('input', renderPoly));
  $('#poly-run').addEventListener('click', async () => {
    renderPoly();
    for (const c of $$('.pcard')) {
      c.classList.add('run');
      await sleep(700);
      c.classList.remove('run');
    }
  });
  renderPoly();

  /* =====================================================================
     6. CSV round trip
     ===================================================================== */
  const HEADER = ['TIPO', 'CODIGO', 'MARCA', 'MODELO', 'ANIO', 'COLOR', 'CONDICION', 'KILOMETRAJE', 'PRECIO', 'CARROCERIA_O_TIPO', 'ATRIBUTO_EXTRA_1', 'ATRIBUTO_EXTRA_2'];
  const csvSelect = $('#csv-select');
  function refreshCsvSelect() {
    const prev = csvSelect.value;
    csvSelect.innerHTML = inventario.map((v) => `<option value="${esc(v.codigo)}">${TIPO_EMOJI[v.tipo]} ${esc(v.codigo)} — ${MARCAS[v.marca]} ${esc(v.modelo)}</option>`).join('');
    if (inventario.some((v) => v.codigo === prev)) csvSelect.value = prev;
  }
  refreshCsvSelect();
  const selectedVehicle = () => inventario.find((v) => v.codigo === csvSelect.value) || inventario[0];
  function objectFields(v) {
    const extra = v.tipo === 'AUTOMOVIL' ? [['carroceria', v.carroceria], ['cantidadPuertas', v.puertas], ['transmisionAutomatica', v.automatica]]
      : v.tipo === 'CAMIONETA' ? [['carroceria', v.carroceria], ['capacidadCargaKg', v.carga], ['traccion4x4', v.t4x4]]
        : [['tipoMotocicleta', v.tipoMoto], ['cilindradaCc', v.cc]];
    return [['clase', TIPO_LABEL[v.tipo]], ['codigo', v.codigo], ['marca', 'Marca.' + v.marca], ['modelo', v.modelo], ['anio', v.anio], ['color', 'Color.' + v.color], ['condicion', v.condicion], ['kilometraje', v.km], ['precio', v.precio], ...extra];
  }
  const renderObj = (v, conv) => {
    $('#csv-obj').innerHTML = objectFields(v).map(([k, val], i) => `<span class="field" style="animation:pop .3s ${i * 60}ms both"><i>${k}${conv ? ' ← ' + conv[i] : ''}</i>${esc(val)}</span>`).join('');
  };
  let csvBusy = false;
  $('#csv-save').addEventListener('click', async () => {
    if (csvBusy || !inventario.length) return;
    csvBusy = true;
    const v = selectedVehicle();
    renderObj(v);
    const line = $('#csv-line');
    line.innerHTML = '';
    $('#csv-explain').innerHTML = `<code>${TIPO_LABEL[v.tipo]}.aRegistroArchivo()</code> arma un <code>String.format("${v.tipo};%s;%s;…")</code>. Los enums se guardan con <code>.name()</code> (ej. <code>${v.marca}</code>) y el primer campo dice <b>qué clase era</b>, para poder reconstruirla después.`;
    await sleep(400);
    const parts = aRegistroArchivo(v).split(';');
    const fields = $$('#csv-obj .field');
    for (let i = 0; i < parts.length; i++) {
      fields[i]?.classList.add('fly');
      line.insertAdjacentHTML('beforeend', `${i ? '<span class="sep">;</span>' : ''}<span class="seg-v">${esc(parts[i])}</span>`);
      await sleep(230);
    }
    csvBusy = false;
  });
  $('#csv-load').addEventListener('click', async () => {
    if (csvBusy || !inventario.length) return;
    csvBusy = true;
    const v = selectedVehicle();
    const parts = aRegistroArchivo(v).split(';');
    const line = $('#csv-line');
    line.innerHTML = parts.map((p, i) => `${i ? '<span class="sep">;</span>' : ''}<span class="seg-v">${esc(p)}</span>`).join('');
    $('#csv-obj').innerHTML = '';
    $('#csv-explain').innerHTML = '1️⃣ <code>linea.split(";")</code> corta el texto en un arreglo <code>campos[]</code>…';
    await sleep(900);
    line.innerHTML = parts.map((p, i) => `<span class="seg-v split" style="animation-delay:${i * 70}ms"><sup>[${i}]</sup>${esc(p)}</span>`).join('');
    await sleep(1100);
    $('#csv-explain').innerHTML = `2️⃣ Mira <code>campos[0] = "${v.tipo}"</code> para saber qué construir y convierte cada texto a su tipo Java. 3️⃣ Llama a <code>new ${TIPO_LABEL[v.tipo]}(…)</code>, que vuelve a pasar por <b>todas las validaciones</b> de los setters. Si una línea está rota, lanza <code>PersistenciaArchivoException("Datos corruptos en la linea N…")</code>.`;
    const extraConv = v.tipo === 'MOTOCICLETA' ? ['TipoMotocicleta.desdeTextoOIndice', 'Integer.valueOf']
      : ['TipoCarroceria.desdeTextoOIndice', v.tipo === 'AUTOMOVIL' ? 'Integer.valueOf' : 'Double.valueOf', 'Boolean.valueOf'];
    const conv = ['campos[0] decide la clase', 'String', 'Marca.desdeTextoOIndice', 'String', 'Integer.valueOf', 'Color.desdeTextoOIndice', 'CondicionVehiculo.desdeTexto…', 'Integer.valueOf', 'Double.valueOf', ...extraConv];
    renderObj(v, conv);
    csvBusy = false;
  });
  $('#csv-obj').innerHTML = `<span class="dim" style="font-size:.85rem">(acá se ven los atributos del objeto)</span>`;
  $('#csv-line').innerHTML = `<span style="color:#697098"># ${HEADER.join(';')}</span>`;

  /* =====================================================================
     7. EXCEPTIONS
     ===================================================================== */
  const EXC = {
    datos: {
      frames: [
        ['thrower', 'Vehiculo.validarYAsignarCondicionYKilometraje()', 'throw 💥'],
        ['passing', 'new Automovil(…)  → constructor', 'throws ↑'],
        ['catcher', 'MenuConsola.registrarNuevoVehiculoInteractivo()', 'catch ✔'],
      ],
      text: 'Nace dentro del objeto cuando un dato rompe una regla (por ejemplo, un 0 Km con 15.000 km). El constructor no la maneja: la deja subir. El menú la atrapa y muestra <code>[Error de Negocio/Persistencia] Un vehiculo NUEVO (0 Km) no puede registrar kilometraje…</code>. Si pasa al leer el CSV, <code>parsearLinea()</code> la atrapa y la <b>envuelve</b> en una <code>PersistenciaArchivoException</code>.',
    },
    dup: {
      frames: [
        ['thrower', 'GestorConcesionaria.registrarVehiculo()', 'throw 💥'],
        ['catcher', 'MenuConsola.registrarNuevoVehiculoInteractivo()', 'catch ✔'],
      ],
      text: '<code>inventario.contains(vehiculo)</code> devuelve <code>true</code> porque <code>equals()</code> encontró otro con el mismo código. El gestor lanza la excepción y no agrega nada. Probalo en el simulador con el botón “Código repetido”.',
    },
    nf: {
      frames: [
        ['thrower', 'GestorConcesionaria.buscarPorCodigo()', 'throw 💥'],
        ['passing', 'GestorConcesionaria.eliminarPorCodigo()', 'throws ↑'],
        ['catcher', 'MenuConsola.eliminarVehiculoInteractivo()', 'catch ✔'],
      ],
      text: '<code>buscarPorCodigo()</code> recorre toda la lista y, si no lo encontró, lanza la excepción. Como <code>eliminarPorCodigo()</code> reutiliza la búsqueda, también la propaga. Lo mismo pasa al buscar (opción 4) o modificar (opción 6).',
    },
    pers: {
      frames: [
        ['thrower', 'ArchivoVehiculosPersistidor.parsearLinea()', 'throw 💥'],
        ['passing', 'ArchivoVehiculosPersistidor.cargarTodos()', 'throws ↑'],
        ['passing', 'GestorConcesionaria.cargarDesdeArchivo()', 'throws ↑'],
        ['catcher', 'MenuConsola.recargarInventarioDesdeArchivo()', 'catch ✔'],
      ],
      text: 'Aparece si el disco falla o una línea del CSV está corrupta (columnas faltantes, un número ilegible, un tipo desconocido). Guarda la causa original (<code>new PersistenciaArchivoException(msg, ex)</code>), así no se pierde información del error. Clientes y ventas la lanzan desde sus propios persistidores.',
    },
    cliDatos: {
      frames: [
        ['thrower', 'Cliente constructor / setDni() / setEmail()', 'throw 💥'],
        ['passing', 'new Cliente(…)  → constructor', 'throws ↑'],
        ['catcher', 'MenuConsola.registrarClienteInteractivo()', 'catch ✔'],
      ],
      text: 'Nace cuando un dato del cliente rompe una regla: DNI fuera de 7 u 8 dígitos, teléfono fuera de 6 a 15 dígitos, email sin arroba o texto obligatorio vacío. El menú la atrapa y muestra el mensaje. Si la línea viene del CSV, <code>ArchivoClientesPersistidor</code> la envuelve en <code>PersistenciaArchivoException</code>.',
    },
    cliDup: {
      frames: [
        ['thrower', 'GestorConcesionaria.registrarCliente()', 'throw 💥'],
        ['catcher', 'MenuConsola.registrarClienteInteractivo()', 'catch ✔'],
      ],
      text: '<code>clientes.contains(cliente)</code> da <code>true</code> porque <code>Cliente.equals()</code> compara el DNI normalizado. El gestor lanza la excepción y no agrega nada.',
    },
    cliNf: {
      frames: [
        ['thrower', 'GestorConcesionaria.buscarClientePorDni()', 'throw 💥'],
        ['passing', 'registrarVenta() / listarVentasDeCliente()', 'throws ↑'],
        ['catcher', 'MenuConsola.registrarVentaInteractiva()', 'catch ✔'],
      ],
      text: 'Se lanza al buscar un DNI que no existe: al consultar un cliente, al vender o al pedir su historial. El menú muestra el mensaje y el programa sigue.',
    },
    venta: {
      frames: [
        ['thrower', 'Venta constructor / setters', 'throw 💥'],
        ['passing', 'GestorConcesionaria.registrarVenta()', 'throws ↑'],
        ['catcher', 'MenuConsola.registrarVentaInteractiva()', 'catch ✔'],
      ],
      text: 'Aparece si la operación no cierra: ID vacío, fecha nula, DNI o código vacíos, descripción vacía o precio de venta menor o igual a cero. Si además falla el guardado, <code>registrarVenta()</code> hace <b>rollback</b> en memoria: vuelve a poner la unidad en el inventario y no deja la venta registrada.',
    },
  };
  let excToken = 0;
  $$('[data-ex]').forEach((b) => b.addEventListener('click', async () => {
    const token = ++excToken;
    $$('[data-ex]').forEach((x) => x.classList.toggle('sel', x === b));
    const ex = EXC[b.dataset.ex];
    const stack = $('#exc-stack');
    stack.innerHTML = ex.frames.map(([cls, txt, tag]) => `<div class="frame ${cls}"><span class="tag">${tag}</span>${esc(txt)}</div>`).join('');
    $('#exc-explain').innerHTML = ex.text;
    for (const f of $$('.frame', stack)) {
      await sleep(450);
      if (token !== excToken) return;
      f.classList.add('on');
    }
  }));

  /* =====================================================================
     8. MENU
     ===================================================================== */
  const MENU = [
    ['1', 'Ver Informe para Directivos', [[0, 'mostrarInformeDirectivosEnConsola()'], [1, 'gestor.generarInformeDirectivos()'], [2, 'v.obtenerTipoVehiculo()  · polimórfico'], [2, 'v.obtenerDetalleCarroceriaOTipo()  · polimórfico']], 'Arma con un StringBuilder una tabla con Marca, Modelo, Año, Color y Carrocería/Tipo, y al final cuenta nuevos, usados, cantidad por tipo y el valor total del inventario.'],
    ['2', 'Listar Inventario Completo', [[0, 'listarInventarioDetallado()'], [1, 'gestor.listarTodos()  → copia ordenada'], [2, 'v.toString()  · cada subclase muestra sus datos']], 'Devuelve una COPIA de la lista para que nadie de afuera pueda modificar el inventario original.'],
    ['3', 'Registrar un Nuevo Vehículo', [[0, 'registrarNuevoVehiculoInteractivo()'], [1, 'validador.leer…()  · por cada dato'], [1, 'new Automovil / Camioneta / Motocicleta(…)'], [1, 'gestor.registrarVehiculo(nuevo)'], [1, 'gestor.guardarEnArchivo()'], [2, 'guardarTodos()  · vehículos, clientes y ventas']], '¡Es el recorrido que viste en el simulador!'],
    ['4', 'Buscar un Vehículo por Código', [[0, 'buscarVehiculoPorCodigoInteractivo()'], [1, 'gestor.buscarPorCodigo(codigo)'], [2, 'for (Vehiculo v : inventario) … equalsIgnoreCase']], 'Si no lo encuentra, lanza VehiculoNoEncontradoException y el menú muestra el mensaje.'],
    ['5', 'Filtrar Vehículos', [[0, 'filtrarVehiculosInteractivo()'], [1, 'gestor.filtrarPorCondicion(NUEVO | USADO)'], [1, 'gestor.filtrarPorMarca(marca)'], [1, 'gestor.filtrarPorTipoVehiculo("Automovil")']], 'Cada filtro recorre la lista y arma una nueva List<Vehiculo> solo con los que cumplen.'],
    ['6', 'Modificar Precio, Color o Kilometraje', [[0, 'modificarVehiculoInteractivo()'], [1, 'gestor.buscarPorCodigo(codigo)'], [2, 'v.setColor() | v.validarYAsignarCondicionYKilometraje() | v.setPrecio()'], [1, 'gestor.guardarEnArchivo()']], 'Los setters vuelven a validar: no podés poner un precio negativo ni dejar un 0 Km con kilómetros.'],
    ['7', 'Eliminar / Dar de Baja un Vehículo', [[0, 'eliminarVehiculoInteractivo()'], [1, 'gestor.eliminarPorCodigo(codigo)'], [2, 'buscarPorCodigo() + inventario.remove(v)'], [1, 'gestor.guardarEnArchivo()']], 'Probalo con el botón “Eliminar” de la tabla del simulador.'],
    ['8', 'Exportar Informe a Archivo de Texto', [[0, 'exportarInformeDirectivosAArchivo()'], [1, 'gestor.exportarInformeDirectivos("datos/informe_directivos.txt")'], [2, 'generarInformeDirectivos()'], [2, 'persistidor.exportarTexto(ruta, informe)']], 'El mismo informe de la opción 1, pero escrito en un .txt.'],
    ['9', 'Recargar Vehículos, Clientes y Ventas desde los Archivos', [[0, 'recargarInventarioDesdeArchivo()'], [1, 'gestor.cargarDesdeArchivo()'], [2, 'persistidor.cargarTodos()  · vehículos'], [2, 'persistidorClientes.cargarTodos()'], [2, 'persistidorVentas.cargarTodos()'], [3, 'parsearLinea()  · solo vehículos'], [1, 'clear() + addAll() + sort() en las tres listas']], 'Descarta lo que hay en memoria y vuelve a leer los tres CSV. Si un archivo está corrupto, marca cargaFallida para no sobrescribir datos buenos con una lista incompleta.'],
    ['10', 'Registrar Cliente', [[0, 'registrarClienteInteractivo()'], [1, 'validador.leerTextoObligatorio()  · por cada dato'], [1, 'new Cliente(dni, nombre, apellido, …)'], [1, 'gestor.registrarCliente(nuevo)'], [1, 'gestor.guardarEnArchivo()'], [2, 'persistidorClientes.guardarTodos(clientes)']], 'Valida DNI, teléfono y email; si el DNI ya existe lanza ClienteDuplicadoException.'],
    ['11', 'Listar / Buscar Clientes', [[0, 'listarClientesInteractivo()'], [1, 'gestor.listarClientes()  → copia ordenada'], [1, 'gestor.buscarClientePorDni(dni)'], [2, 'for (Cliente c : clientes) … equalsIgnoreCase']], 'La lista se muestra ordenada por apellido, nombre y DNI (compareTo). Si buscás un DNI inexistente, lanza ClienteNoEncontradoException.'],
    ['12', 'Registrar Venta', [[0, 'registrarVentaInteractiva()'], [1, 'validador.leerTextoObligatorio()  · código y DNI'], [1, 'gestor.buscarPorCodigo(codigo)'], [1, 'gestor.buscarClientePorDni(dni)'], [1, 'validador.leerConfirmacionSiNo()'], [1, 'gestor.registrarVenta(codigo, dni)'], [2, 'new Venta(siguienteIdVenta(), hoy, …)'], [2, 'inventario.remove(unidad) + ventas.add(venta)'], [2, 'guardarEnArchivo()  · o rollback si falla']], 'Vincula una unidad disponible con un cliente, descuenta el stock y persiste. La venta guarda una foto del vehículo y del comprador.'],
    ['13', 'Historial de Ventas', [[0, 'listarVentasInteractivo()'], [1, 'gestor.listarVentas()  → todas'], [1, 'gestor.listarVentasDeCliente(dni)'], [2, 'filtra por dniCliente']], 'Muestra todas las ventas ordenadas por fecha e ID, o solo las de un cliente.'],
    ['0', 'Guardar Cambios en Archivo y Salir', [[0, 'guardarAlSalir()'], [1, 'gestor.guardarEnArchivo()'], [2, 'persistidorVentas.guardarTodos(ventas)'], [2, 'persistidor.guardarTodos(inventario)'], [2, 'persistidorClientes.guardarTodos(clientes)']], 'Guarda los tres archivos y termina el bucle while: fin del programa.'],
  ];
  const term = $('#menu-term');
  term.innerHTML = '<div class="tline dim">==== SISTEMA DE GESTION - CONCESIONARIA MULTIMARCAS AUSTRAL ====</div>' +
    MENU.map(([n, t]) => `<button class="mopt" data-opt="${n}"> ${n}) ${esc(t)}</button>`).join('') +
    '<div class="tline" style="margin-top:6px">Seleccione una opcion (0-13): <span class="dim">_</span></div>';
  term.addEventListener('click', (e) => {
    const b = e.target.closest('.mopt');
    if (!b) return;
    $$('.mopt', term).forEach((x) => x.classList.toggle('sel', x === b));
    const [, title, chain, desc] = MENU.find((m) => m[0] === b.dataset.opt);
    $('#menu-chain').innerHTML = `<h4 style="margin-top:0">Opción ${b.dataset.opt}: ${esc(title)}</h4>` +
      chain.map(([lvl, txt], i) => `<div class="call l${lvl}" style="animation-delay:${i * 120}ms">${lvl ? '↳ ' : 'MenuConsola.'}${esc(txt)}</div>`).join('') +
      `<p class="desc">${esc(desc)}</p>`;
  });
})();
