package diseno.interfaces;

import diseno.excepciones.PersistenciaArchivoException;
import java.util.List;

/**
 * Interfaz generica que define el contrato de persistencia en archivos planos
 * (sin utilizacion de motores de bases de datos).
 *
 * @param <T> tipo de entidad a persistir y recuperar
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public interface IPersistibleArchivo<T> {

    /**
     * Guarda la coleccion completa de elementos en el archivo configurado.
     *
     * @param elementos coleccion de objetos a almacenar
     * @throws PersistenciaArchivoException si ocurre un error de escritura
     */
    void guardarTodos(List<T> elementos) throws PersistenciaArchivoException;

    /**
     * Recupera la coleccion de elementos almacenados desde el archivo configurado.
     *
     * @return lista de entidades reconstruidas desde el archivo
     * @throws PersistenciaArchivoException si ocurre un error de lectura o formato corrupto
     */
    List<T> cargarTodos() throws PersistenciaArchivoException;

    /**
     * Exporta un informe textual formateado hacia una ruta de archivo especifica.
     *
     * @param rutaDestino ruta del archivo de texto donde se escribira el reporte
     * @param contenido   contenido textual completo del informe
     * @throws PersistenciaArchivoException si falla la escritura del reporte
     */
    void exportarTexto(String rutaDestino, String contenido) throws PersistenciaArchivoException;

    /**
     * Obtiene la ruta del archivo principal de persistencia.
     *
     * @return ruta del archivo de datos
     */
    String getRutaArchivo();
}
