package diseno.enums;

import diseno.excepciones.DatosVehiculoInvalidosException;

/**
 * Enumeracion que clasifica los tipos de carroceria aplicables a Automoviles y Camionetas.
 * <p>
 * Este dato es requerido especificamente para los informes gerenciales de los directivos.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public enum TipoCarroceria {
    /** Carroceria tipo Sedan de tres volumenes. */
    SEDAN("Sedan", Boolean.TRUE, Boolean.FALSE),
    /** Carroceria tipo Hatchback compacta de dos volumenes. */
    HATCHBACK("Hatchback", Boolean.TRUE, Boolean.FALSE),
    /** Carroceria deportiva tipo Coupe. */
    COUPE("Coupe", Boolean.TRUE, Boolean.FALSE),
    /** Carroceria familiar tipo Rural o Station Wagon. */
    RURAL("Rural / Station Wagon", Boolean.TRUE, Boolean.FALSE),
    /** Carroceria tipo SUV o Todo Terreno. */
    SUV("SUV / Todo Terreno", Boolean.TRUE, Boolean.TRUE),
    /** Carroceria utilitaria con caja abierta tipo Pick-up. */
    PICKUP("Pick-up", Boolean.FALSE, Boolean.TRUE),
    /** Carroceria utilitaria cerrada tipo Furgon. */
    FURGON("Furgon / Utilitario", Boolean.FALSE, Boolean.TRUE),
    /** Carroceria Pick-up de Doble Cabina. */
    DOBLE_CABINA("Pick-up Doble Cabina", Boolean.FALSE, Boolean.TRUE);

    // Remark: Se utilizan Wrappers Boolean para indicar compatibilidad con Automovil y Camioneta
    private final String descripcion;
    private final Boolean aptoAutomovil;
    private final Boolean aptoCamioneta;

    /**
     * Constructor del tipo enumerativo TipoCarroceria.
     *
     * @param descripcion   nombre legible de la carroceria
     * @param aptoAutomovil indica si aplica a automoviles
     * @param aptoCamioneta indica si aplica a camionetas
     */
    TipoCarroceria(String descripcion, Boolean aptoAutomovil, Boolean aptoCamioneta) {
        this.descripcion = descripcion;
        this.aptoAutomovil = aptoAutomovil;
        this.aptoCamioneta = aptoCamioneta;
    }

    /**
     * Obtiene la descripcion de la carroceria.
     *
     * @return descripcion de la carroceria
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Indica si la carroceria es aplicable a un Automovil.
     *
     * @return {@link Boolean} de compatibilidad con automovil
     */
    public Boolean getAptoAutomovil() {
        return aptoAutomovil;
    }

    /**
     * Indica si la carroceria es aplicable a una Camioneta.
     *
     * @return {@link Boolean} de compatibilidad con camioneta
     */
    public Boolean getAptoCamioneta() {
        return aptoCamioneta;
    }

    /**
     * Convierte un indice o cadena en un {@link TipoCarroceria}.
     *
     * @param entrada valor textual o numerico
     * @return instancia de {@link TipoCarroceria}
     * @throws DatosVehiculoInvalidosException si no coincide con ninguna carroceria definida
     */
    public static TipoCarroceria desdeTextoOIndice(String entrada) throws DatosVehiculoInvalidosException {
        if (entrada == null || entrada.trim().isEmpty()) {
            throw new DatosVehiculoInvalidosException("El tipo de carroceria no puede estar vacio.");
        }
        String valor = entrada.trim();
        TipoCarroceria[] valores = values();

        try {
            Integer indice = Integer.valueOf(valor);
            if (indice.intValue() >= 1 && indice.intValue() <= valores.length) {
                return valores[indice.intValue() - 1];
            }
        } catch (NumberFormatException ignored) {
            // Se evalua coincidencia textual
        }

        for (TipoCarroceria tipo : valores) {
            if (tipo.name().equalsIgnoreCase(valor) || tipo.descripcion.equalsIgnoreCase(valor)) {
                return tipo;
            }
        }
        throw new DatosVehiculoInvalidosException("Tipo de carroceria no valido: '" + entrada + "'.");
    }

    @Override
    public String toString() {
        return descripcion;
    }
}
