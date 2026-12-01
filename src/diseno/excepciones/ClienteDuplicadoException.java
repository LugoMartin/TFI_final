package diseno.excepciones;

import diseno.entidades.Cliente;

/**
 * Excepcion propia lanzada cuando se intenta registrar un cliente cuyo DNI
 * ya existe en la coleccion activa.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class ClienteDuplicadoException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Construye la excepcion indicando el DNI duplicado.
     *
     * @param dni documento ya registrado
     */
    public ClienteDuplicadoException(String dni) {
        super("Ya existe un cliente registrado con el DNI: " + dni);
    }
}
