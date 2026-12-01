package diseno.enums;

import diseno.excepciones.DatosVehiculoInvalidosException;

/**
 * Enumeracion que representa las marcas comercializadas en la concesionaria multimarcas.
 * <p>
 * Incluye tanto marcas de automoviles y camionetas como de motocicletas, junto con
 * su pais de origen y nombre de presentacion formateado.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public enum Marca {
    /** Marca automotriz Toyota (Japon). */
    TOYOTA("Toyota", "Japon"),
    /** Marca automotriz Ford (Estados Unidos). */
    FORD("Ford", "Estados Unidos"),
    /** Marca automotriz Volkswagen (Alemania). */
    VOLKSWAGEN("Volkswagen", "Alemania"),
    /** Marca automotriz Chevrolet (Estados Unidos). */
    CHEVROLET("Chevrolet", "Estados Unidos"),
    /** Marca automotriz Renault (Francia). */
    RENAULT("Renault", "Francia"),
    /** Marca automotriz Peugeot (Francia). */
    PEUGEOT("Peugeot", "Francia"),
    /** Marca automotriz Fiat (Italia). */
    FIAT("Fiat", "Italia"),
    /** Marca de vehiculos y motocicletas Honda (Japon). */
    HONDA("Honda", "Japon"),
    /** Marca de motocicletas Yamaha (Japon). */
    YAMAHA("Yamaha", "Japon"),
    /** Marca de motocicletas Kawasaki (Japon). */
    KAWASAKI("Kawasaki", "Japon"),
    /** Marca de vehiculos y motocicletas Suzuki (Japon). */
    SUZUKI("Suzuki", "Japon"),
    /** Marca de vehiculos y motocicletas BMW (Alemania). */
    BMW("BMW", "Alemania"),
    /** Marca de motocicletas Ducati (Italia). */
    DUCATI("Ducati", "Italia"),
    /** Marca de motocicletas Bajaj (India). */
    BAJAJ("Bajaj", "India");

    // Remark: Atributos inmutables propios de cada constante enumerativa
    private final String nombreMostrar;
    private final String paisOrigen;

    /**
     * Constructor privado del tipo enumerativo Marca.
     *
     * @param nombreMostrar nombre comercial legible de la marca
     * @param paisOrigen    pais de origen de la firma automotriz
     */
    Marca(String nombreMostrar, String paisOrigen) {
        this.nombreMostrar = nombreMostrar;
        this.paisOrigen = paisOrigen;
    }

    /**
     * Obtiene el nombre comercial de la marca.
     *
     * @return nombre legible para reportes y consola
     */
    public String getNombreMostrar() {
        return nombreMostrar;
    }

    /**
     * Obtiene el pais de origen de la marca.
     *
     * @return nombre del pais de origen
     */
    public String getPaisOrigen() {
        return paisOrigen;
    }

    /**
     * Busca una marca a partir de su numero de indice (1..N) o de su nombre textual.
     *
     * @param entrada texto ingresado por el usuario o leido desde archivo
     * @return instancia de {@link Marca} correspondiente
     * @throws DatosVehiculoInvalidosException si el valor no coincide con ninguna marca registrada
     */
    public static Marca desdeTextoOIndice(String entrada) throws DatosVehiculoInvalidosException {
        if (entrada == null || entrada.trim().isEmpty()) {
            throw new DatosVehiculoInvalidosException("La marca no puede estar vacia.");
        }
        String valor = entrada.trim();
        Marca[] valores = values();

        // Remark: Uso de Wrapper Integer para intentar interpretar indice numerico
        try {
            Integer indice = Integer.valueOf(valor);
            if (indice.intValue() >= 1 && indice.intValue() <= valores.length) {
                return valores[indice.intValue() - 1];
            }
        } catch (NumberFormatException ignored) {
            // No es numerico; se procede a comparar por nombre o constante
        }

        for (Marca marca : valores) {
            if (marca.name().equalsIgnoreCase(valor) || marca.nombreMostrar.equalsIgnoreCase(valor)) {
                return marca;
            }
        }
        throw new DatosVehiculoInvalidosException("Marca no reconocida: '" + entrada + "'.");
    }

    @Override
    public String toString() {
        return nombreMostrar + " (" + paisOrigen + ")";
    }
}
