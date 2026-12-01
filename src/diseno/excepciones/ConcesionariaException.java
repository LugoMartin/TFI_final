package diseno.excepciones;


/**
 * Excepcion base propia del dominio de la Concesionaria Multimarcas.
 * <p>
 * Todas las excepciones de negocio y persistencia del sistema heredan de esta clase,
 * permitiendo un tratamiento jerarquico y polimorfico de los errores.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class ConcesionariaException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Crea una excepcion con un mensaje descriptivo.
     *
     * @param mensaje detalle del error ocurrido
     */
    public ConcesionariaException(String mensaje) {
        super(mensaje);
    }

    /**
     * Crea una excepcion encadenando la causa original.
     *
     * @param mensaje detalle del error ocurrido
     * @param causa   excepcion original que disparo el problema
     */
    public ConcesionariaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
