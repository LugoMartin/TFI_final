package diseno.enums;

import diseno.excepciones.DatosVehiculoInvalidosException;

/**
 * Enumeracion que define los colores disponibles para los vehiculos de la concesionaria.
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public enum Color {
    /** Color blanco. */
    BLANCO("Blanco"),
    /** Color negro. */
    NEGRO("Negro"),
    /** Color gris plata. */
    GRIS("Gris Plata"),
    /** Color rojo. */
    ROJO("Rojo"),
    /** Color azul metalizado. */
    AZUL("Azul Metalizado"),
    /** Color verde. */
    VERDE("Verde"),
    /** Color amarillo. */
    AMARILLO("Amarillo"),
    /** Color bordo. */
    BORDO("Bordo");

    // Remark: Descripcion amigable del color para listados e informes directivos
    private final String descripcion;

    /**
     * Constructor del tipo enumerativo Color.
     *
     * @param descripcion nombre descriptivo del color
     */
    Color(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Devuelve la descripcion legible del color.
     *
     * @return descripcion textual del color
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Convierte una cadena de texto o numero de opcion en una constante {@link Color}.
     *
     * @param entrada texto o numero ingresado
     * @return instancia de {@link Color}
     * @throws DatosVehiculoInvalidosException si el color no existe en el catalogo
     */
    public static Color desdeTextoOIndice(String entrada) throws DatosVehiculoInvalidosException {
        if (entrada == null || entrada.trim().isEmpty()) {
            throw new DatosVehiculoInvalidosException("El color no puede estar vacio.");
        }
        String valor = entrada.trim();
        Color[] valores = values();

        try {
            Integer indice = Integer.valueOf(valor);
            if (indice.intValue() >= 1 && indice.intValue() <= valores.length) {
                return valores[indice.intValue() - 1];
            }
        } catch (NumberFormatException ignored) {
            // Se evalua por nombre de constante o descripcion
        }

        for (Color color : valores) {
            if (color.name().equalsIgnoreCase(valor) || color.descripcion.equalsIgnoreCase(valor)) {
                return color;
            }
        }
        throw new DatosVehiculoInvalidosException("Color no valido: '" + entrada + "'.");
    }

    @Override
    public String toString() {
        return descripcion;
    }
}
