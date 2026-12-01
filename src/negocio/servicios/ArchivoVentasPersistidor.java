package negocio.servicios;

import diseno.entidades.Venta;
import diseno.excepciones.PersistenciaArchivoException;
import diseno.excepciones.VentaInvalidaException;
import diseno.interfaces.IPersistibleArchivo;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementacion concreta del contrato {@link IPersistibleArchivo} para almacenar
 * y recuperar el historial de ventas en un archivo de texto estructurado (CSV),
 * sin recurrir a motores de bases de datos.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class ArchivoVentasPersistidor implements IPersistibleArchivo<Venta> {

    /** Encabezado informativo del archivo CSV de ventas. */
    private static final String ENCABEZADO_CSV =
            "# ID_VENTA;FECHA;DNI_CLIENTE;NOMBRE_CLIENTE;CODIGO_VEHICULO;DESCRIPCION_VEHICULO;PRECIO_VENTA";

    private final String rutaArchivo;

    /**
     * Construye un persistidor de ventas vinculado a la ruta indicada.
     *
     * @param rutaArchivo ruta relativa o absoluta del archivo CSV de ventas
     */
    public ArchivoVentasPersistidor(String rutaArchivo) {
        this.rutaArchivo = (rutaArchivo == null || rutaArchivo.trim().isEmpty())
                ? "datos/ventas.csv"
                : rutaArchivo.trim();
    }

    @Override
    public String getRutaArchivo() {
        return rutaArchivo;
    }

    /**
     * Guarda la totalidad del historial de ventas en el archivo CSV.
     *
     * @param elementos coleccion de {@link Venta} a persistir
     * @throws PersistenciaArchivoException si ocurre un error de E/S durante la escritura
     */
    @Override
    public void guardarTodos(List<Venta> elementos) throws PersistenciaArchivoException {
        if (elementos == null) {
            throw new PersistenciaArchivoException("La coleccion de ventas a guardar no puede ser nula.");
        }

        File archivo = new File(rutaArchivo);
        asegurarDirectorioPadre(archivo);
        File temporal = new File(archivo.getPath() + ".tmp");

        // Remark: se escribe en un archivo temporal y luego se reemplaza de forma atomica,
        // de modo que un fallo de escritura nunca trunca el archivo de datos anterior.
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(temporal, false), StandardCharsets.UTF_8))) {
            writer.write(ENCABEZADO_CSV);
            writer.newLine();

            for (Venta venta : elementos) {
                writer.write(venta.aRegistroArchivo());
                writer.newLine();
            }
        } catch (IOException ex) {
            temporal.delete();
            throw new PersistenciaArchivoException(
                    "Error al escribir el archivo de ventas '" + rutaArchivo + "': " + ex.getMessage(), ex);
        }
        reemplazarArchivo(temporal, archivo, "ventas");
    }

    /**
     * Lee y reconstruye el historial de ventas desde el archivo CSV.
     *
     * @return lista de ventas validadas
     * @throws PersistenciaArchivoException si el archivo presenta errores de lectura o lineas corruptas
     */
    @Override
    public List<Venta> cargarTodos() throws PersistenciaArchivoException {
        File archivo = new File(rutaArchivo);
        List<Venta> resultado = new ArrayList<>();

        if (!archivo.exists()) {
            return resultado;
        }

        int numeroLinea = 0;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                numeroLinea++;
                String limpia = linea.trim();
                if (limpia.isEmpty() || limpia.startsWith("#")) {
                    continue;
                }
                try {
                    resultado.add(Venta.desdeRegistroArchivo(limpia));
                } catch (VentaInvalidaException ex) {
                    throw new PersistenciaArchivoException(
                            "Datos de venta corruptos en la linea " + numeroLinea + " del archivo: "
                                    + ex.getMessage(), ex);
                }
            }
        } catch (IOException ex) {
            throw new PersistenciaArchivoException(
                    "Error al leer el archivo de ventas '" + rutaArchivo + "': " + ex.getMessage(), ex);
        }

        return resultado;
    }

    /**
     * Exporta un informe textual hacia la ruta indicada.
     *
     * @param rutaDestino ruta del archivo de salida
     * @param contenido   texto completo a escribir
     * @throws PersistenciaArchivoException si ocurre un fallo de escritura
     */
    @Override
    public void exportarTexto(String rutaDestino, String contenido) throws PersistenciaArchivoException {
        if (rutaDestino == null || rutaDestino.trim().isEmpty()) {
            throw new PersistenciaArchivoException("La ruta de destino del informe no puede estar vacia.");
        }
        File destino = new File(rutaDestino.trim());
        asegurarDirectorioPadre(destino);

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(destino, false), StandardCharsets.UTF_8))) {
            writer.write(contenido == null ? "" : contenido);
        } catch (IOException ex) {
            throw new PersistenciaArchivoException(
                    "No se pudo exportar el informe en '" + rutaDestino + "': " + ex.getMessage(), ex);
        }
    }

    /**
     * Reemplaza el archivo definitivo con el temporal de forma atomica, con respaldo
     * para sistemas de archivos que no soportan movimiento atomico.
     *
     * @param origen  archivo temporal ya escrito
     * @param destino archivo definitivo a reemplazar
     * @param etiqueta nombre del conjunto de datos para el mensaje de error
     * @throws PersistenciaArchivoException si no es posible reemplazar el archivo
     */
    private void reemplazarArchivo(File origen, File destino, String etiqueta) throws PersistenciaArchivoException {
        try {
            try {
                Files.move(origen.toPath(), destino.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(origen.toPath(), destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            origen.delete();
            throw new PersistenciaArchivoException(
                    "No se pudo reemplazar el archivo de " + etiqueta + " '" + destino.getPath() + "': "
                            + ex.getMessage(), ex);
        }
    }

    /**
     * Verifica y crea el directorio contenedor del archivo si aun no existe.
     *
     * @param archivo archivo cuyo directorio padre se desea asegurar
     * @throws PersistenciaArchivoException si no es posible crear el directorio
     */
    private void asegurarDirectorioPadre(File archivo) throws PersistenciaArchivoException {
        File directorioPadre = archivo.getParentFile();
        if (directorioPadre != null && !directorioPadre.exists()) {
            if (!directorioPadre.mkdirs() && !directorioPadre.exists()) {
                throw new PersistenciaArchivoException(
                        "No se pudo crear el directorio de datos: " + directorioPadre.getAbsolutePath());
            }
        }
    }
}
