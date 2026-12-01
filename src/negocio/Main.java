package negocio;

import diseno.entidades.Vehiculo;
import diseno.interfaces.IPersistibleArchivo;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import negocio.consola.MenuConsola;
import negocio.servicios.ArchivoVehiculosPersistidor;
import negocio.servicios.GestorConcesionaria;

/**
 * Punto de entrada principal de la aplicacion de Concesionaria Multimarcas.
 * <p>
 * Ensambla la capa de persistencia en archivos ({@link ArchivoVehiculosPersistidor}),
 * el servicio de negocio ({@link GestorConcesionaria}) y la interfaz de usuario
 * por consola ({@link MenuConsola}).
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class Main {

    /** Ruta por defecto del archivo de datos de inventario (sin base de datos). */
    public static final String RUTA_ARCHIVO_DATOS = "datos/vehiculos.csv";

    /**
     * Constructor privado para evitar instanciacion innecesaria de la clase lanzadora.
     */
    private Main() {
        // Clase de punto de entrada estatico
    }

    /**
     * Metodo principal que inicia la ejecucion del programa.
     *
     * @param args argumentos de linea de comandos (opcionalmente ruta del archivo CSV)
     */
    public static void main(String[] args) {
        String rutaArchivo = (args != null && args.length > 0 && !args[0].trim().isEmpty())
                ? args[0].trim()
                : RUTA_ARCHIVO_DATOS;

        // Remark: Inyeccion de la implementacion de la interfaz IPersistibleArchivo
        IPersistibleArchivo<Vehiculo> persistidor = new ArchivoVehiculosPersistidor(rutaArchivo);
        GestorConcesionaria gestor = new GestorConcesionaria("Concesionaria Multimarcas Austral", persistidor);

        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8.name())) {
            MenuConsola menu = new MenuConsola(gestor, scanner);
            menu.iniciar();
        }
    }
}
