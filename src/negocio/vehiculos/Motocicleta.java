package negocio.vehiculos;

import diseno.entidades.Vehiculo;
import diseno.entidades.Venta;
import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.enums.Marca;
import diseno.enums.TipoMotocicleta;
import diseno.excepciones.DatosVehiculoInvalidosException;
import java.util.Locale;

/**
 * Clase concreta del paquete {@code negocio} que modela una Motocicleta
 * dentro de la Concesionaria Multimarcas.
 * <p>
 * Hereda de {@link Vehiculo}, cumple con los patrones JavaBean y POJO,
 * y define el {@link TipoMotocicleta} (que actua como equivalente a la carroceria
 * en los reportes para directivos) junto con la cilindrada en centimetros cubicos
 * expresada mediante el Wrapper {@link Integer}.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class Motocicleta extends Vehiculo {

    private static final long serialVersionUID = 1L;

    // Remark: Atributos propios de Motocicleta
    /** Categoria o estilo de la motocicleta. */
    private TipoMotocicleta tipoMotocicleta;
    /** Cilindrada del motor en centimetros cubicos como Wrapper Integer. */
    private Integer cilindradaCc;

    /**
     * Constructor por defecto sin argumentos requerido por el patron JavaBean.
     */
    public Motocicleta() {
        super();
        this.tipoMotocicleta = TipoMotocicleta.STREET;
        this.cilindradaCc = Integer.valueOf(150);
    }

    /**
     * Constructor parametrizado completo para instanciar una {@code Motocicleta}.
     *
     * @param codigo          codigo unico o patente
     * @param marca           marca de la motocicleta
     * @param modelo          modelo comercial
     * @param anio            anio de fabricacion (Wrapper {@link Integer})
     * @param color           color principal
     * @param condicion       condicion comercial (Nuevo 0 Km o Usado)
     * @param kilometraje     kilometraje recorrido (Wrapper {@link Integer})
     * @param precio          precio de venta (Wrapper {@link Double})
     * @param tipoMotocicleta categoria o estilo de motocicleta ({@link TipoMotocicleta})
     * @param cilindradaCc    cilindrada del motor en cc (Wrapper {@link Integer})
     * @throws DatosVehiculoInvalidosException si algun parametro incumple las reglas de validacion
     */
    public Motocicleta(
            String codigo,
            Marca marca,
            String modelo,
            Integer anio,
            Color color,
            CondicionVehiculo condicion,
            Integer kilometraje,
            Double precio,
            TipoMotocicleta tipoMotocicleta,
            Integer cilindradaCc) throws DatosVehiculoInvalidosException {
        super(codigo, marca, modelo, anio, color, condicion, kilometraje, precio);
        setTipoMotocicleta(tipoMotocicleta);
        setCilindradaCc(cilindradaCc);
    }

    /**
     * Obtiene el tipo o estilo de la motocicleta.
     *
     * @return constante {@link TipoMotocicleta}
     */
    public TipoMotocicleta getTipoMotocicleta() {
        return tipoMotocicleta;
    }

    /**
     * Establece el tipo de motocicleta.
     *
     * @param tipoMotocicleta constante {@link TipoMotocicleta} no nula
     * @throws DatosVehiculoInvalidosException si el tipo es nulo
     */
    public void setTipoMotocicleta(TipoMotocicleta tipoMotocicleta) throws DatosVehiculoInvalidosException {
        if (tipoMotocicleta == null) {
            throw new DatosVehiculoInvalidosException("El tipo de motocicleta es obligatorio.");
        }
        this.tipoMotocicleta = tipoMotocicleta;
    }

    /**
     * Obtiene la cilindrada del motor en centimetros cubicos como Wrapper {@link Integer}.
     *
     * @return cilindrada en cc
     */
    public Integer getCilindradaCc() {
        return cilindradaCc;
    }

    /**
     * Asigna la cilindrada del motor validando el rango entre 49 cc y 2500 cc.
     *
     * @param cilindradaCc cilindrada en cc como Wrapper {@link Integer}
     * @throws DatosVehiculoInvalidosException si es nula o fuera del rango permitido
     */
    public void setCilindradaCc(Integer cilindradaCc) throws DatosVehiculoInvalidosException {
        if (cilindradaCc == null || cilindradaCc.intValue() < 49 || cilindradaCc.intValue() > 2500) {
            throw new DatosVehiculoInvalidosException(
                    "La cilindrada de la motocicleta debe estar entre 49 cc y 2500 cc.");
        }
        this.cilindradaCc = cilindradaCc;
    }

    @Override
    public String obtenerTipoVehiculo() {
        return "Motocicleta";
    }

    @Override
    public String obtenerDetalleCarroceriaOTipo() {
        return tipoMotocicleta.getDescripcion();
    }

    /**
     * Calcula polimorficamente el gasto administrativo de una motocicleta:
     * 2.0% para 0 Km y 1.2% para usadas, con adicional para alta cilindrada (&gt; 500 cc).
     *
     * @return monto estimado como Wrapper {@link Double}
     */
    @Override
    public Double calcularGastoAdministrativo() {
        double alicuota = Boolean.TRUE.equals(getCondicion().getEsCeroKilometro()) ? 0.020 : 0.012;
        double adicionalCilindrada = cilindradaCc.intValue() >= 500 ? 90.0 : 0.0;
        return Double.valueOf((getPrecio().doubleValue() * alicuota) + adicionalCilindrada);
    }

    @Override
    public String aRegistroArchivo() {
        return String.format(
                Locale.US,
                "MOTOCICLETA;%s;%s;%s;%d;%s;%s;%d;%.2f;%s;%d",
                getCodigo(),
                getMarca().name(),
                getModelo(),
                getAnio(),
                getColor().name(),
                getCondicion().name(),
                getKilometraje(),
                getPrecio(),
                tipoMotocicleta.name(),
                cilindradaCc
        );
    }

    @Override
    public String toString() {
        return super.toString() + String.format(
                Locale.US,
                " | Cilindrada: %4d cc | Gto.Admin: USD %,.2f",
                cilindradaCc,
                calcularGastoAdministrativo()
        );
    }
}
