package negocio.servicios;

import diseno.entidades.Vehiculo;
import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.enums.Marca;
import diseno.enums.TipoCarroceria;
import diseno.enums.TipoMotocicleta;
import diseno.excepciones.DatosVehiculoInvalidosException;
import diseno.excepciones.PersistenciaArchivoException;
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
import negocio.vehiculos.Automovil;
import negocio.vehiculos.Camioneta;
import negocio.vehiculos.Motocicleta;

/**
 * Implementacion concreta del contrato {@link IPersistibleArchivo} en el paquete {@code negocio}
 * encargada de almacenar y recuperar la coleccion de vehiculos en un archivo de texto estructurado (CSV),
 * sin recurrir a motores de bases de datos.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class ArchivoVehiculosPersistidor implements IPersistibleArchivo<Vehiculo> {

    /** Encabezado informativo del archivo CSV de inventario. */
    private static final String ENCABEZADO_CSV =
            "# TIPO;CODIGO;MARCA;MODELO;ANIO;COLOR;CONDICION;KILOMETRAJE;PRECIO;CARROCERIA_O_TIPO;ATRIBUTO_EXTRA_1;ATRIBUTO_EXTRA_2";

    private final String rutaArchivo;

    /**
     * Construye un persistidor vinculado a la ruta de archivo indicada.
     *
     * @param rutaArchivo ruta relativa o absoluta del archivo CSV de inventario
     */
    public ArchivoVehiculosPersistidor(String rutaArchivo) {
        this.rutaArchivo = (rutaArchivo == null || rutaArchivo.trim().isEmpty())
                ? "datos/vehiculos.csv"
                : rutaArchivo.trim();
    }

    @Override
    public String getRutaArchivo() {
        return rutaArchivo;
    }

    /**
     * Guarda la totalidad de los vehiculos de la coleccion en el archivo CSV.
     * Crea automaticamente los directorios padres si no existen.
     *
     * @param elementos coleccion de {@link Vehiculo} a persistir
     * @throws PersistenciaArchivoException si ocurre un error de E/S durante la escritura
     */
    @Override
    public void guardarTodos(List<Vehiculo> elementos) throws PersistenciaArchivoException {
        if (elementos == null) {
            throw new PersistenciaArchivoException("La coleccion de vehiculos a guardar no puede ser nula.");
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

            for (Vehiculo vehiculo : elementos) {
                writer.write(vehiculo.aRegistroArchivo());
                writer.newLine();
            }
        } catch (IOException ex) {
            temporal.delete();
            throw new PersistenciaArchivoException(
                    "Error al escribir el archivo de vehiculos '" + rutaArchivo + "': " + ex.getMessage(), ex);
        }
        reemplazarArchivo(temporal, archivo, "vehiculos");
    }

    /**
     * Lee y reconstruye polimorficamente la coleccion de vehiculos desde el archivo CSV.
     *
     * @return lista de instancias de {@link Automovil}, {@link Camioneta} y {@link Motocicleta}
     * @throws PersistenciaArchivoException si el archivo presenta errores de lectura o lineas corruptas
     */
    @Override
    public List<Vehiculo> cargarTodos() throws PersistenciaArchivoException {
        File archivo = new File(rutaArchivo);
        List<Vehiculo> resultado = new ArrayList<>();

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
                Vehiculo vehiculo = parsearLinea(limpia, Integer.valueOf(numeroLinea));
                resultado.add(vehiculo);
            }
        } catch (IOException ex) {
            throw new PersistenciaArchivoException(
                    "Error al leer el archivo de vehiculos '" + rutaArchivo + "': " + ex.getMessage(), ex);
        }

        return resultado;
    }

    /**
     * Exporta un informe de texto plano (por ejemplo, el reporte gerencial para directivos)
     * en la ruta de archivo especificada.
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
     * Reconstruye la subclase concreta de {@link Vehiculo} a partir de una linea CSV,
     * aplicando Wrappers ({@link Integer}, {@link Double}, {@link Boolean}) y tipos enumerativos.
     *
     * @param linea       registro separado por punto y coma
     * @param numeroLinea numero de linea en el archivo (Wrapper {@link Integer})
     * @return instancia concreta de {@link Vehiculo}
     * @throws PersistenciaArchivoException si el formato o los valores son invalidos
     */
    private Vehiculo parsearLinea(String linea, Integer numeroLinea) throws PersistenciaArchivoException {
        String[] campos = linea.split(";");
        if (campos.length < 11) {
            throw new PersistenciaArchivoException(
                    "Formato invalido en la linea " + numeroLinea + ": cantidad de columnas insuficiente.");
        }

        try {
            String tipo = campos[0].trim().toUpperCase();
            String codigo = campos[1].trim();
            Marca marca = Marca.desdeTextoOIndice(campos[2].trim());
            String modelo = campos[3].trim();
            Integer anio = Integer.valueOf(campos[4].trim());
            Color color = Color.desdeTextoOIndice(campos[5].trim());
            CondicionVehiculo condicion = CondicionVehiculo.desdeTextoOIndice(campos[6].trim());
            Integer kilometraje = Integer.valueOf(campos[7].trim());
            Double precio = Double.valueOf(campos[8].trim());

            if ("AUTOMOVIL".equals(tipo)) {
                if (campos.length < 12) {
                    throw new PersistenciaArchivoException(
                            "Faltan columnas especificas de Automovil en la linea " + numeroLinea + ".");
                }
                TipoCarroceria carroceria = TipoCarroceria.desdeTextoOIndice(campos[9].trim());
                Integer puertas = Integer.valueOf(campos[10].trim());
                Boolean automatica = Boolean.valueOf(campos[11].trim());
                return new Automovil(
                        codigo, marca, modelo, anio, color, condicion,
                        kilometraje, precio, carroceria, puertas, automatica);
            } else if ("CAMIONETA".equals(tipo)) {
                if (campos.length < 12) {
                    throw new PersistenciaArchivoException(
                            "Faltan columnas especificas de Camioneta en la linea " + numeroLinea + ".");
                }
                TipoCarroceria carroceria = TipoCarroceria.desdeTextoOIndice(campos[9].trim());
                Double capacidadCarga = Double.valueOf(campos[10].trim());
                Boolean traccion4x4 = Boolean.valueOf(campos[11].trim());
                return new Camioneta(
                        codigo, marca, modelo, anio, color, condicion,
                        kilometraje, precio, carroceria, capacidadCarga, traccion4x4);
            } else if ("MOTOCICLETA".equals(tipo)) {
                TipoMotocicleta tipoMoto = TipoMotocicleta.desdeTextoOIndice(campos[9].trim());
                Integer cilindrada = Integer.valueOf(campos[10].trim());
                return new Motocicleta(
                        codigo, marca, modelo, anio, color, condicion,
                        kilometraje, precio, tipoMoto, cilindrada);
            } else {
                throw new PersistenciaArchivoException(
                        "Tipo de vehiculo desconocido '" + tipo + "' en la linea " + numeroLinea + ".");
            }
        } catch (NumberFormatException | DatosVehiculoInvalidosException ex) {
            throw new PersistenciaArchivoException(
                    "Datos corruptos en la linea " + numeroLinea + " del archivo: " + ex.getMessage(), ex);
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
