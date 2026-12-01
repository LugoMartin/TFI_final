package diseno.excepciones;

import diseno.entidades.Vehiculo;

/**
 * Excepcion propia lanzada al intentar registrar un vehiculo cuyo codigo interno
 * o patente ya existe dentro de la coleccion de la concesionaria.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class VehiculoDuplicadoException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Construye la excepcion para un codigo duplicado.
     *
     * @param codigoIdentificatorio codigo o dominio que ya se encuentra registrado
     */
    public VehiculoDuplicadoException(String codigoIdentificatorio) {
        super("Ya existe un vehiculo registrado con el codigo: " + codigoIdentificatorio);
    }

    /**
     * Construye la excepcion indicando el motivo por el cual el codigo no puede reutilizarse.
     *
     * @param codigoIdentificatorio codigo o dominio que ya se encuentra registrado
     * @param motivo                detalle del conflicto (por ejemplo, que la unidad ya fue vendida)
     */
    public VehiculoDuplicadoException(String codigoIdentificatorio, String motivo) {
        super("No se puede registrar el codigo '" + codigoIdentificatorio + "': " + motivo);
    }
}
