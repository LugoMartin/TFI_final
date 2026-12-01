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
 * Clase concreta del paquete {@code negocio} que representa un Automovil
 * dentro de la Concesionaria Multimarcas.
 * <p>
 * Hereda de la clase abstracta {@link Vehiculo}, aplica los patrones POJO y JavaBean,
 * e incorpora atributos especificos de un automovil de pasajeros:
 * {@link TipoCarroceria}, cantidad de puertas ({@link Integer}) y si posee
 * transmision automatica ({@link Boolean}).
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class Automovil extends Vehiculo {

    private static final long serialVersionUID = 1L;

    // Remark: Atributos propios de Automovil utilizando Enumeraciones y Wrappers
    /** Tipo de carroceria del automovil (Sedan, Hatchback, Coupe, etc.). */
    private TipoCarroceria carroceria;
    /** Cantidad de puertas del automovil como Wrapper Integer. */
    private Integer cantidadPuertas;
    /** Indicador de transmision automatica como Wrapper Boolean. */
    private Boolean transmisionAutomatica;

    /**
     * Constructor vacio sin argumentos requerido por el patron JavaBean.
     */
    public Automovil() {
        super();
        this.carroceria = TipoCarroceria.SEDAN;
        this.cantidadPuertas = Integer.valueOf(4);
        this.transmisionAutomatica = Boolean.FALSE;
    }

    /**
     * Constructor parametrizado completo para instanciar un {@code Automovil}.
     *
     * @param codigo                codigo unico o patente
     * @param marca                 marca del automovil
     * @param modelo                modelo comercial
     * @param anio                  anio de fabricacion (Wrapper {@link Integer})
     * @param color                 color del automovil
     * @param condicion             condicion comercial (Nuevo 0 Km o Usado)
     * @param kilometraje           kilometraje recorrido (Wrapper {@link Integer})
     * @param precio                precio de venta (Wrapper {@link Double})
     * @param carroceria            tipo de carroceria del automovil
     * @param cantidadPuertas       cantidad de puertas (2 a 5, Wrapper {@link Integer})
     * @param transmisionAutomatica {@code Boolean.TRUE} si es automatico, {@code Boolean.FALSE} si es manual
     * @throws DatosVehiculoInvalidosException si algun dato viola las reglas de negocio
     */
    public Automovil(
            String codigo,
            Marca marca,
            String modelo,
            Integer anio,
            Color color,
            CondicionVehiculo condicion,
            Integer kilometraje,
            Double precio,
            TipoCarroceria carroceria,
            Integer cantidadPuertas,
            Boolean transmisionAutomatica) throws DatosVehiculoInvalidosException {
        super(codigo, marca, modelo, anio, color, condicion, kilometraje, precio);
        setCarroceria(carroceria);
        setCantidadPuertas(cantidadPuertas);
        setTransmisionAutomatica(transmisionAutomatica);
    }

    /**
     * Obtiene el tipo de carroceria del automovil.
     *
     * @return constante {@link TipoCarroceria}
     */
    public TipoCarroceria getCarroceria() {
        return carroceria;
    }

    /**
     * Asigna el tipo de carroceria verificando que sea compatible con un Automovil.
     *
     * @param carroceria constante {@link TipoCarroceria}
     * @throws DatosVehiculoInvalidosException si es nula o incompatible con un automovil
     */
    public void setCarroceria(TipoCarroceria carroceria) throws DatosVehiculoInvalidosException {
        if (carroceria == null) {
            throw new DatosVehiculoInvalidosException("La carroceria del automovil no puede ser nula.");
        }
        if (Boolean.FALSE.equals(carroceria.getAptoAutomovil())) {
            throw new DatosVehiculoInvalidosException(
                    "La carroceria '" + carroceria.getDescripcion() + "' no corresponde a un Automovil.");
        }
        this.carroceria = carroceria;
    }

    /**
     * Obtiene la cantidad de puertas del automovil como Wrapper {@link Integer}.
     *
     * @return cantidad de puertas
     */
    public Integer getCantidadPuertas() {
        return cantidadPuertas;
    }

    /**
     * Establece la cantidad de puertas validando el rango permitido (2 a 5 puertas).
     *
     * @param cantidadPuertas numero de puertas como Wrapper {@link Integer}
     * @throws DatosVehiculoInvalidosException si el valor es nulo o fuera del rango 2..5
     */
    public void setCantidadPuertas(Integer cantidadPuertas) throws DatosVehiculoInvalidosException {
        if (cantidadPuertas == null || cantidadPuertas.intValue() < 2 || cantidadPuertas.intValue() > 5) {
            throw new DatosVehiculoInvalidosException("La cantidad de puertas de un automovil debe estar entre 2 y 5.");
        }
        this.cantidadPuertas = cantidadPuertas;
    }

    /**
     * Indica si el automovil cuenta con transmision automatica.
     *
     * @return Wrapper {@link Boolean}
     */
    public Boolean getTransmisionAutomatica() {
        return transmisionAutomatica;
    }

    /**
     * Define si el automovil posee transmision automatica.
     *
     * @param transmisionAutomatica Wrapper {@link Boolean} no nulo
     * @throws DatosVehiculoInvalidosException si el valor es nulo
     */
    public void setTransmisionAutomatica(Boolean transmisionAutomatica) throws DatosVehiculoInvalidosException {
        if (transmisionAutomatica == null) {
            throw new DatosVehiculoInvalidosException("Debe especificarse si la transmision es automatica.");
        }
        this.transmisionAutomatica = transmisionAutomatica;
    }

    @Override
    public String obtenerTipoVehiculo() {
        return "Automovil";
    }

    @Override
    public String obtenerDetalleCarroceriaOTipo() {
        return carroceria.getDescripcion();
    }

    /**
     * Calcula polimorficamente el gasto administrativo de un automovil:
     * 3.5% para 0 Km y 2.0% para usados, con un adicional si es caja automatica.
     *
     * @return gasto administrativo como Wrapper {@link Double}
     */
    @Override
    public Double calcularGastoAdministrativo() {
        double alicuota = Boolean.TRUE.equals(getCondicion().getEsCeroKilometro()) ? 0.035 : 0.020;
        double recargoCaja = Boolean.TRUE.equals(transmisionAutomatica) ? 150.0 : 0.0;
        return Double.valueOf((getPrecio().doubleValue() * alicuota) + recargoCaja);
    }

    @Override
    public String aRegistroArchivo() {
        return String.format(
                Locale.US,
                "AUTOMOVIL;%s;%s;%s;%d;%s;%s;%d;%.2f;%s;%d;%s",
                getCodigo(),
                getMarca().name(),
                getModelo(),
                getAnio(),
                getColor().name(),
                getCondicion().name(),
                getKilometraje(),
                getPrecio(),
                carroceria.name(),
                cantidadPuertas,
                transmisionAutomatica
        );
    }

    @Override
    public String toString() {
        String caja = Boolean.TRUE.equals(transmisionAutomatica) ? "Automatica" : "Manual";
        return super.toString() + String.format(
                Locale.US,
                " | Puertas: %d | Caja: %-10s | Gto.Admin: USD %,.2f",
                cantidadPuertas,
                caja,
                calcularGastoAdministrativo()
        );
    }
}
