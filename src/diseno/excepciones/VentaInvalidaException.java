package diseno.excepciones;

import diseno.entidades.Venta;

/**
 * Excepcion propia lanzada cuando los datos de una venta no permiten construir
 * una operacion comercial valida (identificador, fecha, comprador, unidad o precio).
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class VentaInvalidaException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Crea la excepcion con el detalle del dato invalido.
     *
     * @param mensaje descripcion del problema detectado
     */
    public VentaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
