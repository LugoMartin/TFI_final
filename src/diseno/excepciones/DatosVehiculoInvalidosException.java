package diseno.excepciones;

import diseno.entidades.Vehiculo;

/**
 * Excepcion propia lanzada cuando los datos ingresados o asignados a un vehiculo
 * violan las reglas de validacion del dominio (por ejemplo: un vehiculo Nuevo 0 Km
 * con kilometraje mayor a cero, un vehiculo Usado con 0 Km, o un anio fuera de rango).
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class DatosVehiculoInvalidosException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Construye la excepcion indicando la regla de validacion incumplida.
     *
     * @param mensaje explicacion del error de validacion
     */
    public DatosVehiculoInvalidosException(String mensaje) {
        super(mensaje);
    }

    /**
     * Construye la excepcion con mensaje y causa subyacente.
     *
     * @param mensaje explicacion del error de validacion
     * @param causa   excepcion origen
     */
    public DatosVehiculoInvalidosException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
