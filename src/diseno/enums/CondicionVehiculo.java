package diseno.enums;

import diseno.entidades.Vehiculo;
import diseno.excepciones.DatosVehiculoInvalidosException;

/**
 * Enumeracion que modela la condicion comercial del vehiculo:
 * Nuevo (0 Km) o Usado (con kilometraje recorrido mayor a cero).
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public enum CondicionVehiculo {
    /** Unidad nueva sin rodar (0 Km). */
    NUEVO("Nuevo (0 Km)", Boolean.TRUE),
    /** Unidad usada con kilometraje recorrido mayor a cero. */
    USADO("Usado", Boolean.FALSE);

    private final String etiqueta;
    private final Boolean esCeroKilometro;

    /**
     * Constructor de la condicion del vehiculo.
     *
     * @param etiqueta        descripcion legible de la condicion
     * @param esCeroKilometro Wrapper {@link Boolean} que indica si corresponde a 0 Km
     */
    CondicionVehiculo(String etiqueta, Boolean esCeroKilometro) {
        this.etiqueta = etiqueta;
        this.esCeroKilometro = esCeroKilometro;
    }

    /**
     * Obtiene la etiqueta descriptiva de la condicion.
     *
     * @return etiqueta de la condicion
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Indica mediante un Wrapper {@link Boolean} si la unidad es 0 Km.
     *
     * @return {@code Boolean.TRUE} si es nuevo 0 Km; {@code Boolean.FALSE} si es usado
     */
    public Boolean getEsCeroKilometro() {
        return esCeroKilometro;
    }

    /**
     * Resuelve la condicion del vehiculo a partir de texto o indice de opcion.
     *
     * @param entrada cadena o numero ingresado
     * @return constante {@link CondicionVehiculo}
     * @throws DatosVehiculoInvalidosException si la entrada no corresponde a una condicion valida
     */
    public static CondicionVehiculo desdeTextoOIndice(String entrada) throws DatosVehiculoInvalidosException {
        if (entrada == null || entrada.trim().isEmpty()) {
            throw new DatosVehiculoInvalidosException("La condicion del vehiculo es obligatoria.");
        }
        String valor = entrada.trim();
        CondicionVehiculo[] valores = values();

        try {
            Integer indice = Integer.valueOf(valor);
            if (indice.intValue() >= 1 && indice.intValue() <= valores.length) {
                return valores[indice.intValue() - 1];
            }
        } catch (NumberFormatException ignored) {
            // Continua validacion por nombre
        }

        for (CondicionVehiculo condicion : valores) {
            if (condicion.name().equalsIgnoreCase(valor) || condicion.etiqueta.equalsIgnoreCase(valor)) {
                return condicion;
            }
        }
        throw new DatosVehiculoInvalidosException("Condicion de vehiculo invalida: '" + entrada + "'.");
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
