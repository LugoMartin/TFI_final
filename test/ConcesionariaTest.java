import diseno.entidades.Cliente;
import diseno.excepciones.ClienteDuplicadoException;
import diseno.excepciones.ClienteNoEncontradoException;
import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.excepciones.DatosClienteInvalidosException;
import diseno.excepciones.DatosVehiculoInvalidosException;
import diseno.enums.Marca;
import diseno.excepciones.PersistenciaArchivoException;
import diseno.enums.TipoCarroceria;
import diseno.enums.TipoMotocicleta;
import diseno.entidades.Vehiculo;
import diseno.excepciones.VehiculoDuplicadoException;
import diseno.excepciones.VehiculoNoEncontradoException;
import diseno.entidades.Venta;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import negocio.servicios.ArchivoVehiculosPersistidor;
import negocio.vehiculos.Automovil;
import negocio.vehiculos.Camioneta;
import negocio.servicios.GestorConcesionaria;
import negocio.vehiculos.Motocicleta;

/**
 * Suite de pruebas automatizadas para verificar el dominio, polimorfismo,
 * colecciones, excepciones propias y persistencia en archivos de la Concesionaria.
 */
public class ConcesionariaTest {

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("concesionaria_test_");
        File tempCsv = tempDir.resolve("vehiculos_test.csv").toFile();
        File tempReporte = tempDir.resolve("reporte_test.txt").toFile();

