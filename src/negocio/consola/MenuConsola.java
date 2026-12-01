package negocio.consola;

import diseno.entidades.Cliente;
import diseno.entidades.Vehiculo;
import diseno.entidades.Venta;
import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.enums.Marca;
import diseno.enums.TipoCarroceria;
import diseno.enums.TipoMotocicleta;
import diseno.excepciones.ClienteDuplicadoException;
import diseno.excepciones.ClienteNoEncontradoException;
import diseno.excepciones.ConcesionariaException;
import diseno.excepciones.DatosClienteInvalidosException;
import diseno.excepciones.DatosVehiculoInvalidosException;
import diseno.excepciones.PersistenciaArchivoException;
import diseno.excepciones.VehiculoDuplicadoException;
import diseno.excepciones.VehiculoNoEncontradoException;
import diseno.excepciones.VentaInvalidaException;
import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import negocio.servicios.GestorConcesionaria;
import negocio.vehiculos.Automovil;
import negocio.vehiculos.Camioneta;
import negocio.vehiculos.Motocicleta;

/**
 * Controlador de interaccion por consola del paquete {@code negocio}.
 * <p>
 * Presenta menus claros, guia al operador paso a paso con controles de "data-entry",
 * informa el resultado de cada operacion y coordina la persistencia automatica y manual
 * en archivos planos.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class MenuConsola {

    private static final String RUTA_REPORTE_DIRECTIVOS = "datos/informe_directivos.txt";

    private final GestorConcesionaria gestor;
    private final ValidadorDataEntry validador;

    /**
     * Construye el menu interactivo de consola.
     *
     * @param gestor  instancia del gestor de negocio de la concesionaria
     * @param scanner lector de entrada estandar
     */
    public MenuConsola(GestorConcesionaria gestor, Scanner scanner) {
        this.gestor = gestor;
        this.validador = new ValidadorDataEntry(scanner);
    }

    /**
     * Inicia el ciclo principal de interaccion con el usuario por consola.
     */
    public void iniciar() {
        mostrarBannerBienvenida();
        inicializarDatosDesdeArchivo();

        boolean continuar = true;
        while (continuar) {
            mostrarOpcionesMenuPrincipal();
            Integer opcion = validador.leerEnteroEnRango(
                    "Seleccione una opcion (0-13): ",
                    Integer.valueOf(0),
                    Integer.valueOf(13)
            );

            System.out.println();
            switch (opcion.intValue()) {
                case 1:
                    mostrarInformeDirectivosEnConsola();
                    break;
                case 2:
                    listarInventarioDetallado();
                    break;
                case 3:
                    registrarNuevoVehiculoInteractivo();
                    break;
                case 4:
                    buscarVehiculoPorCodigoInteractivo();
                    break;
                case 5:
                    filtrarVehiculosInteractivo();
                    break;
                case 6:
                    modificarVehiculoInteractivo();
                    break;
                case 7:
                    eliminarVehiculoInteractivo();
                    break;
                case 8:
                    exportarInformeDirectivosAArchivo();
                    break;
                case 9:
                    recargarInventarioDesdeArchivo();
                    break;
                case 10:
                    registrarClienteInteractivo();
                    break;
                case 11:
                    listarClientesInteractivo();
                    break;
                case 12:
                    registrarVentaInteractiva();
                    break;
                case 13:
                    listarVentasInteractivo();
                    break;
                case 0:
                    continuar = false;
                    guardarAlSalir();
                    break;
                default:
                    System.out.println("[!] Opcion no reconocida.");
                    break;
            }
        }
    }

    /**
     * Muestra el encabezado institucional del sistema.
     */
    private void mostrarBannerBienvenida() {
        System.out.println("================================================================================");
        System.out.println("   SISTEMA DE GESTION - " + gestor.getNombreConcesionaria().toUpperCase());
        System.out.println("   Automoviles, Camionetas y Motocicletas (Nuevos 0 Km y Usados)");
        System.out.println("   Inventario | Clientes | Ventas | Esquema Diseno vs. Negocio");
        System.out.println("   Persistencia en Archivos CSV");
        System.out.println("================================================================================");
    }

    /**
     * Carga los datos existentes en el archivo o genera el lote inicial de prueba.
     */
    private void inicializarDatosDesdeArchivo() {
        try {
            Boolean creoSemilla = gestor.inicializarInventarioConDatosDePruebaSiNoExisteArchivo();
            if (Boolean.TRUE.equals(creoSemilla)) {
                System.out.println("[Info] No se detecto archivo previo. Se genero un lote inicial de vehiculos y clientes de prueba en: "
                        + gestor.getRutaArchivoPersistencia());
            } else {
                System.out.println("[Info] Datos cargados exitosamente desde archivo: "
                        + gestor.getRutaArchivoPersistencia()
                        + " (" + gestor.listarTodos().size() + " unidades, "
                        + gestor.listarClientes().size() + " clientes, "
                        + gestor.listarVentas().size() + " ventas).");
            }
        } catch (ConcesionariaException ex) {
            System.out.println("[Advertencia] Problema al inicializar los archivos de datos: " + ex.getMessage());
            System.out.println("[Advertencia] El guardado queda bloqueado para no sobrescribir datos existentes. "
                    + "Corrija o restaure el archivo y use la opcion 9 para recargar.");
        }
    }

    /**
     * Despliega el menu principal de opciones.
     */
    private void mostrarOpcionesMenuPrincipal() {
        System.out.println();
        System.out.println("------------------------------ MENU PRINCIPAL ------------------------------");
        System.out.println(" 1) Ver Informe para Directivos (Marca, Modelo, Anio, Color, Carroceria/Tipo)");
        System.out.println(" 2) Listar Inventario Completo (con detalles tecnicos y gastos admin.)");
        System.out.println(" 3) Registrar un Nuevo Vehiculo (Automovil, Camioneta o Motocicleta)");
        System.out.println(" 4) Buscar un Vehiculo por Codigo / Patente");
        System.out.println(" 5) Filtrar Vehiculos (por Condicion 0 Km/Usado, Marca o Categoria)");
        System.out.println(" 6) Modificar Precio, Color o Kilometraje de un Vehiculo");
        System.out.println(" 7) Eliminar / Dar de Baja un Vehiculo por Codigo");
        System.out.println(" 8) Exportar Informe de Directivos a Archivo de Texto (" + RUTA_REPORTE_DIRECTIVOS + ")");
        System.out.println(" 9) Recargar Vehiculos, Clientes y Ventas desde los Archivos");
        System.out.println(" 10) Registrar Cliente (Comprador / Particular que entrega un usado)");
        System.out.println(" 11) Listar / Buscar Clientes Registrados");
        System.out.println(" 12) Registrar Venta (Vincular Vehiculo con Cliente)");
        System.out.println(" 13) Historial de Ventas (Todas o por Cliente)");
        System.out.println(" 0) Guardar Cambios en Archivo y Salir");
        System.out.println("----------------------------------------------------------------------------");
    }

    /**
     * Muestra por consola el informe ejecutivo solicitado por los directivos.
     */
    private void mostrarInformeDirectivosEnConsola() {
        System.out.print(gestor.generarInformeDirectivos());
    }

    /**
     * Lista cada unidad mostrando su metodo {@code toString()} polimorfico.
     */
    private void listarInventarioDetallado() {
        List<Vehiculo> lista = gestor.listarTodos();
        System.out.println("==================== LISTADO DETALLADO DEL INVENTARIO ====================");
        if (lista.isEmpty()) {
            System.out.println(" [!] El inventario se encuentra vacio.");
            return;
        }
        for (int i = 0; i < lista.size(); i++) {
            System.out.printf(" %2d) %s%n", Integer.valueOf(i + 1), lista.get(i).toString());
        }
        System.out.println("==========================================================================");
    }

    /**
     * Guia al usuario con controles de data-entry para dar de alta un Automovil,
     * una Camioneta o una Motocicleta, persistiendo inmediatamente en el archivo.
     */
    private void registrarNuevoVehiculoInteractivo() {
        System.out.println("=== ALTA DE VEHICULO EN LA CONCESIONARIA ===");
        System.out.println(" Seleccione la categoria de vehiculo a registrar:");
        System.out.println("  1) Automovil");
        System.out.println("  2) Camioneta");
        System.out.println("  3) Motocicleta");

        Integer tipoOpcion = validador.leerEnteroEnRango(
                " Ingrese opcion (1-3): ",
                Integer.valueOf(1),
                Integer.valueOf(3)
        );

        String codigo = validador.leerTextoObligatorio(" Ingrese Codigo Interno o Patente (ej. AUT-105): ");
        Marca marca = validador.seleccionarMarca();
        String modelo = validador.leerTextoObligatorio(" Ingrese Modelo (ej. Corolla / Ranger / CB500F): ");

        Integer anioMaximo = Integer.valueOf(Year.now().getValue() + 1);
        Integer anio = validador.leerEnteroEnRango(
                " Ingrese Anio de Fabricacion (" + Vehiculo.ANIO_MINIMO + "-" + anioMaximo + "): ",
                Vehiculo.ANIO_MINIMO,
                anioMaximo
        );

        Color color = validador.seleccionarColor();
        CondicionVehiculo condicion = validador.seleccionarCondicion();

        Integer kilometraje;
        if (Boolean.TRUE.equals(condicion.getEsCeroKilometro())) {
            kilometraje = Integer.valueOf(0);
            System.out.println("  [Control Data-Entry] Unidad NUEVA (0 Km): Kilometraje fijado automaticamente en 0 Km.");
        } else {
            kilometraje = validador.leerEnteroEnRango(
                    " Ingrese Kilometraje recorrido (1 - 2,000,000 Km): ",
                    Integer.valueOf(1),
                    Integer.valueOf(2000000)
            );
        }

        Double precio = validador.leerDecimalEnRango(
                " Ingrese Precio de Venta en USD (100 - 1,000,000): ",
                Double.valueOf(100.0),
                Double.valueOf(1000000.0)
        );

        try {
            Vehiculo nuevo;
            if (tipoOpcion.intValue() == 1) {
                TipoCarroceria carroceria = validador.seleccionarCarroceriaCompatible(Boolean.TRUE);
                Integer puertas = validador.leerEnteroEnRango(
                        " Ingrese Cantidad de Puertas (2-5): ",
                        Integer.valueOf(2),
                        Integer.valueOf(5)
                );
                Boolean esAutomatico = validador.leerConfirmacionSiNo(" Posee transmision automatica?");
                nuevo = new Automovil(
                        codigo, marca, modelo, anio, color, condicion,
                        kilometraje, precio, carroceria, puertas, esAutomatico
                );
            } else if (tipoOpcion.intValue() == 2) {
                TipoCarroceria carroceria = validador.seleccionarCarroceriaCompatible(Boolean.FALSE);
                Double capacidadKg = validador.leerDecimalEnRango(
                        " Ingrese Capacidad de Carga en Kg (200 - 5000): ",
                        Double.valueOf(200.0),
                        Double.valueOf(5000.0)
                );
                Boolean es4x4 = validador.leerConfirmacionSiNo(" Posee traccion 4x4?");
                nuevo = new Camioneta(
                        codigo, marca, modelo, anio, color, condicion,
                        kilometraje, precio, carroceria, capacidadKg, es4x4
                );
            } else {
                TipoMotocicleta tipoMoto = validador.seleccionarTipoMotocicleta();
                Integer cilindrada = validador.leerEnteroEnRango(
                        " Ingrese Cilindrada en cc (49 - 2500): ",
                        Integer.valueOf(49),
                        Integer.valueOf(2500)
                );
                nuevo = new Motocicleta(
                        codigo, marca, modelo, anio, color, condicion,
                        kilometraje, precio, tipoMoto, cilindrada
                );
            }

            gestor.registrarVehiculo(nuevo);
            gestor.guardarEnArchivo();
            System.out.println(" [OK] Vehiculo registrado y persistido exitosamente:");
            System.out.println("      " + nuevo.obtenerFichaDirectivo());
        } catch (VehiculoDuplicadoException | DatosVehiculoInvalidosException | PersistenciaArchivoException ex) {
            System.out.println(" [Error de Negocio/Persistencia] " + ex.getMessage());
        }
    }

    /**
     * Permite buscar un vehiculo puntual por su codigo y visualizar todos sus datos.
     */
    private void buscarVehiculoPorCodigoInteractivo() {
        String codigo = validador.leerTextoObligatorio(" Ingrese el Codigo del vehiculo a buscar: ");
        try {
            Vehiculo encontrado = gestor.buscarPorCodigo(codigo);
            System.out.println(" [OK] Vehiculo encontrado:");
            System.out.println("   -> Ficha Directivo: " + encontrado.obtenerFichaDirectivo());
            System.out.println("   -> Detalle Completo: " + encontrado.toString());
        } catch (VehiculoNoEncontradoException ex) {
            System.out.println(" [!] " + ex.getMessage());
        }
    }

    /**
     * Submenu para filtrar vehiculos por Condicion (Nuevo 0 Km / Usado), Marca o Tipo.
     */
    private void filtrarVehiculosInteractivo() {
        System.out.println("=== FILTRADO DE VEHICULOS ===");
        System.out.println("  1) Filtrar por Condicion (Nuevo 0 Km vs. Usado)");
        System.out.println("  2) Filtrar por Marca");
        System.out.println("  3) Filtrar por Categoria (Automovil / Camioneta / Motocicleta)");

        Integer criterio = validador.leerEnteroEnRango(
                " Seleccione criterio de filtro (1-3): ",
                Integer.valueOf(1),
                Integer.valueOf(3)
        );

        List<Vehiculo> resultado;
        String descripcionFiltro;

        if (criterio.intValue() == 1) {
            CondicionVehiculo condicion = validador.seleccionarCondicion();
            resultado = gestor.filtrarPorCondicion(condicion);
            descripcionFiltro = "Condicion = " + condicion.getEtiqueta();
        } else if (criterio.intValue() == 2) {
            Marca marca = validador.seleccionarMarca();
            resultado = gestor.filtrarPorMarca(marca);
            descripcionFiltro = "Marca = " + marca.getNombreMostrar();
        } else {
            System.out.println("   1) Automovil");
            System.out.println("   2) Camioneta");
            System.out.println("   3) Motocicleta");
            Integer cat = validador.leerEnteroEnRango(
                    "  Seleccione Categoria (1-3): ",
                    Integer.valueOf(1),
                    Integer.valueOf(3)
            );
            String nombreCat = cat.intValue() == 1 ? "Automovil" : (cat.intValue() == 2 ? "Camioneta" : "Motocicleta");
            resultado = gestor.filtrarPorTipoVehiculo(nombreCat);
            descripcionFiltro = "Categoria = " + nombreCat;
        }

        System.out.println("--- Resultados para [" + descripcionFiltro + "] (" + resultado.size() + " encontrados) ---");
        if (resultado.isEmpty()) {
            System.out.println(" [!] No se hallaron vehiculos que coincidan con el filtro seleccionado.");
            return;
        }
        for (Vehiculo v : resultado) {
            System.out.println("  * " + v.obtenerFichaDirectivo());
        }
    }

    /**
     * Permite actualizar los atributos comerciales de un vehiculo existente y guarda los cambios en archivo.
     */
    private void modificarVehiculoInteractivo() {
        String codigo = validador.leerTextoObligatorio(" Ingrese el Codigo del vehiculo a modificar: ");
        try {
            Vehiculo v = gestor.buscarPorCodigo(codigo);
            System.out.println(" Vehiculo actual: " + v.obtenerFichaDirectivo());
            System.out.println(" Que dato desea actualizar?");
            System.out.println("  1) Color");
            System.out.println("  2) Condicion y Kilometraje");
            System.out.println("  3) Precio de Venta");

            Integer op = validador.leerEnteroEnRango(
                    " Seleccione opcion (1-3): ",
                    Integer.valueOf(1),
                    Integer.valueOf(3)
            );

            if (op.intValue() == 1) {
                Color nuevoColor = validador.seleccionarColor();
                v.setColor(nuevoColor);
            } else if (op.intValue() == 2) {
                CondicionVehiculo nuevaCondicion = validador.seleccionarCondicion();
                Integer nuevoKm = Boolean.TRUE.equals(nuevaCondicion.getEsCeroKilometro())
                        ? Integer.valueOf(0)
                        : validador.leerEnteroEnRango(
                                " Ingrese nuevo kilometraje (1 - 2,000,000 Km): ",
                                Integer.valueOf(1),
                                Integer.valueOf(2000000)
                        );
                v.validarYAsignarCondicionYKilometraje(nuevaCondicion, nuevoKm);
            } else {
                Double nuevoPrecio = validador.leerDecimalEnRango(
                        " Ingrese nuevo precio en USD (100 - 1,000,000): ",
                        Double.valueOf(100.0),
                        Double.valueOf(1000000.0)
                );
                v.setPrecio(nuevoPrecio);
            }

            gestor.guardarEnArchivo();
            System.out.println(" [OK] Vehiculo actualizado y guardado en archivo:");
            System.out.println("      " + v.obtenerFichaDirectivo());
        } catch (VehiculoNoEncontradoException | DatosVehiculoInvalidosException | PersistenciaArchivoException ex) {
            System.out.println(" [Error] " + ex.getMessage());
        }
    }

    /**
     * Permite dar de baja un vehiculo existente previa confirmacion del usuario.
     */
    private void eliminarVehiculoInteractivo() {
        String codigo = validador.leerTextoObligatorio(" Ingrese el Codigo del vehiculo a eliminar: ");
        try {
            Vehiculo encontrado = gestor.buscarPorCodigo(codigo);
            System.out.println(" Vehiculo seleccionado: " + encontrado.obtenerFichaDirectivo());
            Boolean confirma = validador.leerConfirmacionSiNo(" Confirma la baja definitiva de esta unidad?");
            if (Boolean.TRUE.equals(confirma)) {
                gestor.eliminarPorCodigo(codigo);
                gestor.guardarEnArchivo();
                System.out.println(" [OK] Vehiculo eliminado y archivo sincronizado.");
            } else {
                System.out.println(" [Info] Operacion cancelada por el usuario.");
            }
        } catch (VehiculoNoEncontradoException | PersistenciaArchivoException ex) {
            System.out.println(" [Error] " + ex.getMessage());
        }
    }

    /**
     * Guia al usuario en el alta de un cliente con controles de data-entry y persiste el alta.
     */
    private void registrarClienteInteractivo() {
        System.out.println("=== ALTA DE CLIENTE EN LA CONCESIONARIA ===");
        String dni = validador.leerTextoObligatorio(" Ingrese DNI (7 u 8 digitos, puede usar puntos): ");
        String nombre = validador.leerTextoObligatorio(" Ingrese Nombre: ");
        String apellido = validador.leerTextoObligatorio(" Ingrese Apellido: ");
        String telefono = validador.leerTextoObligatorio(" Ingrese Telefono (ej. 11 4567-8900): ");
        String email = validador.leerTextoObligatorio(" Ingrese Email (ej. nombre@dominio.com): ");
        String direccion = validador.leerTextoObligatorio(" Ingrese Direccion: ");

        try {
            Cliente nuevo = new Cliente(dni, nombre, apellido, telefono, email, direccion);
            gestor.registrarCliente(nuevo);
            gestor.guardarEnArchivo();
            System.out.println(" [OK] Cliente registrado y persistido exitosamente:");
            System.out.println("      " + nuevo);
        } catch (DatosClienteInvalidosException | ClienteDuplicadoException | PersistenciaArchivoException ex) {
            System.out.println(" [Error de Negocio/Persistencia] " + ex.getMessage());
        }
    }

    /**
     * Permite listar todos los clientes o buscar uno por DNI junto a sus operaciones.
     */
    private void listarClientesInteractivo() {
        System.out.println("=== CLIENTES REGISTRADOS ===");
        System.out.println("  1) Listar todos los clientes");
        System.out.println("  2) Buscar un cliente por DNI");

        Integer opcion = validador.leerEnteroEnRango(
                " Seleccione opcion (1-2): ",
                Integer.valueOf(1),
                Integer.valueOf(2)
        );

        if (opcion.intValue() == 1) {
            List<Cliente> lista = gestor.listarClientes();
            if (lista.isEmpty()) {
                System.out.println(" [!] No hay clientes registrados. Utilice la opcion 10 para dar el alta.");
                return;
            }
            for (int i = 0; i < lista.size(); i++) {
                System.out.printf(" %2d) %s%n", Integer.valueOf(i + 1), lista.get(i).toString());
            }
            return;
        }

        String dni = validador.leerTextoObligatorio(" Ingrese el DNI del cliente a buscar: ");
        try {
            Cliente encontrado = gestor.buscarClientePorDni(dni);
            System.out.println(" [OK] Cliente encontrado:");
            System.out.println("   -> " + encontrado);
            List<Venta> operaciones = gestor.listarVentasDeCliente(encontrado.getDni());
            System.out.println("   -> Operaciones registradas: " + operaciones.size());
            for (Venta venta : operaciones) {
                System.out.println("      * " + venta);
            }
        } catch (ClienteNoEncontradoException ex) {
            System.out.println(" [!] " + ex.getMessage());
        }
    }

    /**
     * Registra la venta de una unidad disponible a un cliente, confirmando antes la baja del stock.
     */
    private void registrarVentaInteractiva() {
        System.out.println("=== REGISTRO DE VENTA (VINCULO VEHICULO - CLIENTE) ===");

        List<Vehiculo> disponibles = gestor.listarTodos();
        if (disponibles.isEmpty()) {
            System.out.println(" [!] No hay unidades disponibles en el inventario para vender.");
            return;
        }
        if (gestor.listarClientes().isEmpty()) {
            System.out.println(" [!] No hay clientes registrados. Registre un cliente (opcion 10) antes de vender.");
            return;
        }

        System.out.println(" Unidades disponibles:");
        for (Vehiculo v : disponibles) {
            System.out.println("   * " + v.obtenerFichaDirectivo());
        }

        String codigo = validador.leerTextoObligatorio(" Ingrese el Codigo de la unidad a vender: ");
        String dni = validador.leerTextoObligatorio(" Ingrese el DNI del comprador: ");

        try {
            Vehiculo unidad = gestor.buscarPorCodigo(codigo);
            Cliente comprador = gestor.buscarClientePorDni(dni);
            System.out.println(" Unidad:    " + unidad.obtenerFichaDirectivo());
            System.out.println(" Comprador: " + comprador);

            Boolean confirma = validador.leerConfirmacionSiNo(
                    " Confirma la venta y la baja de la unidad del stock?");
            if (!Boolean.TRUE.equals(confirma)) {
                System.out.println(" [Info] Venta cancelada por el usuario.");
                return;
            }

            Venta venta = gestor.registrarVenta(unidad.getCodigo(), comprador.getDni());
            System.out.println(" [OK] Venta registrada y persistida exitosamente:");
            System.out.println("      " + venta);
            System.out.println("      La unidad salio del inventario activo y quedo en el historial de ventas.");
        } catch (VehiculoNoEncontradoException | ClienteNoEncontradoException
                 | VentaInvalidaException | PersistenciaArchivoException ex) {
            System.out.println(" [Error de Negocio/Persistencia] " + ex.getMessage());
        }
    }

    /**
     * Submenu para consultar el historial completo de ventas o las ventas de un cliente.
     */
    private void listarVentasInteractivo() {
        System.out.println("=== HISTORIAL DE VENTAS ===");
        System.out.println("  1) Ver todas las ventas");
        System.out.println("  2) Ver las ventas de un cliente (por DNI)");

        Integer opcion = validador.leerEnteroEnRango(
                " Seleccione opcion (1-2): ",
                Integer.valueOf(1),
                Integer.valueOf(2)
        );

        try {
            List<Venta> lista;
            if (opcion.intValue() == 1) {
                lista = gestor.listarVentas();
            } else {
                String dni = validador.leerTextoObligatorio(" Ingrese el DNI del cliente: ");
                lista = gestor.listarVentasDeCliente(dni);
            }

            if (lista.isEmpty()) {
                System.out.println(" [!] No hay ventas registradas para el criterio seleccionado.");
                return;
            }

            Double total = Double.valueOf(0.0);
            for (Venta venta : lista) {
                System.out.println("  * " + venta);
                total = Double.valueOf(total.doubleValue() + venta.getPrecioVenta().doubleValue());
            }
            System.out.printf(Locale.US, " Total operado: USD %,.2f (%d operaciones)%n",
                    total, Integer.valueOf(lista.size()));
        } catch (ClienteNoEncontradoException ex) {
            System.out.println(" [!] " + ex.getMessage());
        }
    }

    /**
     * Exporta el informe para directivos a un archivo de texto plano.
     */
    private void exportarInformeDirectivosAArchivo() {
        try {
            gestor.exportarInformeDirectivos(RUTA_REPORTE_DIRECTIVOS);
            System.out.println(" [OK] Informe para directivos exportado exitosamente en: " + RUTA_REPORTE_DIRECTIVOS);
        } catch (PersistenciaArchivoException ex) {
            System.out.println(" [Error de Archivo] " + ex.getMessage());
        }
    }

    /**
     * Recarga vehiculos, clientes y ventas leyendo los archivos CSV desde disco.
     */
    private void recargarInventarioDesdeArchivo() {
        try {
            gestor.cargarDesdeArchivo();
            System.out.println(" [OK] Datos recargados desde disco.");
            System.out.println("      Vehiculos: " + gestor.listarTodos().size()
                    + " | Clientes: " + gestor.listarClientes().size()
                    + " | Ventas: " + gestor.listarVentas().size());
            System.out.println("      Archivos: '" + gestor.getRutaArchivoPersistencia()
                    + "', '" + gestor.getRutaArchivoClientes()
                    + "' y '" + gestor.getRutaArchivoVentas() + "'.");
        } catch (PersistenciaArchivoException ex) {
            System.out.println(" [Error de Archivo] " + ex.getMessage());
        }
    }

    /**
     * Persiste el estado final antes de finalizar la ejecucion del programa.
     */
    private void guardarAlSalir() {
        try {
            gestor.guardarEnArchivo();
            System.out.println("[OK] Datos guardados en '" + gestor.getRutaArchivoPersistencia()
                    + "'. Gracias por utilizar el sistema.");
        } catch (PersistenciaArchivoException ex) {
            System.out.println("[Error al guardar en salida] " + ex.getMessage());
        }
    }
}
