package diseno.interfaces;

import diseno.entidades.Cliente;
import diseno.entidades.Vehiculo;
import diseno.entidades.Venta;
import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.enums.Marca;
import diseno.excepciones.ClienteDuplicadoException;
import diseno.excepciones.ClienteNoEncontradoException;
import diseno.excepciones.DatosClienteInvalidosException;
import diseno.excepciones.DatosVehiculoInvalidosException;
import diseno.excepciones.PersistenciaArchivoException;
import diseno.excepciones.VehiculoDuplicadoException;
import diseno.excepciones.VehiculoNoEncontradoException;
import diseno.excepciones.VentaInvalidaException;
import java.util.List;

/**
 * Interfaz que transmite el comportamiento de negocio para la administracion
 * del inventario de vehiculos de la Concesionaria Multimarcas.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public interface IGestionConcesionaria {

    /**
     * Registra un nuevo vehiculo en la coleccion de la concesionaria.
     *
     * @param vehiculo instancia de subclase de {@link Vehiculo} a incorporar
     * @throws DatosVehiculoInvalidosException si el vehiculo es nulo o invalido
     * @throws VehiculoDuplicadoException      si ya existe otro vehiculo con igual codigo
     */
    void registrarVehiculo(Vehiculo vehiculo) throws DatosVehiculoInvalidosException, VehiculoDuplicadoException;

    /**
     * Busca un vehiculo por su codigo identificatorio unico.
     *
     * @param codigo codigo interno o patente a buscar
     * @return instancia de {@link Vehiculo} encontrada
     * @throws VehiculoNoEncontradoException si no existe en la coleccion
     */
    Vehiculo buscarPorCodigo(String codigo) throws VehiculoNoEncontradoException;

    /**
     * Elimina un vehiculo existente a partir de su codigo identificatorio.
     *
     * @param codigo codigo del vehiculo a dar de baja
     * @return vehiculo eliminado
     * @throws VehiculoNoEncontradoException si no se encuentra registrado
     */
    Vehiculo eliminarPorCodigo(String codigo) throws VehiculoNoEncontradoException;

    /**
     * Devuelve una lista inmodificable o copia ordenada de todos los vehiculos.
     *
     * @return lista completa de vehiculos
     */
    List<Vehiculo> listarTodos();

    /**
     * Filtra los vehiculos segun su condicion comercial (NUEVO 0 Km o USADO).
     *
     * @param condicion condicion buscada
     * @return lista de vehiculos que cumplen la condicion
     */
    List<Vehiculo> filtrarPorCondicion(CondicionVehiculo condicion);

    /**
     * Filtra los vehiculos correspondientes a una marca determinada.
     *
     * @param marca marca automotriz o de motocicletas a filtrar
     * @return lista de vehiculos de dicha marca
     */
    List<Vehiculo> filtrarPorMarca(Marca marca);

    /**
     * Registra un nuevo cliente en la coleccion de la concesionaria.
     *
     * @param cliente cliente a incorporar
     * @throws DatosClienteInvalidosException si el cliente es nulo o invalido
     * @throws ClienteDuplicadoException      si ya existe otro cliente con igual DNI
     */
    void registrarCliente(Cliente cliente) throws DatosClienteInvalidosException, ClienteDuplicadoException;

    /**
     * Busca un cliente por su DNI.
     *
     * @param dni documento nacional de identidad a buscar
     * @return cliente encontrado
     * @throws ClienteNoEncontradoException si no existe en la coleccion
     */
    Cliente buscarClientePorDni(String dni) throws ClienteNoEncontradoException;

    /**
     * Devuelve una copia ordenada de todos los clientes registrados.
     *
     * @return lista completa de clientes
     */
    List<Cliente> listarClientes();

    /**
     * Registra la venta de una unidad del inventario a un cliente: vincula ambos registros,
     * retira la unidad del stock activo y persiste el historial de la operacion.
     *
     * @param codigoVehiculo codigo de la unidad a vender
     * @param dniCliente     DNI del cliente comprador
     * @return la venta registrada
     * @throws VehiculoNoEncontradoException si la unidad no esta disponible en el inventario
     * @throws ClienteNoEncontradoException  si el cliente no esta registrado
     * @throws VentaInvalidaException        si los datos de la operacion son invalidos
     * @throws PersistenciaArchivoException  si falla la escritura de los archivos
     */
    Venta registrarVenta(String codigoVehiculo, String dniCliente)
            throws VehiculoNoEncontradoException, ClienteNoEncontradoException,
                   VentaInvalidaException, PersistenciaArchivoException;

    /**
     * Devuelve una copia ordenada del historial completo de ventas.
     *
     * @return lista de ventas registradas
     */
    List<Venta> listarVentas();

    /**
     * Devuelve las ventas asociadas a un cliente.
     *
     * @param dni documento del cliente
     * @return lista de ventas del cliente
     * @throws ClienteNoEncontradoException si el cliente no esta registrado
     */
    List<Venta> listarVentasDeCliente(String dni) throws ClienteNoEncontradoException;

    /**
     * Genera el informe gerencial destinado a los directivos con Marca, Modelo,
     * Anio, Color y Carroceria (o Tipo de Motocicleta).
     *
     * @return texto formateado del informe para directivos
     */
    String generarInformeDirectivos();

    /**
     * Persiste el inventario actual en el archivo de almacenamiento.
     *
     * @throws PersistenciaArchivoException si ocurre un error de entrada/salida
     */
    void guardarEnArchivo() throws PersistenciaArchivoException;

    /**
     * Carga el inventario desde el archivo de almacenamiento.
     *
     * @throws PersistenciaArchivoException si ocurre un error de lectura o parseo
     */
    void cargarDesdeArchivo() throws PersistenciaArchivoException;
}
