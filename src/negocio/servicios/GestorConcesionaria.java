package negocio.servicios;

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
import diseno.excepciones.DatosClienteInvalidosException;
import diseno.excepciones.DatosVehiculoInvalidosException;
import diseno.excepciones.PersistenciaArchivoException;
import diseno.excepciones.VehiculoDuplicadoException;
import diseno.excepciones.VehiculoNoEncontradoException;
import diseno.excepciones.VentaInvalidaException;
import diseno.interfaces.IGestionConcesionaria;
import diseno.interfaces.IPersistibleArchivo;
import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import negocio.vehiculos.Automovil;
import negocio.vehiculos.Camioneta;
import negocio.vehiculos.Motocicleta;

/**
 * Clase de negocio principal encargada de gestionar la coleccion de vehiculos
 * de la Concesionaria Multimarcas y coordinar su persistencia en archivos.
 * <p>
 * Implementa la interfaz {@link IGestionConcesionaria} y utiliza una coleccion
 * {@link List} ({@link ArrayList}) apoyada en los metodos sobreescritos
 * {@link Vehiculo#equals(Object)}, {@link Vehiculo#hashCode()} y {@link Vehiculo#compareTo(Vehiculo)}.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class GestorConcesionaria implements IGestionConcesionaria {

    private final String nombreConcesionaria;
    private final List<Vehiculo> inventario;
    private final List<Cliente> clientes;
    private final List<Venta> ventas;
    private final IPersistibleArchivo<Vehiculo> persistidor;
    private final IPersistibleArchivo<Cliente> persistidorClientes;
    private final IPersistibleArchivo<Venta> persistidorVentas;

    /**
     * Indica si la ultima carga desde archivos fallo. Mientras este activo, el guardado
     * se bloquea para no sobrescribir datos persistidos que no pudieron leerse.
     */
    private boolean cargaFallida;

    /**
     * Construye el gestor inyectando el persistidor de vehiculos y derivando los
     * persistidores de clientes y ventas a partir del directorio de datos del inventario.
     *
     * @param nombreConcesionaria razon social o nombre comercial de la concesionaria
     * @param persistidor         implementacion de {@link IPersistibleArchivo} para el inventario
     */
    public GestorConcesionaria(String nombreConcesionaria, IPersistibleArchivo<Vehiculo> persistidor) {
        this(
                nombreConcesionaria,
                persistidor,
                new ArchivoClientesPersistidor(rutaHermana(persistidor, "clientes.csv")),
                new ArchivoVentasPersistidor(rutaHermana(persistidor, "ventas.csv"))
        );
    }

    /**
     * Construye el gestor inyectando los tres componentes de persistencia en archivo.
     *
     * @param nombreConcesionaria razon social o nombre comercial de la concesionaria
     * @param persistidor         persistencia del inventario de vehiculos
     * @param persistidorClientes persistencia de clientes
     * @param persistidorVentas   persistencia del historial de ventas
     */
    public GestorConcesionaria(String nombreConcesionaria,
                               IPersistibleArchivo<Vehiculo> persistidor,
                               IPersistibleArchivo<Cliente> persistidorClientes,
                               IPersistibleArchivo<Venta> persistidorVentas) {
        this.nombreConcesionaria = (nombreConcesionaria == null || nombreConcesionaria.trim().isEmpty())
                ? "Concesionaria Multimarcas UTN"
                : nombreConcesionaria.trim();
        this.inventario = new ArrayList<>();
        this.clientes = new ArrayList<>();
        this.ventas = new ArrayList<>();
        this.persistidor = persistidor;
        this.persistidorClientes = persistidorClientes;
        this.persistidorVentas = persistidorVentas;
    }

    /**
     * Deriva la ruta de un archivo hermano (clientes o ventas) dentro del mismo
     * directorio de datos que el archivo de inventario.
     *
     * @param persistidor    persistidor del inventario
     * @param nombreArchivo  nombre del archivo a construir
     * @return ruta del archivo hermano
     */
    private static String rutaHermana(IPersistibleArchivo<Vehiculo> persistidor, String nombreArchivo) {
        String ruta = (persistidor == null || persistidor.getRutaArchivo() == null)
                ? "datos/vehiculos.csv"
                : persistidor.getRutaArchivo().trim();
        File archivo = new File(ruta);
        File padre = archivo.getParentFile();
        return (padre == null ? "datos" : padre.getPath()) + File.separator + nombreArchivo;
    }

    /**
     * Obtiene el nombre comercial de la concesionaria.
     *
     * @return nombre de la concesionaria
     */
    public String getNombreConcesionaria() {
        return nombreConcesionaria;
    }

    /**
     * Registra un vehiculo en la coleccion validando que no sea nulo ni este duplicado.
     *
     * @param vehiculo instancia polimorfica de {@link Vehiculo}
     * @throws DatosVehiculoInvalidosException si el vehiculo es nulo
     * @throws VehiculoDuplicadoException      si ya existe un vehiculo con el mismo codigo
     */
    @Override
    public void registrarVehiculo(Vehiculo vehiculo)
            throws DatosVehiculoInvalidosException, VehiculoDuplicadoException {
        if (vehiculo == null) {
            throw new DatosVehiculoInvalidosException("No se puede registrar un vehiculo nulo.");
        }
        // Remark: contains() invoca internamente el metodo equals() sobreescrito en Vehiculo
        if (inventario.contains(vehiculo)) {
            throw new VehiculoDuplicadoException(vehiculo.getCodigo());
        }
        // Remark: el codigo de una unidad vendida queda reservado en el historial; reutilizarlo
        // haria indistinguibles dos ventas historicas sobre el mismo codigo.
        for (Venta venta : ventas) {
            if (venta.getCodigoVehiculo().equalsIgnoreCase(vehiculo.getCodigo())) {
                throw new VehiculoDuplicadoException(vehiculo.getCodigo(),
                        "la unidad ya fue vendida y su codigo queda reservado en el historial de ventas.");
            }
        }
        inventario.add(vehiculo);
        Collections.sort(inventario);
    }

    /**
     * Busca un vehiculo por su codigo identificatorio.
     *
     * @param codigo codigo interno o patente a localizar
     * @return instancia de {@link Vehiculo} encontrada
     * @throws VehiculoNoEncontradoException si no existe ningun vehiculo con ese codigo
     */
    @Override
    public Vehiculo buscarPorCodigo(String codigo) throws VehiculoNoEncontradoException {
        if (codigo != null) {
            String buscado = codigo.trim();
            for (Vehiculo v : inventario) {
                if (v.getCodigo().equalsIgnoreCase(buscado)) {
                    return v;
                }
            }
        }
        throw new VehiculoNoEncontradoException(codigo);
    }

    /**
     * Elimina un vehiculo de la coleccion a partir de su codigo identificatorio.
     *
     * @param codigo codigo del vehiculo a eliminar
     * @return el {@link Vehiculo} que fue eliminado
     * @throws VehiculoNoEncontradoException si el codigo no existe en la coleccion
     */
    @Override
    public Vehiculo eliminarPorCodigo(String codigo) throws VehiculoNoEncontradoException {
        Vehiculo encontrado = buscarPorCodigo(codigo);
        inventario.remove(encontrado);
        return encontrado;
    }

    /**
     * Devuelve una copia ordenada de la coleccion completa de vehiculos.
     *
     * @return lista ordenada de {@link Vehiculo}
     */
    @Override
    public List<Vehiculo> listarTodos() {
        List<Vehiculo> copia = new ArrayList<>(inventario);
        Collections.sort(copia);
        return copia;
    }

    /**
     * Filtra polimorficamente los vehiculos segun su condicion (Nuevo 0 Km o Usado).
     *
     * @param condicion constante {@link CondicionVehiculo}
     * @return lista de vehiculos que coinciden con la condicion
     */
    @Override
    public List<Vehiculo> filtrarPorCondicion(CondicionVehiculo condicion) {
        List<Vehiculo> filtrados = new ArrayList<>();
        if (condicion == null) {
            return filtrados;
        }
        for (Vehiculo v : inventario) {
            if (v.getCondicion() == condicion) {
                filtrados.add(v);
            }
        }
        return filtrados;
    }

    /**
     * Filtra polimorficamente los vehiculos correspondientes a una marca especifica.
     *
     * @param marca constante {@link Marca}
     * @return lista de vehiculos de esa marca
     */
    @Override
    public List<Vehiculo> filtrarPorMarca(Marca marca) {
        List<Vehiculo> filtrados = new ArrayList<>();
        if (marca == null) {
            return filtrados;
        }
        for (Vehiculo v : inventario) {
            if (v.getMarca() == marca) {
                filtrados.add(v);
            }
        }
        return filtrados;
    }

    /**
     * Registra un cliente en la coleccion validando que no sea nulo ni este duplicado por DNI.
     *
     * @param cliente instancia de {@link Cliente}
     * @throws DatosClienteInvalidosException si el cliente es nulo
     * @throws ClienteDuplicadoException      si ya existe un cliente con el mismo DNI
     */
    @Override
    public void registrarCliente(Cliente cliente)
            throws DatosClienteInvalidosException, ClienteDuplicadoException {
        if (cliente == null) {
            throw new DatosClienteInvalidosException("No se puede registrar un cliente nulo.");
        }
        // Remark: contains() invoca internamente el equals() sobreescrito en Cliente (compara por DNI)
        if (clientes.contains(cliente)) {
            throw new ClienteDuplicadoException(cliente.getDni());
        }
        clientes.add(cliente);
        Collections.sort(clientes);
    }

    /**
     * Busca un cliente por su DNI normalizado.
     *
     * @param dni documento nacional de identidad a localizar
     * @return cliente encontrado
     * @throws ClienteNoEncontradoException si no existe ningun cliente con ese DNI
     */
    @Override
    public Cliente buscarClientePorDni(String dni) throws ClienteNoEncontradoException {
        if (dni != null) {
            String buscado = dni.trim().replace(".", "").replace(" ", "").replace("-", "");
            for (Cliente cliente : clientes) {
                if (cliente.getDni().equals(buscado)) {
                    return cliente;
                }
            }
        }
        throw new ClienteNoEncontradoException(dni);
    }

    /**
     * Devuelve una copia ordenada de la coleccion completa de clientes.
     *
     * @return lista ordenada de {@link Cliente}
     */
    @Override
    public List<Cliente> listarClientes() {
        List<Cliente> copia = new ArrayList<>(clientes);
        Collections.sort(copia);
        return copia;
    }

    /**
     * Registra la venta de una unidad a un cliente, retira la unidad del inventario
     * activo y persiste el historial.
     * <p>Si la escritura en disco falla, la operacion se revierte en memoria para no
     * dejar el inventario y el historial desincronizados.</p>
     *
     * @param codigoVehiculo codigo de la unidad a vender
     * @param dniCliente     DNI del cliente comprador
     * @return la venta registrada
     * @throws VehiculoNoEncontradoException si la unidad no esta disponible
     * @throws ClienteNoEncontradoException  si el cliente no esta registrado
     * @throws VentaInvalidaException        si los datos de la operacion son invalidos
     * @throws PersistenciaArchivoException  si falla la escritura de los archivos
     */
    @Override
    public Venta registrarVenta(String codigoVehiculo, String dniCliente)
            throws VehiculoNoEncontradoException, ClienteNoEncontradoException,
                   VentaInvalidaException, PersistenciaArchivoException {
        Cliente cliente = buscarClientePorDni(dniCliente);
        Vehiculo vehiculo = buscarPorCodigo(codigoVehiculo);

        Venta venta = new Venta(
                siguienteIdVenta(),
                LocalDate.now(),
                cliente.getDni(),
                cliente.obtenerApellidoNombre(),
                vehiculo.getCodigo(),
                construirDescripcionVehiculo(vehiculo),
                vehiculo.getPrecio()
        );

        inventario.remove(vehiculo);
        ventas.add(venta);
        try {
            guardarEnArchivo();
        } catch (PersistenciaArchivoException ex) {
            // Remark: rollback defensivo; el stock y el historial vuelven al estado previo
            ventas.remove(venta);
            inventario.add(vehiculo);
            Collections.sort(inventario);
            throw ex;
        }
        return venta;
    }

    /**
     * Devuelve una copia ordenada del historial completo de ventas.
     *
     * @return lista ordenada de {@link Venta}
     */
    @Override
    public List<Venta> listarVentas() {
        List<Venta> copia = new ArrayList<>(ventas);
        Collections.sort(copia);
        return copia;
    }

    /**
     * Devuelve las ventas asociadas a un cliente registrado.
     *
     * @param dni documento del cliente
     * @return lista de ventas del cliente
     * @throws ClienteNoEncontradoException si el cliente no esta registrado
     */
    @Override
    public List<Venta> listarVentasDeCliente(String dni) throws ClienteNoEncontradoException {
        Cliente cliente = buscarClientePorDni(dni);
        List<Venta> resultado = new ArrayList<>();
        for (Venta venta : ventas) {
            if (venta.getDniCliente().equals(cliente.getDni())) {
                resultado.add(venta);
            }
        }
        Collections.sort(resultado);
        return resultado;
    }

    /**
     * Construye el identificador correlativo de la proxima venta ({@code VTA-0001}).
     *
     * @return identificador unico de venta
     */
    private String siguienteIdVenta() {
        int maximo = 0;
        for (Venta venta : ventas) {
            String id = venta.getIdVenta();
            if (id != null && id.startsWith("VTA-")) {
                try {
                    maximo = Math.max(maximo, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ex) {
                    // Remark: identificadores no correlativos se ignoran al calcular el siguiente
                    maximo = maximo;
                }
            }
        }
        return String.format(Locale.US, "VTA-%04d", Integer.valueOf(maximo + 1));
    }

    /**
     * Construye una descripcion historica y legible de la unidad vendida.
     *
     * @param vehiculo unidad vendida
     * @return descripcion compacta apta para el archivo de ventas
     */
    private String construirDescripcionVehiculo(Vehiculo vehiculo) {
        return vehiculo.obtenerTipoVehiculo()
                + " " + vehiculo.getMarca().getNombreMostrar()
                + " " + vehiculo.getModelo()
                + " " + vehiculo.getAnio()
                + " " + vehiculo.getColor().getDescripcion();
    }

    /**
     * Filtra los vehiculos segun su categoria concreta (Automovil, Camioneta o Motocicleta).
     *
     * @param tipoVehiculo nombre de la categoria a filtrar
     * @return lista de vehiculos de esa categoria
     */
    public List<Vehiculo> filtrarPorTipoVehiculo(String tipoVehiculo) {
        List<Vehiculo> filtrados = new ArrayList<>();
        if (tipoVehiculo == null) {
            return filtrados;
        }
        for (Vehiculo v : inventario) {
            if (v.obtenerTipoVehiculo().equalsIgnoreCase(tipoVehiculo.trim())) {
                filtrados.add(v);
            }
        }
        return filtrados;
    }

    /**
     * Genera el informe ejecutivo disenado especificamente para los directivos de la concesionaria.
     * <p>Destaca para cada unidad:</p>
     * <ul>
     *   <li>Marca</li>
     *   <li>Modelo</li>
     *   <li>Anio</li>
     *   <li>Color</li>
     *   <li>Carroceria (o tipo de Motocicleta)</li>
     * </ul>
     * <p>Ademas incluye un resumen estadistico de unidades nuevas (0 Km) y usadas por categoria.</p>
     *
     * @return informe completo listo para mostrarse en consola o exportarse a un archivo
     */
    @Override
    public String generarInformeDirectivos() {
        StringBuilder sb = new StringBuilder();
        String lineaSeparadora = "================================================================================================================";

        sb.append(lineaSeparadora).append(System.lineSeparator());
        sb.append(" INFORME EJECUTIVO PARA DIRECTIVOS - ").append(nombreConcesionaria.toUpperCase(Locale.ROOT))
                .append(System.lineSeparator());
        sb.append(" Relevamiento de: Marca | Modelo | Anio | Color | Carroceria (o Tipo de Motocicleta) | Condicion (0 Km / Usado)")
                .append(System.lineSeparator());
        sb.append(lineaSeparadora).append(System.lineSeparator());

        if (inventario.isEmpty()) {
            sb.append(" [!] Actualmente no hay vehiculos registrados en el inventario.").append(System.lineSeparator());
            sb.append(lineaSeparadora).append(System.lineSeparator());
            return sb.toString();
        }

        sb.append(String.format(
                Locale.US,
                " %-8s | %-11s | %-12s | %-16s | %-4s | %-15s | %-23s | %-18s%n",
                "CODIGO", "CATEGORIA", "MARCA", "MODELO", "ANIO", "COLOR", "CARROCERIA / TIPO MOTO", "CONDICION (KM)"
        ));
        sb.append("----------------------------------------------------------------------------------------------------------------")
                .append(System.lineSeparator());

        // Remark: Contadores utilizando objetos Wrapper Integer
        Integer totalNuevos = Integer.valueOf(0);
        Integer totalUsados = Integer.valueOf(0);
        Integer cantAutos = Integer.valueOf(0);
        Integer cantCamionetas = Integer.valueOf(0);
        Integer cantMotos = Integer.valueOf(0);
        Double valorInventarioTotal = Double.valueOf(0.0);

        for (Vehiculo v : inventario) {
            String estadoKm = Boolean.TRUE.equals(v.getCondicion().getEsCeroKilometro())
                    ? "Nuevo (0 Km)"
                    : String.format(Locale.US, "Usado (%,d Km)", v.getKilometraje());

            sb.append(String.format(
                    Locale.US,
                    " %-8s | %-11s | %-12s | %-16s | %4d | %-15s | %-23s | %-18s%n",
                    v.getCodigo(),
                    v.obtenerTipoVehiculo(),
                    v.getMarca().getNombreMostrar(),
                    v.getModelo(),
                    v.getAnio(),
                    v.getColor().getDescripcion(),
                    v.obtenerDetalleCarroceriaOTipo(),
                    estadoKm
            ));

            if (Boolean.TRUE.equals(v.getCondicion().getEsCeroKilometro())) {
                totalNuevos = Integer.valueOf(totalNuevos.intValue() + 1);
            } else {
                totalUsados = Integer.valueOf(totalUsados.intValue() + 1);
            }

            if (v instanceof Automovil) {
                cantAutos = Integer.valueOf(cantAutos.intValue() + 1);
            } else if (v instanceof Camioneta) {
                cantCamionetas = Integer.valueOf(cantCamionetas.intValue() + 1);
            } else if (v instanceof Motocicleta) {
                cantMotos = Integer.valueOf(cantMotos.intValue() + 1);
            }

            valorInventarioTotal = Double.valueOf(valorInventarioTotal.doubleValue() + v.getPrecio().doubleValue());
        }

        sb.append(lineaSeparadora).append(System.lineSeparator());
        sb.append(String.format(
                Locale.US,
                " RESUMEN GERENCIAL: Total Unidades: %d (Nuevos 0 Km: %d | Usados: %d)%n",
                Integer.valueOf(inventario.size()), totalNuevos, totalUsados
        ));
        sb.append(String.format(
                Locale.US,
                " DISTRIBUCION POR TIPO: Automoviles: %d | Camionetas: %d | Motocicletas: %d | Valor Total: USD %,.2f%n",
                cantAutos, cantCamionetas, cantMotos, valorInventarioTotal
        ));
        sb.append(lineaSeparadora).append(System.lineSeparator());

        return sb.toString();
    }

    /**
     * Guarda las colecciones completas de ventas, vehiculos y clientes en sus archivos.
     * <p>
     * El historial de ventas se escribe primero: si una escritura posterior falla, la
     * operacion queda registrada y solo resta volver a guardar, nunca se pierde una
     * unidad del inventario sin su venta asociada.
     * </p>
     *
     * @throws PersistenciaArchivoException si la ultima carga fallo o si ocurre un error de escritura
     */
    @Override
    public void guardarEnArchivo() throws PersistenciaArchivoException {
        if (cargaFallida) {
            throw new PersistenciaArchivoException(
                    "Guardado bloqueado para proteger los archivos de datos: la ultima carga fallo. "
                            + "Corrija o restaure el archivo informado y recargue con la opcion 9.");
        }
        persistidorVentas.guardarTodos(ventas);
        persistidor.guardarTodos(inventario);
        persistidorClientes.guardarTodos(clientes);
    }

    /**
     * Carga vehiculos, clientes y ventas desde sus archivos, reemplazando las colecciones
     * en memoria solo cuando los tres archivos se leyeron y validaron por completo.
     * <p>
     * Si la carga falla, el estado en memoria queda intacto y el guardado se bloquea
     * hasta que una carga posterior sea exitosa.
     * </p>
     *
     * @throws PersistenciaArchivoException si ocurre un error de lectura, formato o duplicados
     */
    @Override
    public void cargarDesdeArchivo() throws PersistenciaArchivoException {
        try {
            List<Vehiculo> vehiculosCargados = persistidor.cargarTodos();
            List<Cliente> clientesCargados = persistidorClientes.cargarTodos();
            List<Venta> ventasCargadas = persistidorVentas.cargarTodos();
            validarSinDuplicados(vehiculosCargados, clientesCargados, ventasCargadas);

            inventario.clear();
            inventario.addAll(vehiculosCargados);
            Collections.sort(inventario);

            clientes.clear();
            clientes.addAll(clientesCargados);
            Collections.sort(clientes);

            ventas.clear();
            ventas.addAll(ventasCargadas);
            Collections.sort(ventas);

            cargaFallida = false;
        } catch (PersistenciaArchivoException ex) {
            cargaFallida = true;
            throw ex;
        }
    }

    /**
     * Verifica que los registros leidos no repitan codigos de vehiculo, DNI ni identificadores
     * de venta, para no descartar datos en silencio ni perderlos en el siguiente guardado.
     *
     * @param vehiculos vehiculos leidos del archivo
     * @param clientes  clientes leidos del archivo
     * @param ventas    ventas leidas del archivo
     * @throws PersistenciaArchivoException si se detecta un registro duplicado
     */
    private void validarSinDuplicados(List<Vehiculo> vehiculos, List<Cliente> clientes, List<Venta> ventas)
            throws PersistenciaArchivoException {
        Set<String> codigos = new HashSet<>();
        for (Vehiculo vehiculo : vehiculos) {
            if (!codigos.add(vehiculo.getCodigo().toUpperCase(Locale.ROOT))) {
                throw new PersistenciaArchivoException(
                        "El archivo de vehiculos contiene el codigo duplicado '" + vehiculo.getCodigo()
                                + "'. Corrija el archivo antes de continuar.");
            }
        }
        Set<String> dnis = new HashSet<>();
        for (Cliente cliente : clientes) {
            if (!dnis.add(cliente.getDni())) {
                throw new PersistenciaArchivoException(
                        "El archivo de clientes contiene el DNI duplicado '" + cliente.getDni()
                                + "'. Corrija el archivo antes de continuar.");
            }
        }
        Set<String> ids = new HashSet<>();
        for (Venta venta : ventas) {
            if (!ids.add(venta.getIdVenta().toUpperCase(Locale.ROOT))) {
                throw new PersistenciaArchivoException(
                        "El archivo de ventas contiene el identificador duplicado '" + venta.getIdVenta()
                                + "'. Corrija el archivo antes de continuar.");
            }
        }
    }

    /**
     * Exporta el informe ejecutivo de los directivos a un archivo de texto plano.
     *
     * @param rutaDestino ruta del archivo de texto donde se guardara el informe
     * @throws PersistenciaArchivoException si falla la escritura del archivo
     */
    public void exportarInformeDirectivos(String rutaDestino) throws PersistenciaArchivoException {
        String informe = generarInformeDirectivos();
        persistidor.exportarTexto(rutaDestino, informe);
    }

    /**
     * Inicializa el inventario cargando desde el archivo si existe; en caso contrario,
     * genera un lote inicial de vehiculos de ejemplo (Automoviles, Camionetas y Motocicletas,
     * tanto Nuevos 0 Km como Usados) y los persiste en el archivo.
     *
     * @return {@code Boolean.TRUE} si se crearon datos semilla iniciales;
     *         {@code Boolean.FALSE} si se cargaron desde un archivo ya existente
     * @throws PersistenciaArchivoException   si ocurre un fallo de archivo
     * @throws DatosVehiculoInvalidosException si los datos iniciales fueran invalidos
     * @throws VehiculoDuplicadoException      si existieran codigos duplicados en el lote inicial
     * @throws DatosClienteInvalidosException  si los clientes de demostracion fueran invalidos
     * @throws ClienteDuplicadoException       si hubiera clientes repetidos en el lote inicial
     */
    public Boolean inicializarInventarioConDatosDePruebaSiNoExisteArchivo()
            throws PersistenciaArchivoException, DatosVehiculoInvalidosException, VehiculoDuplicadoException,
                   DatosClienteInvalidosException, ClienteDuplicadoException {
        File archivo = new File(persistidor.getRutaArchivo());
        if (archivo.exists() && archivo.length() > 0) {
            cargarDesdeArchivo();
            asegurarClientesDeDemostracion();
            return Boolean.FALSE;
        }

        cargarLoteDemostracion();
        cargarClientesDemostracion();
        guardarEnArchivo();
        return Boolean.TRUE;
    }

    /**
     * Comprueba si existe el archivo de clientes; cuando no existe o esta vacio,
     * carga y persiste un lote de clientes de demostracion para probar el flujo de ventas.
     *
     * @throws PersistenciaArchivoException   si falla la escritura del archivo de clientes
     * @throws DatosClienteInvalidosException si algun dato de ejemplo es invalido
     * @throws ClienteDuplicadoException      si el DNI ya estuviera en memoria
     */
    private void asegurarClientesDeDemostracion()
            throws PersistenciaArchivoException, DatosClienteInvalidosException, ClienteDuplicadoException {
        File archivoClientes = new File(persistidorClientes.getRutaArchivo());
        if (archivoClientes.exists() && archivoClientes.length() > 0) {
            return;
        }
        if (!clientes.isEmpty()) {
            return;
        }
        cargarClientesDemostracion();
        persistidorClientes.guardarTodos(clientes);
    }

    /**
     * Carga un conjunto representativo de Automoviles, Camionetas y Motocicletas
     * (nuevos 0 Km y usados) para facilitar la prueba inmediata del sistema.
     *
     * @throws DatosVehiculoInvalidosException si algun dato de ejemplo es invalido
     * @throws VehiculoDuplicadoException      si el codigo ya estuviera en memoria
     */
    public void cargarLoteDemostracion()
            throws DatosVehiculoInvalidosException, VehiculoDuplicadoException {
        if (!inventario.isEmpty()) {
            return;
        }

        registrarVehiculo(new Automovil(
                "AUT-101",
                Marca.TOYOTA,
                "Corolla SEG",
                Integer.valueOf(2024),
                Color.BLANCO,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(29500.00),
                TipoCarroceria.SEDAN,
                Integer.valueOf(4),
                Boolean.TRUE
        ));

        registrarVehiculo(new Automovil(
                "AUT-102",
                Marca.VOLKSWAGEN,
                "Golf GTI",
                Integer.valueOf(2021),
                Color.AZUL,
                CondicionVehiculo.USADO,
                Integer.valueOf(38500),
                Double.valueOf(26800.00),
                TipoCarroceria.HATCHBACK,
                Integer.valueOf(5),
                Boolean.TRUE
        ));

        registrarVehiculo(new Camioneta(
                "CAM-201",
                Marca.FORD,
                "Ranger Limited",
                Integer.valueOf(2024),
                Color.GRIS,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(48900.00),
                TipoCarroceria.DOBLE_CABINA,
                Double.valueOf(1050.00),
                Boolean.TRUE
        ));

        registrarVehiculo(new Camioneta(
                "CAM-202",
                Marca.RENAULT,
                "Kangoo Express",
                Integer.valueOf(2019),
                Color.BLANCO,
                CondicionVehiculo.USADO,
                Integer.valueOf(74200),
                Double.valueOf(16400.00),
                TipoCarroceria.FURGON,
                Double.valueOf(750.00),
                Boolean.FALSE
        ));

        registrarVehiculo(new Motocicleta(
                "MOT-301",
                Marca.HONDA,
                "XR 250 Tornado",
                Integer.valueOf(2024),
                Color.ROJO,
                CondicionVehiculo.NUEVO,
                Integer.valueOf(0),
                Double.valueOf(6100.00),
                TipoMotocicleta.ENDURO,
                Integer.valueOf(249)
        ));

        registrarVehiculo(new Motocicleta(
                "MOT-302",
                Marca.YAMAHA,
                "MT-07",
                Integer.valueOf(2022),
                Color.NEGRO,
                CondicionVehiculo.USADO,
                Integer.valueOf(11400),
                Double.valueOf(10800.00),
                TipoMotocicleta.NAKED,
                Integer.valueOf(689)
        ));
    }

    /**
     * Carga un conjunto representativo de clientes para facilitar la prueba inmediata
     * del flujo de ventas.
     *
     * @throws DatosClienteInvalidosException si algun dato de ejemplo es invalido
     * @throws ClienteDuplicadoException      si el DNI ya estuviera en memoria
     */
    public void cargarClientesDemostracion()
            throws DatosClienteInvalidosException, ClienteDuplicadoException {
        if (!clientes.isEmpty()) {
            return;
        }

        registrarCliente(new Cliente(
                "30111222",
                "Ana",
                "Gomez",
                "11 4567-8900",
                "ana.gomez@correo.com",
                "Av. Siempre Viva 742"
        ));

        registrarCliente(new Cliente(
                "27888999",
                "Bruno",
                "Diaz",
                "11 4321-0987",
                "bruno.diaz@correo.com",
                "Calle Falsa 123"
        ));
    }

    /**
     * Devuelve la ruta del archivo principal de persistencia.
     *
     * @return ruta del archivo CSV
     */
    public String getRutaArchivoPersistencia() {
        return persistidor.getRutaArchivo();
    }

    /**
     * Devuelve la ruta del archivo de clientes.
     *
     * @return ruta del archivo CSV de clientes
     */
    public String getRutaArchivoClientes() {
        return persistidorClientes.getRutaArchivo();
    }

    /**
     * Devuelve la ruta del archivo de ventas.
     *
     * @return ruta del archivo CSV de ventas
     */
    public String getRutaArchivoVentas() {
        return persistidorVentas.getRutaArchivo();
    }
}
