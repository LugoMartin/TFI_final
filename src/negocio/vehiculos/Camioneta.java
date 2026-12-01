package negocio.vehiculos;

import diseno.entidades.Vehiculo;
import diseno.entidades.Venta;
import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.enums.Marca;
import diseno.enums.TipoCarroceria;
import diseno.excepciones.DatosVehiculoInvalidosException;
import java.util.Locale;

/**
 * Clase concreta del paquete {@code negocio} que representa una Camioneta
 * comercializada por la Concesionaria Multimarcas.
 * <p>
 * Extiende {@link Vehiculo} y agrega atributos propios del segmento utilitario/pick-up/SUV:
 * {@link TipoCarroceria}, capacidad de carga en kilogramos ({@link Double}) y
 * disponibilidad de traccion integral 4x4 ({@link Boolean}).
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class Camioneta extends Vehiculo {

    private static final long serialVersionUID = 1L;

    // Remark: Atributos especificos de Camioneta con Wrappers y Enumerativo
    /** Tipo de carroceria de la camioneta (Pick-up, SUV, Furgon, etc.). */
    private TipoCarroceria carroceria;
    /** Capacidad de carga util en kilogramos como Wrapper Double. */
    private Double capacidadCargaKg;
    /** Indicador de traccion integral 4x4 como Wrapper Boolean. */
    private Boolean traccion4x4;

    /**
     * Constructor por defecto sin argumentos requerido por el patron JavaBean.
     */
    public Camioneta() {
        super();
        this.carroceria = TipoCarroceria.PICKUP;
        this.capacidadCargaKg = Double.valueOf(1000.0);
        this.traccion4x4 = Boolean.FALSE;
    }

    /**
     * Constructor parametrizado completo para instanciar una {@code Camioneta}.
     *
     * @param codigo           codigo unico o patente
     * @param marca            marca de la camioneta
     * @param modelo           modelo comercial
     * @param anio             anio de fabricacion (Wrapper {@link Integer})
     * @param color            color exterior
     * @param condicion        condicion comercial (Nuevo 0 Km o Usado)
     * @param kilometraje      kilometraje recorrido (Wrapper {@link Integer})
     * @param precio           precio de venta (Wrapper {@link Double})
     * @param carroceria       tipo de carroceria de la camioneta
     * @param capacidadCargaKg capacidad de carga util en kg (Wrapper {@link Double})
     * @param traccion4x4      {@code Boolean.TRUE} si posee doble traccion 4x4
     * @throws DatosVehiculoInvalidosException si algun parametro incumple las validaciones
     */
    public Camioneta(
            String codigo,
            Marca marca,
            String modelo,
            Integer anio,
            Color color,
            CondicionVehiculo condicion,
            Integer kilometraje,
            Double precio,
            TipoCarroceria carroceria,
            Double capacidadCargaKg,
            Boolean traccion4x4) throws DatosVehiculoInvalidosException {
        super(codigo, marca, modelo, anio, color, condicion, kilometraje, precio);
        setCarroceria(carroceria);
        setCapacidadCargaKg(capacidadCargaKg);
        setTraccion4x4(traccion4x4);
    }

    /**
     * Obtiene el tipo de carroceria de la camioneta.
     *
     * @return constante {@link TipoCarroceria}
     */
    public TipoCarroceria getCarroceria() {
        return carroceria;
    }

    /**
     * Establece el tipo de carroceria verificando su compatibilidad con una Camioneta.
     *
     * @param carroceria constante {@link TipoCarroceria}
     * @throws DatosVehiculoInvalidosException si es nula o no apta para camioneta
     */
    public void setCarroceria(TipoCarroceria carroceria) throws DatosVehiculoInvalidosException {
        if (carroceria == null) {
            throw new DatosVehiculoInvalidosException("La carroceria de la camioneta no puede ser nula.");
        }
        if (Boolean.FALSE.equals(carroceria.getAptoCamioneta())) {
            throw new DatosVehiculoInvalidosException(
                    "La carroceria '" + carroceria.getDescripcion() + "' no corresponde a una Camioneta.");
        }
        this.carroceria = carroceria;
    }

    /**
     * Obtiene la capacidad de carga util en kilogramos como Wrapper {@link Double}.
     *
     * @return capacidad de carga en kg
     */
    public Double getCapacidadCargaKg() {
        return capacidadCargaKg;
    }

    /**
     * Asigna la capacidad de carga en kilogramos validando un rango utilitario razonable (200 a 5000 kg).
     *
     * @param capacidadCargaKg capacidad en kg como Wrapper {@link Double}
     * @throws DatosVehiculoInvalidosException si es nulo o fuera del rango permitido
     */
    public void setCapacidadCargaKg(Double capacidadCargaKg) throws DatosVehiculoInvalidosException {
        if (capacidadCargaKg == null
                || capacidadCargaKg.isNaN()
                || capacidadCargaKg.doubleValue() < 200.0
                || capacidadCargaKg.doubleValue() > 5000.0) {
            throw new DatosVehiculoInvalidosException(
                    "La capacidad de carga de la camioneta debe estar entre 200 kg y 5000 kg.");
        }
        this.capacidadCargaKg = capacidadCargaKg;
    }

    /**
     * Indica si la camioneta dispone de traccion 4x4.
     *
     * @return Wrapper {@link Boolean}
     */
    public Boolean getTraccion4x4() {
        return traccion4x4;
    }

    /**
     * Establece si la camioneta dispone de traccion 4x4.
     *
     * @param traccion4x4 Wrapper {@link Boolean} no nulo
     * @throws DatosVehiculoInvalidosException si es nulo
     */
    public void setTraccion4x4(Boolean traccion4x4) throws DatosVehiculoInvalidosException {
        if (traccion4x4 == null) {
            throw new DatosVehiculoInvalidosException("Debe indicarse si la camioneta posee traccion 4x4.");
        }
        this.traccion4x4 = traccion4x4;
    }

    @Override
    public String obtenerTipoVehiculo() {
        return "Camioneta";
    }

    @Override
    public String obtenerDetalleCarroceriaOTipo() {
        return carroceria.getDescripcion();
    }

    /**
     * Calcula polimorficamente el gasto administrativo de una camioneta:
     * 4.0% para 0 Km y 2.5% para usadas, mas recargo si es 4x4.
     *
     * @return monto estimado como Wrapper {@link Double}
     */
    @Override
    public Double calcularGastoAdministrativo() {
        double alicuota = Boolean.TRUE.equals(getCondicion().getEsCeroKilometro()) ? 0.040 : 0.025;
        double adicional4x4 = Boolean.TRUE.equals(traccion4x4) ? 250.0 : 0.0;
        return Double.valueOf((getPrecio().doubleValue() * alicuota) + adicional4x4);
    }

    @Override
    public String aRegistroArchivo() {
        return String.format(
                Locale.US,
                "CAMIONETA;%s;%s;%s;%d;%s;%s;%d;%.2f;%s;%.2f;%s",
                getCodigo(),
                getMarca().name(),
                getModelo(),
                getAnio(),
                getColor().name(),
                getCondicion().name(),
                getKilometraje(),
                getPrecio(),
                carroceria.name(),
                capacidadCargaKg,
                traccion4x4
        );
    }

    @Override
    public String toString() {
        String traccion = Boolean.TRUE.equals(traccion4x4) ? "4x4" : "4x2";
        return super.toString() + String.format(
                Locale.US,
                " | Carga: %,.0f Kg | Traccion: %-4s | Gto.Admin: USD %,.2f",
                capacidadCargaKg,
                traccion,
                calcularGastoAdministrativo()
        );
    }
}
