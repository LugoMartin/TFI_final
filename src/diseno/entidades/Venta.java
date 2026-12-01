package diseno.entidades;

import diseno.excepciones.VentaInvalidaException;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/**
 * Entidad que registra la venta de una unidad del inventario a un cliente de la
 * Concesionaria Multimarcas.
 * <p>La venta conserva una <b>copia descriptiva</b> del vehiculo y del comprador en el
 * momento de la operacion. De ese modo el historial sigue siendo consultable aunque la
 * unidad ya no forme parte del inventario activo.</p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class Venta implements Serializable, Comparable<Venta> {

    private static final long serialVersionUID = 1L;

    /** Identificador unico de la operacion (por ejemplo {@code VTA-0001}). */
    private String idVenta;
    /** Fecha en que se concreto la venta. */
    private LocalDate fecha;
    /** DNI del cliente comprador. */
    private String dniCliente;
    /** Nombre completo del comprador al momento de la venta (copia historica). */
    private String nombreCliente;
    /** Codigo de la unidad vendida. */
    private String codigoVehiculo;
    /** Descripcion de la unidad vendida al momento de la operacion (copia historica). */
    private String descripcionVehiculo;
    /** Precio final de la operacion expresado mediante el Wrapper {@link Double}. */
    private Double precioVenta;

    /**
     * Constructor por defecto sin argumentos requerido por la especificacion JavaBean.
     */
    public Venta() {
        // Remark: Inicializacion neutra por defecto para compatibilidad JavaBean
        this.idVenta = "VTA-0000";
        this.fecha = LocalDate.now();
        this.dniCliente = "00000000";
        this.nombreCliente = "Sin-Cliente";
        this.codigoVehiculo = "SIN-CODIGO";
        this.descripcionVehiculo = "Sin descripcion";
        this.precioVenta = Double.valueOf(1.0);
    }

    /**
     * Constructor completo de una venta.
     *
     * @param idVenta             identificador unico de la operacion
     * @param fecha               fecha de la venta
     * @param dniCliente          DNI del comprador
     * @param nombreCliente       nombre completo del comprador
     * @param codigoVehiculo      codigo de la unidad vendida
     * @param descripcionVehiculo descripcion de la unidad vendida
     * @param precioVenta         precio final de la operacion
     * @throws VentaInvalidaException si algun dato no permite construir una operacion valida
     */
    public Venta(String idVenta, LocalDate fecha, String dniCliente, String nombreCliente,
                 String codigoVehiculo, String descripcionVehiculo, Double precioVenta)
            throws VentaInvalidaException {
        setIdVenta(idVenta);
        setFecha(fecha);
        setDniCliente(dniCliente);
        setNombreCliente(nombreCliente);
        setCodigoVehiculo(codigoVehiculo);
        setDescripcionVehiculo(descripcionVehiculo);
        setPrecioVenta(precioVenta);
    }

    /**
     * Obtiene el identificador unico de la venta.
     *
     * @return identificador de la operacion
     */
    public String getIdVenta() {
        return idVenta;
    }

    /**
     * Establece el identificador de la venta.
     *
     * @param idVenta identificador no vacio
     * @throws VentaInvalidaException si el identificador es nulo, vacio o contiene ';'
     */
    public void setIdVenta(String idVenta) throws VentaInvalidaException {
        if (idVenta == null || idVenta.trim().isEmpty()) {
            throw new VentaInvalidaException("El identificador de la venta no puede estar vacio.");
        }
        if (idVenta.contains(";")) {
            throw new VentaInvalidaException("El identificador de la venta no puede contener ';'.");
        }
        this.idVenta = idVenta.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Obtiene la fecha de la operacion.
     *
     * @return fecha de la venta
     */
    public LocalDate getFecha() {
        return fecha;
    }

    /**
     * Establece la fecha de la operacion.
     *
     * @param fecha fecha valida
     * @throws VentaInvalidaException si la fecha es nula
     */
    public void setFecha(LocalDate fecha) throws VentaInvalidaException {
        if (fecha == null) {
            throw new VentaInvalidaException("La fecha de la venta es obligatoria.");
        }
        this.fecha = fecha;
    }

    /**
     * Obtiene el DNI del comprador.
     *
     * @return DNI del cliente
     */
    public String getDniCliente() {
        return dniCliente;
    }

    /**
     * Establece el DNI del comprador.
     *
     * @param dniCliente documento del comprador
     * @throws VentaInvalidaException si el DNI es nulo o no posee entre 7 y 8 digitos
     */
    public void setDniCliente(String dniCliente) throws VentaInvalidaException {
        if (dniCliente == null || !dniCliente.trim().matches("\\d{7,8}")) {
            throw new VentaInvalidaException("El DNI del comprador debe contener entre 7 y 8 digitos numericos.");
        }
        this.dniCliente = dniCliente.trim();
    }

    /**
     * Obtiene el nombre completo del comprador registrado en la venta.
     *
     * @return nombre del comprador
     */
    public String getNombreCliente() {
        return nombreCliente;
    }

    /**
     * Establece el nombre completo del comprador.
     *
     * @param nombreCliente nombre no vacio
     * @throws VentaInvalidaException si el nombre es nulo, vacio o contiene ';'
     */
    public void setNombreCliente(String nombreCliente) throws VentaInvalidaException {
        this.nombreCliente = validarTextoObligatorio(nombreCliente, "El nombre del comprador");
    }

    /**
     * Obtiene el codigo de la unidad vendida.
     *
     * @return codigo del vehiculo
     */
    public String getCodigoVehiculo() {
        return codigoVehiculo;
    }

    /**
     * Establece el codigo de la unidad vendida, normalizado en mayusculas.
     *
     * @param codigoVehiculo codigo de la unidad
     * @throws VentaInvalidaException si el codigo es nulo, vacio o contiene ';'
     */
    public void setCodigoVehiculo(String codigoVehiculo) throws VentaInvalidaException {
        this.codigoVehiculo = validarTextoObligatorio(codigoVehiculo, "El codigo del vehiculo")
                .toUpperCase(Locale.ROOT);
    }

    /**
     * Obtiene la descripcion historica de la unidad vendida.
     *
     * @return descripcion de la unidad
     */
    public String getDescripcionVehiculo() {
        return descripcionVehiculo;
    }

    /**
     * Establece la descripcion historica de la unidad vendida.
     *
     * @param descripcionVehiculo descripcion no vacia
     * @throws VentaInvalidaException si la descripcion es nula, vacia o contiene ';'
     */
    public void setDescripcionVehiculo(String descripcionVehiculo) throws VentaInvalidaException {
        this.descripcionVehiculo = validarTextoObligatorio(descripcionVehiculo, "La descripcion de la unidad");
    }

    /**
     * Obtiene el precio final de la operacion.
     *
     * @return precio de venta
     */
    public Double getPrecioVenta() {
        return precioVenta;
    }

    /**
     * Establece el precio final de la operacion.
     *
     * @param precioVenta importe positivo
     * @throws VentaInvalidaException si el precio es nulo, NaN o menor/igual a cero
     */
    public void setPrecioVenta(Double precioVenta) throws VentaInvalidaException {
        if (precioVenta == null || precioVenta.isNaN() || precioVenta.doubleValue() <= 0.0) {
            throw new VentaInvalidaException("El precio de la venta debe ser un valor mayor a cero.");
        }
        this.precioVenta = precioVenta;
    }

    /**
     * Valida un texto obligatorio y rechaza el caracter separador de archivos.
     *
     * @param valor    texto a validar
     * @param etiqueta nombre del campo para el mensaje de error
     * @return texto sin espacios extremos
     * @throws VentaInvalidaException si el texto es nulo, vacio o contiene ';'
     */
    private String validarTextoObligatorio(String valor, String etiqueta) throws VentaInvalidaException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new VentaInvalidaException(etiqueta + " no puede estar vacio.");
        }
        if (valor.contains(";")) {
            throw new VentaInvalidaException(etiqueta + " no puede contener el caracter reservado ';'.");
        }
        return valor.trim();
    }

    /**
     * Serializa la venta en una linea CSV para su almacenamiento en archivo.
     *
     * @return registro separado por punto y coma ({@code ;})
     */
    public String aRegistroArchivo() {
        return idVenta + ";"
                + fecha.toString() + ";"
                + dniCliente + ";"
                + nombreCliente + ";"
                + codigoVehiculo + ";"
                + descripcionVehiculo + ";"
                + String.format(Locale.US, "%.2f", precioVenta);
    }

    /**
     * Reconstruye una venta a partir de una linea CSV.
     *
     * @param linea registro separado por punto y coma
     * @return instancia de {@link Venta} validada
     * @throws VentaInvalidaException si la cantidad de campos o los valores son invalidos
     */
    public static Venta desdeRegistroArchivo(String linea) throws VentaInvalidaException {
        if (linea == null) {
            throw new VentaInvalidaException("El registro de venta no puede ser nulo.");
        }
        String[] campos = linea.split(";");
        if (campos.length != 7) {
            throw new VentaInvalidaException(
                    "Formato invalido de venta: se esperaban 7 columnas y se encontraron " + campos.length + ".");
        }
        try {
            return new Venta(
                    campos[0].trim(),
                    LocalDate.parse(campos[1].trim()),
                    campos[2].trim(),
                    campos[3].trim(),
                    campos[4].trim(),
                    campos[5].trim(),
                    Double.valueOf(campos[6].trim())
            );
        } catch (RuntimeException ex) {
            throw new VentaInvalidaException("Datos de venta invalidos: " + ex.getMessage());
        }
    }

    /**
     * Compara dos ventas por fecha y luego por identificador.
     *
     * @param otro otra venta con la cual comparar
     * @return valor negativo, cero o positivo segun el orden natural
     */
    @Override
    public int compareTo(Venta otro) {
        if (otro == null) {
            return 1;
        }
        int cmpFecha = this.fecha.compareTo(otro.fecha);
        if (cmpFecha != 0) {
            return cmpFecha;
        }
        return this.idVenta.compareTo(otro.idVenta);
    }

    /**
     * Dos ventas son iguales cuando comparten el mismo identificador.
     *
     * @param obj objeto a comparar
     * @return {@code true} si ambas representan la misma operacion
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Venta)) {
            return false;
        }
        Venta other = (Venta) obj;
        return this.idVenta != null && this.idVenta.equals(other.idVenta);
    }

    /**
     * Hash coherente con {@link #equals(Object)}.
     *
     * @return codigo hash calculado a partir del identificador
     */
    @Override
    public int hashCode() {
        return Objects.hash(idVenta);
    }

    /**
     * Representacion textual de la operacion, apta para el historial de ventas.
     *
     * @return comprobante resumido de la venta
     */
    @Override
    public String toString() {
        return String.format(
                Locale.US,
                "[%-8s | Fecha: %s] Cliente: %-28s (DNI %-8s) | Unidad: %-45s | Cod: %-8s | Precio: USD %,.2f",
                idVenta,
                fecha,
                nombreCliente,
                dniCliente,
                descripcionVehiculo,
                codigoVehiculo,
                precioVenta
        );
    }
}
