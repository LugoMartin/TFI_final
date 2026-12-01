package diseno.enums;

import diseno.entidades.Vehiculo;
import diseno.excepciones.DatosVehiculoInvalidosException;

/**
 * Enumeracion que define las categorias o tipos de motocicletas comercializadas.
 * <p>
 * En el reporte para los directivos, actua como el equivalente al tipo de carroceria
 * cuando el vehiculo es una {@code Motocicleta}.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public enum TipoMotocicleta {
    /** Motocicleta urbana de calle (Street). */
    STREET("Street / Urbana"),
    /** Motocicleta tipo Scooter con plataforma. */
    SCOOTER("Scooter"),
    /** Motocicleta sin carenado estilo Naked. */
    NAKED("Naked"),
    /** Motocicleta carenada de altas prestaciones (Deportiva). */
    DEPORTIVA("Deportiva / Sport"),
    /** Motocicleta todo terreno tipo Enduro o Cross. */
    ENDURO("Enduro / Cross"),
    /** Motocicleta diseñada para viajes de larga distancia (Touring). */
    TOURING("Touring / Viajera"),
    /** Motocicleta estilo clasico Custom o Cruiser. */
    CUSTOM("Custom / Cruiser");

    private final String descripcion;

    /**
     * Constructor del tipo enumerativo TipoMotocicleta.
     *
     * @param descripcion descripcion comercial del estilo de motocicleta
     */
    TipoMotocicleta(String descripcion) {
        this.descripcion = descripcion;
    }

    /**
     * Obtiene la descripcion del tipo de motocicleta.
     *
     * @return descripcion legible
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Obtiene un {@link TipoMotocicleta} a partir de un indice numerico o texto.
     *
     * @param entrada valor ingresado por consola o leido de archivo
     * @return instancia de {@link TipoMotocicleta}
     * @throws DatosVehiculoInvalidosException si el valor no corresponde a ningun tipo valido
     */
    public static TipoMotocicleta desdeTextoOIndice(String entrada) throws DatosVehiculoInvalidosException {
        if (entrada == null || entrada.trim().isEmpty()) {
            throw new DatosVehiculoInvalidosException("El tipo de motocicleta no puede estar vacio.");
        }
        String valor = entrada.trim();
        TipoMotocicleta[] valores = values();

        try {
            Integer indice = Integer.valueOf(valor);
            if (indice.intValue() >= 1 && indice.intValue() <= valores.length) {
                return valores[indice.intValue() - 1];
            }
        } catch (NumberFormatException ignored) {
            // Se evalua por nombre
        }

        for (TipoMotocicleta tipo : valores) {
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descripcion.equalsIgnoreCase(valor)) {
                return tipo;
            }
        }
        throw new DatosVehiculoInvalidosException("Tipo de motocicleta no valido: '" + entrada + "'.");
    }

    @Override
    public String toString() {
        return descripcion;
    }
}
