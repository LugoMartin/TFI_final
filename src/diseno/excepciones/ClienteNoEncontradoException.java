package diseno.excepciones;

import diseno.entidades.Cliente;

/**
 * Excepcion propia lanzada cuando se solicita un cliente que no se encuentra
 * registrado en la coleccion activa.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class ClienteNoEncontradoException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Construye la excepcion indicando el DNI no hallado.
     *
     * @param dni documento buscado sin exito
     */
    public ClienteNoEncontradoException(String dni) {
        super("No se encontro ningun cliente con el DNI: " + dni);
    }
}