        try {
            probarCreacionYPolimorfismo();
            probarSobreescrituraMetodosEsenciales();
            probarExcepcionesPropiasYValidaciones();
            probarPersistenciaEnArchivos(tempCsv, tempReporte);
            probarRegistroDeClientes();
            probarVentaVinculaVehiculoYCliente();
            probarNoSeReutilizaCodigoDeUnidadVendida();
            probarCargaRechazaRegistrosDuplicados();
            probarCargaCorruptaBloqueaGuardado();
            System.out.println("TODAS LAS PRUEBAS PASARON EXITOSAMENTE.");
        } finally {
            String[] archivosTemporales = {"vehiculos_test.csv", "reporte_test.txt", "clientes.csv", "ventas.csv"};
            for (String archivo : archivosTemporales) {
                Files.deleteIfExists(tempDir.resolve(archivo));
            }
            Files.deleteIfExists(tempDir);
        }
    }

    private static void probarCreacionYPolimorfismo() throws Exception {
        Vehiculo auto = new Automovil(
                "AUTO-001",
                Marca.TOYOTA,
                "Corolla",
                Integer.valueOf(2024),
                Color.BLANCO,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(28500.0),
                TipoCarroceria.SEDAN,
                Integer.valueOf(4),
                Boolean.TRUE
        );

        Vehiculo camioneta = new Camioneta(
                "CAM-001",
                Marca.FORD,
                "Ranger",
                Integer.valueOf(2021),
                Color.GRIS,
                CondicionVehiculo.USADO,
                Integer.valueOf(45000),
                Double.valueOf(34000.0),
                TipoCarroceria.PICKUP,
                Double.valueOf(1000.0),
                Boolean.TRUE
        );

        Vehiculo moto = new Motocicleta(
                "MOTO-001",
                Marca.HONDA,
                "CB500F",
                Integer.valueOf(2023),
                Color.ROJO,
                CondicionVehiculo.USADO,
                Integer.valueOf(8200),
                Double.valueOf(9500.0),
                TipoMotocicleta.NAKED,
                Integer.valueOf(471)
        );

        assertIgual("Automovil", auto.obtenerTipoVehiculo(), "Tipo de vehiculo auto");
        assertIgual("Camioneta", camioneta.obtenerTipoVehiculo(), "Tipo de vehiculo camioneta");
        assertIgual("Motocicleta", moto.obtenerTipoVehiculo(), "Tipo de vehiculo moto");

        assertVerdadero(auto.obtenerFichaDirectivo().contains("Sedan"), "Ficha directivo auto incluye carroceria");
        assertVerdadero(camioneta.obtenerFichaDirectivo().contains("Pick-up"), "Ficha directivo camioneta incluye carroceria");
        assertVerdadero(moto.obtenerFichaDirectivo().contains("Naked"), "Ficha directivo moto incluye tipo de motocicleta");
    }

    private static void probarSobreescrituraMetodosEsenciales() throws Exception {
        Automovil a1 = new Automovil(
                "AUTO-100",
                Marca.VOLKSWAGEN,
                "Golf",
                Integer.valueOf(2022),
                Color.AZUL,
                CondicionVehiculo.USADO,
                Integer.valueOf(15000),
                Double.valueOf(23000.0),
                TipoCarroceria.HATCHBACK,
                Integer.valueOf(5),
                Boolean.TRUE
        );
        Automovil a2 = new Automovil(
                "auto-100",
                Marca.PEUGEOT,
                "208",
                Integer.valueOf(2023),
                Color.NEGRO,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(21000.0),
                TipoCarroceria.HATCHBACK,
                Integer.valueOf(5),
                Boolean.FALSE
        );

        assertVerdadero(a1.equals(a2), "equals debe comparar por codigo identificatorio normalizado");
        assertIgual(Integer.valueOf(a1.hashCode()), Integer.valueOf(a2.hashCode()), "hashCode consistente con equals");
        assertVerdadero(a1.toString().contains("Golf"), "toString incluye el modelo");
    }

    private static void probarExcepcionesPropiasYValidaciones() throws Exception {
        // 1. Vehiculo 0 Km con kilometraje > 0 debe lanzar DatosVehiculoInvalidosException
        boolean lanzoInvalido = false;
        try {
            new Automovil(
                    "AUTO-ERR",
                    Marca.TOYOTA,
                    "Yaris",
                    Integer.valueOf(2024),
                    Color.BLANCO,
                    CondicionVehiculo.NUEVO,
                    Integer.valueOf(500),
                    Double.valueOf(20000.0),
                    TipoCarroceria.HATCHBACK,
                    Integer.valueOf(5),
                    Boolean.FALSE
            );
        } catch (DatosVehiculoInvalidosException ex) {
            lanzoInvalido = true;
        }
        assertVerdadero(lanzoInvalido, "Nuevo 0 Km con kilometraje > 0 debe lanzar DatosVehiculoInvalidosException");

        // 2. Vehiculo Usado con 0 Km debe lanzar DatosVehiculoInvalidosException
        boolean lanzoUsadoCeroKm = false;
        try {
            new Motocicleta(
                    "MOTO-ERR",
                    Marca.YAMAHA,
                    "MT-03",
                    Integer.valueOf(2022),
                    Color.AZUL,
                    CondicionVehiculo.USADO,
                    Integer.valueOf(0),
                    Double.valueOf(7800.0),
                    TipoMotocicleta.NAKED,
                    Integer.valueOf(321)
            );
        } catch (DatosVehiculoInvalidosException ex) {
            lanzoUsadoCeroKm = true;
        }
        assertVerdadero(lanzoUsadoCeroKm, "Usado con 0 Km debe lanzar DatosVehiculoInvalidosException");
    }

    private static void probarPersistenciaEnArchivos(File archivoCsv, File archivoReporte)
            throws DatosVehiculoInvalidosException, VehiculoDuplicadoException,
                   VehiculoNoEncontradoException, PersistenciaArchivoException {
        ArchivoVehiculosPersistidor persistidor = new ArchivoVehiculosPersistidor(archivoCsv.getAbsolutePath());
        GestorConcesionaria gestor = new GestorConcesionaria("Concesionaria Test", persistidor);

        Automovil auto = new Automovil(
                "A-01",
                Marca.TOYOTA,
                "Corolla",
                Integer.valueOf(2024),
                Color.BLANCO,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(29000.0),
                TipoCarroceria.SEDAN,
                Integer.valueOf(4),
                Boolean.TRUE
        );
        Camioneta camioneta = new Camioneta(
                "C-01",
                Marca.FORD,
                "Ranger",
                Integer.valueOf(2020),
                Color.NEGRO,
                CondicionVehiculo.USADO,
                Integer.valueOf(62000),
                Double.valueOf(31500.0),
                TipoCarroceria.PICKUP,
                Double.valueOf(1100.0),
                Boolean.TRUE
        );
        Motocicleta moto = new Motocicleta(
                "M-01",
                Marca.HONDA,
                "Tornado XR250",
                Integer.valueOf(2024),
                Color.ROJO,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(6200.0),
                TipoMotocicleta.ENDURO,
                Integer.valueOf(249)
        );

        gestor.registrarVehiculo(auto);
        gestor.registrarVehiculo(camioneta);
        gestor.registrarVehiculo(moto);

        // Verificar duplicado
        boolean lanzoDuplicado = false;
        try {
            gestor.registrarVehiculo(auto);
        } catch (VehiculoDuplicadoException ex) {
            lanzoDuplicado = true;
        }
        assertVerdadero(lanzoDuplicado, "Registrar duplicado debe lanzar VehiculoDuplicadoException");

        // Guardar en archivo y recargar en un nuevo gestor
        gestor.guardarEnArchivo();
        assertVerdadero(archivoCsv.exists(), "Archivo CSV debe existir tras guardar");

        GestorConcesionaria gestorRecargado = new GestorConcesionaria("Concesionaria Recargada", persistidor);
        gestorRecargado.cargarDesdeArchivo();

        List<Vehiculo> cargados = gestorRecargado.listarTodos();
        assertIgual(Integer.valueOf(3), Integer.valueOf(cargados.size()), "Deben recargarse 3 vehiculos desde el archivo");

        // Exportar reporte para directivos
        gestorRecargado.exportarInformeDirectivos(archivoReporte.getAbsolutePath());
        assertVerdadero(archivoReporte.exists(), "Archivo de reporte para directivos debe existir");

        // Eliminar vehiculo y comprobar VehiculoNoEncontradoException
        gestorRecargado.eliminarPorCodigo("C-01");
        assertIgual(Integer.valueOf(2), Integer.valueOf(gestorRecargado.listarTodos().size()), "Deben quedar 2 vehiculos");

        boolean lanzoNoEncontrado = false;
        try {
            gestorRecargado.buscarPorCodigo("INEXISTENTE");
        } catch (VehiculoNoEncontradoException ex) {
            lanzoNoEncontrado = true;
        }
        assertVerdadero(lanzoNoEncontrado, "Buscar inexistente debe lanzar VehiculoNoEncontradoException");
    }

    private static void probarRegistroDeClientes() throws Exception {
        Path tempDir = Files.createTempDirectory("clientes_test_");
        try {
            ArchivoVehiculosPersistidor persistidor =
                    new ArchivoVehiculosPersistidor(tempDir.resolve("vehiculos.csv").toFile().getAbsolutePath());
            GestorConcesionaria gestor = new GestorConcesionaria("Concesionaria Clientes", persistidor);

            Cliente cliente = new Cliente(
                    "30.111.222",
                    "Ana",
                    "Gomez",
                    "11 4567-8900",
                    "ana.gomez@correo.com",
                    "Av. Siempre Viva 742"
            );

            assertIgual("30111222", cliente.getDni(), "DNI normalizado sin puntos");
            gestor.registrarCliente(cliente);
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestor.listarClientes().size()),
                    "Debe quedar 1 cliente registrado");
            assertIgual("Ana", gestor.buscarClientePorDni("30111222").getNombre(),
                    "Busqueda de cliente por DNI");

            boolean lanzoDuplicado = false;
            try {
                gestor.registrarCliente(new Cliente(
                        "30111222", "Otra", "Persona", "1145678901", "otra@correo.com", "Calle 1"));
            } catch (ClienteDuplicadoException ex) {
                lanzoDuplicado = true;
            }
            assertVerdadero(lanzoDuplicado, "DNI duplicado debe lanzar ClienteDuplicadoException");

            boolean lanzoEmailInvalido = false;
            try {
                new Cliente("30111223", "Beto", "Diaz", "1145678902", "correo-invalido", "Calle 2");
            } catch (DatosClienteInvalidosException ex) {
                lanzoEmailInvalido = true;
            }
            assertVerdadero(lanzoEmailInvalido, "Email invalido debe lanzar DatosClienteInvalidosException");

            boolean lanzoDniInvalido = false;
            try {
                new Cliente("12", "Beto", "Diaz", "1145678902", "beto@correo.com", "Calle 2");
            } catch (DatosClienteInvalidosException ex) {
                lanzoDniInvalido = true;
            }
            assertVerdadero(lanzoDniInvalido, "DNI invalido debe lanzar DatosClienteInvalidosException");

            boolean lanzoNoEncontrado = false;
            try {
                gestor.buscarClientePorDni("99999999");
            } catch (ClienteNoEncontradoException ex) {
                lanzoNoEncontrado = true;
            }
            assertVerdadero(lanzoNoEncontrado, "DNI inexistente debe lanzar ClienteNoEncontradoException");

            gestor.guardarEnArchivo();
            GestorConcesionaria gestorRecargado = new GestorConcesionaria("Concesionaria Recargada", persistidor);
            gestorRecargado.cargarDesdeArchivo();
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestorRecargado.listarClientes().size()),
                    "Debe recargarse 1 cliente desde el archivo");
            assertIgual("Gomez", gestorRecargado.buscarClientePorDni("30111222").getApellido(),
                    "Apellido recargado desde el archivo");
        } finally {
            limpiarDirectorioDePrueba(tempDir);
        }
    }

    private static void probarVentaVinculaVehiculoYCliente() throws Exception {
        Path tempDir = Files.createTempDirectory("ventas_test_");
        try {
            ArchivoVehiculosPersistidor persistidor =
                    new ArchivoVehiculosPersistidor(tempDir.resolve("vehiculos.csv").toFile().getAbsolutePath());
            GestorConcesionaria gestor = new GestorConcesionaria("Concesionaria Ventas", persistidor);

            gestor.registrarCliente(new Cliente(
                    "27888999", "Bruno", "Diaz", "1145678910", "bruno@correo.com", "Calle Falsa 123"));

            Motocicleta moto = new Motocicleta(
                    "M-77",
                    Marca.HONDA,
                    "CB500F",
                    Integer.valueOf(2023),
                    Color.ROJO,
                    CondicionVehiculo.USADO,
                    Integer.valueOf(8200),
                    Double.valueOf(9500.0),
                    TipoMotocicleta.NAKED,
                    Integer.valueOf(471)
            );
            gestor.registrarVehiculo(moto);

            Venta venta = gestor.registrarVenta("m-77", "27888999");
            assertIgual("M-77", venta.getCodigoVehiculo(), "La venta referencia el codigo de la unidad");
            assertIgual("27888999", venta.getDniCliente(), "La venta referencia el DNI del cliente");
            assertIgual(Double.valueOf(9500.0), venta.getPrecioVenta(), "La venta toma el precio de la unidad");
            assertVerdadero(venta.getDescripcionVehiculo().contains("CB500F"),
                    "La venta conserva la descripcion de la unidad vendida");
            assertIgual(Integer.valueOf(0), Integer.valueOf(gestor.listarTodos().size()),
                    "La unidad vendida debe salir del inventario activo");
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestor.listarVentas().size()),
                    "Debe quedar 1 venta en el historial");
            assertIgual(Integer.valueOf(1),
                    Integer.valueOf(gestor.listarVentasDeCliente("27888999").size()),
                    "El historial debe filtrar ventas por cliente");

            boolean lanzoReventa = false;
            try {
                gestor.registrarVenta("M-77", "27888999");
            } catch (VehiculoNoEncontradoException ex) {
                lanzoReventa = true;
            }
            assertVerdadero(lanzoReventa, "Una unidad ya vendida no puede venderse dos veces");

            gestor.registrarVehiculo(new Automovil(
                    "A-99",
                    Marca.TOYOTA,
                    "Corolla",
                    Integer.valueOf(2024),
                    Color.BLANCO,
                    CondicionVehiculo.NUEVO,
                    Integer.valueOf(0),
                    Double.valueOf(29000.0),
                    TipoCarroceria.SEDAN,
                    Integer.valueOf(4),
                    Boolean.TRUE
            ));

            boolean lanzoClienteInexistente = false;
            try {
                gestor.registrarVenta("A-99", "11111111");
            } catch (ClienteNoEncontradoException ex) {
                lanzoClienteInexistente = true;
            }
            assertVerdadero(lanzoClienteInexistente,
                    "Vender a un cliente inexistente debe lanzar ClienteNoEncontradoException");
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestor.listarTodos().size()),
                    "Una venta fallida no debe descontar stock");

            gestor.guardarEnArchivo();
            GestorConcesionaria gestorRecargado = new GestorConcesionaria("Concesionaria Recargada", persistidor);
            gestorRecargado.cargarDesdeArchivo();
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestorRecargado.listarClientes().size()),
                    "Debe recargarse el cliente desde el archivo");
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestorRecargado.listarVentas().size()),
                    "Debe recargarse la venta desde el archivo");
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestorRecargado.listarTodos().size()),
                    "El stock recargado no debe incluir la unidad vendida");
            assertIgual("A-99", gestorRecargado.listarTodos().get(0).getCodigo(),
                    "El stock recargado conserva la unidad disponible");
        } finally {
            limpiarDirectorioDePrueba(tempDir);
        }
    }

    private static void probarNoSeReutilizaCodigoDeUnidadVendida() throws Exception {
        Path tempDir = Files.createTempDirectory("codigo_vendido_test_");
        try {
            ArchivoVehiculosPersistidor persistidor =
                    new ArchivoVehiculosPersistidor(tempDir.resolve("vehiculos.csv").toFile().getAbsolutePath());
            GestorConcesionaria gestor = new GestorConcesionaria("Concesionaria Historial", persistidor);
            gestor.registrarCliente(new Cliente(
                    "27888999", "Bruno", "Diaz", "1145678910", "bruno@correo.com", "Calle Falsa 123"));
            gestor.registrarVehiculo(autoDePrueba("H-1"));
            gestor.registrarVenta("H-1", "27888999");

            boolean lanzoDuplicado = false;
            try {
                gestor.registrarVehiculo(autoDePrueba("h-1"));
            } catch (VehiculoDuplicadoException ex) {
                lanzoDuplicado = true;
            }
            assertVerdadero(lanzoDuplicado,
                    "El codigo de una unidad vendida no debe reutilizarse (el historial quedaria ambiguo)");
            assertIgual(Integer.valueOf(1), Integer.valueOf(gestor.listarVentas().size()),
                    "El rechazo no debe alterar el historial de ventas");
        } finally {
            limpiarDirectorioDePrueba(tempDir);
        }
    }

    private static void probarCargaRechazaRegistrosDuplicados() throws Exception {
        Path tempDir = Files.createTempDirectory("duplicados_test_");
        try {
            ArchivoVehiculosPersistidor persistidor =
                    new ArchivoVehiculosPersistidor(tempDir.resolve("vehiculos.csv").toFile().getAbsolutePath());
            GestorConcesionaria gestor = new GestorConcesionaria("Concesionaria Duplicados", persistidor);
            gestor.registrarCliente(new Cliente(
                    "27888999", "Bruno", "Diaz", "1145678910", "bruno@correo.com", "Calle Falsa 123"));
            gestor.registrarCliente(new Cliente(
                    "30111222", "Ana", "Gomez", "1145678900", "ana@correo.com", "Av. 1"));
            gestor.guardarEnArchivo();

            Path archivoClientes = tempDir.resolve("clientes.csv");
            String filaDuplicada = null;
            for (String linea : Files.readAllLines(archivoClientes, StandardCharsets.UTF_8)) {
                if (linea.contains("27888999")) {
                    filaDuplicada = linea;
                }
            }
            assertVerdadero(filaDuplicada != null, "El archivo de clientes debe contener el DNI de prueba");
            Files.write(archivoClientes,
                    (System.lineSeparator() + filaDuplicada).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.APPEND);

            GestorConcesionaria recargado = new GestorConcesionaria("Concesionaria Recargada", persistidor);
            boolean lanzoDuplicado = false;
            try {
                recargado.cargarDesdeArchivo();
            } catch (PersistenciaArchivoException ex) {
                lanzoDuplicado = ex.getMessage().contains("DNI duplicado");
            }
            assertVerdadero(lanzoDuplicado,
                    "Un DNI duplicado en clientes.csv debe reportarse, no descartarse en silencio");

            boolean bloqueoGuardado = false;
            try {
                recargado.guardarEnArchivo();
            } catch (PersistenciaArchivoException ex) {
                bloqueoGuardado = ex.getMessage().contains("Guardado bloqueado");
            }
            assertVerdadero(bloqueoGuardado, "Tras una carga fallida el guardado debe quedar bloqueado");
        } finally {
            limpiarDirectorioDePrueba(tempDir);
        }
    }

    private static void probarCargaCorruptaBloqueaGuardado() throws Exception {
        Path tempDir = Files.createTempDirectory("corrupto_test_");
        try {
            ArchivoVehiculosPersistidor persistidor =
                    new ArchivoVehiculosPersistidor(tempDir.resolve("vehiculos.csv").toFile().getAbsolutePath());
            GestorConcesionaria gestor = new GestorConcesionaria("Concesionaria Corrupta", persistidor);
            gestor.registrarCliente(new Cliente(
                    "27888999", "Bruno", "Diaz", "1145678910", "bruno@correo.com", "Calle Falsa 123"));
            gestor.registrarVehiculo(autoDePrueba("C-1"));
            gestor.registrarVenta("C-1", "27888999");
            gestor.guardarEnArchivo();

            Path archivoVentas = tempDir.resolve("ventas.csv");
            Files.write(archivoVentas, ("LINEA-CORRUPTA" + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.APPEND);

            GestorConcesionaria recargado = new GestorConcesionaria("Concesionaria Corrupta", persistidor);
            boolean lanzoCorrupto = false;
            try {
                recargado.cargarDesdeArchivo();
            } catch (PersistenciaArchivoException ex) {
                lanzoCorrupto = true;
            }
            assertVerdadero(lanzoCorrupto, "Una linea corrupta en ventas.csv debe reportarse como error de archivo");

            boolean bloqueoGuardado = false;
            try {
                recargado.guardarEnArchivo();
            } catch (PersistenciaArchivoException ex) {
                bloqueoGuardado = ex.getMessage().contains("Guardado bloqueado");
            }
            assertVerdadero(bloqueoGuardado,
                    "Un guardado posterior a una carga fallida no debe sobrescribir los archivos");

            String contenidoVentas = new String(Files.readAllBytes(archivoVentas), StandardCharsets.UTF_8);
            assertVerdadero(contenidoVentas.contains("C-1"),
                    "El historial de ventas persistido no debe perderse");
            String contenidoClientes = new String(
                    Files.readAllBytes(tempDir.resolve("clientes.csv")), StandardCharsets.UTF_8);
            assertVerdadero(contenidoClientes.contains("27888999"),
                    "Los clientes persistidos no deben perderse");
        } finally {
            limpiarDirectorioDePrueba(tempDir);
        }
    }

    private static Vehiculo autoDePrueba(String codigo) throws Exception {
        return new Automovil(
                codigo,
                Marca.TOYOTA,
                "Corolla",
                Integer.valueOf(2024),
                Color.BLANCO,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(29000.0),
                TipoCarroceria.SEDAN,
                Integer.valueOf(4),
                Boolean.TRUE
        );
    }

    private static void limpiarDirectorioDePrueba(Path tempDir) throws Exception {
        String[] nombres = {"vehiculos.csv", "clientes.csv", "ventas.csv"};
        for (String nombre : nombres) {
            Files.deleteIfExists(tempDir.resolve(nombre));
        }
        Files.deleteIfExists(tempDir);
    }

    private static void assertVerdadero(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("Fallo asercion: " + mensaje);
        }
    }

    private static void assertIgual(Object esperado, Object actual, String mensaje) {
        if (esperado == null ? actual != null : !esperado.equals(actual)) {
            throw new AssertionError("Fallo asercion [" + mensaje + "]: esperado=" + esperado + ", actual=" + actual);
        }
    }
}
