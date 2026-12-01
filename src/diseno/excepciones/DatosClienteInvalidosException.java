package diseno.excepciones;

import diseno.entidades.Cliente;

/**
 * Excepcion propia lanzada cuando los datos de un cliente incumplen las
 * invariantes del dominio (DNI, nombre, telefono, email o direccion invalidos).
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class DatosClienteInvalidosException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Crea la excepcion con el detalle del dato rechazado.
     *
     * @param mensaje descripcion del dato invalido
     */
    public DatosClienteInvalidosException(String mensaje) {
        super(mensaje);
    }
}
