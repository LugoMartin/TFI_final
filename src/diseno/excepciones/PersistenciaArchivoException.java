package diseno.excepciones;


/**
 * Excepcion propia dedicada a encapsular errores de lectura, escritura o formato
 * durante la persistencia en archivos (sin bases de datos).
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class PersistenciaArchivoException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Construye la excepcion con mensaje descriptivo del fallo de E/S.
     *
     * @param mensaje detalle del problema con el archivo
     */
    public PersistenciaArchivoException(String mensaje) {
        super(mensaje);
    }

    /**
     * Construye la excepcion adjuntando la causa original de E/S o parseo.
     *
     * @param mensaje detalle del problema con el archivo
     * @param causa   excepcion original (por ejemplo, {@link java.io.IOException})
     */
    public PersistenciaArchivoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
