package diseno.excepciones;

import diseno.entidades.Vehiculo;

/**
 * Excepcion propia lanzada cuando se solicita buscar, modificar o eliminar
 * un vehiculo que no se encuentra en la coleccion activa.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class VehiculoNoEncontradoException extends ConcesionariaException {

    private static final long serialVersionUID = 1L;

    /**
     * Construye la excepcion indicando el criterio o codigo no hallado.
     *
     * @param codigoIdentificatorio identificador buscado sin exito
     */
    public VehiculoNoEncontradoException(String codigoIdentificatorio) {
        super("No se encontro ningun vehiculo con el codigo: " + codigoIdentificatorio);
    }
}
