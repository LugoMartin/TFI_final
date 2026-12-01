package diseno.interfaces;

import diseno.entidades.Vehiculo;
import diseno.enums.Color;
import diseno.enums.Marca;

/**
 * Interfaz que transmite el comportamiento de exposicion de informacion clave
 * para el directorio de la Concesionaria Multimarcas.
 * <p>
 * A los directivos les interesa conocer: Marca, Modelo, Anio, Color y
 * Carroceria (o tipo de Motocicleta), ademas de la condicion (0 Km / Usado).
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public interface IDescriptibleDirectivo {

    /**
     * Devuelve el nombre del tipo concreto de vehiculo (Automovil, Camioneta o Motocicleta).
     *
     * @return categoria del vehiculo
     */
    String obtenerTipoVehiculo();

    /**
     * Devuelve la descripcion de la carroceria (para Automovil y Camioneta)
     * o del tipo de motocicleta (para Motocicleta).
     *
     * @return descripcion de carroceria o tipo de motocicleta
     */
    String obtenerDetalleCarroceriaOTipo();

    /**
     * Genera una linea resumida con los 5 datos esenciales solicitados por los directivos:
     * Marca, Modelo, Anio, Color y Carroceria (o Tipo de Motocicleta), junto con su condicion.
     *
     * @return cadena formateada para el informe directivo
     */
    String obtenerFichaDirectivo();

    /**
     * Serializa el estado del objeto en una linea CSV para su almacenamiento en archivo.
     *
     * @return registro separado por punto y coma ({@code ;})
     */
    String aRegistroArchivo();
}
