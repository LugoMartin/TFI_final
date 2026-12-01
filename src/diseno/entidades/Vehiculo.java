package diseno.entidades;

import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.enums.Marca;
import diseno.excepciones.DatosVehiculoInvalidosException;
import diseno.interfaces.IDescriptibleDirectivo;
import java.io.Serializable;
import java.time.Year;
import java.util.Locale;
import java.util.Objects;

/**
 * Clase abstracta que modela la abstraccion general de un Vehiculo dentro del dominio
 * de la Concesionaria Multimarcas.
 * <p>Cumple simultaneamente con:</p>
 * <ul>
 *   <li><b>Esquema Diseno vs. Negocio</b>: ubicada en el paquete {@code diseno} como base abstracta.</li>
 *   <li><b>Patron POJO y JavaBean</b>: posee atributos privados, constructor vacio publico,
 *       constructores parametrizados, metodos accesores ({@code getter}/{@code setter})
 *       e implementa {@link Serializable}.</li>
 *   <li><b>Uso de Wrappers</b>: emplea {@link Integer} para el anio y el kilometraje, y
 *       {@link Double} para el precio de venta.</li>
 *   <li><b>Sobreescritura de metodos esenciales</b>: redefine {@link #equals(Object)},
 *       {@link #hashCode()} y {@link #toString()}, ademas de implementar {@link Comparable}.</li>
 * </ul>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public abstract class Vehiculo implements Serializable, Comparable<Vehiculo>, IDescriptibleDirectivo {

    private static final long serialVersionUID = 1L;

    /** Anio minimo admitido para el registro historico de un vehiculo. */
    public static final Integer ANIO_MINIMO = Integer.valueOf(1950);

    // Remark: Atributos privados encapsulados (JavaBean / POJO) con tipos Enumerativos y Wrappers
    /** Codigo identificatorio unico o patente del vehiculo. */
    private String codigo;
    /** Marca comercial del vehiculo. */
    private Marca marca;
    /** Nombre del modelo comercial. */
    private String modelo;
    /** Anio de fabricacion expresado mediante el Wrapper Integer. */
    private Integer anio;
    /** Color exterior del vehiculo. */
    private Color color;
    /** Condicion comercial (Nuevo 0 Km o Usado). */
    private CondicionVehiculo condicion;
    /** Kilometraje recorrido expresado mediante el Wrapper Integer. */
    private Integer kilometraje;
    /** Precio de venta en dolares expresado mediante el Wrapper Double. */
    private Double precio;

    /**
     * Constructor por defecto sin argumentos requerido por la especificacion JavaBean.
     */
    public Vehiculo() {
        // Remark: Inicializacion neutra por defecto para compatibilidad JavaBean
        this.codigo = "SIN-CODIGO";
        this.marca = Marca.TOYOTA;
        this.modelo = "Generico";
        this.anio = Integer.valueOf(Year.now().getValue());
        this.color = Color.BLANCO;
        this.condicion = CondicionVehiculo.NUEVO;
        this.kilometraje = Integer.valueOf(0);
        this.precio = Double.valueOf(1.0);
    }

    /**
     * Constructor completo de la clase abstracta {@code Vehiculo}.
     *
     * @param codigo      codigo unico interno o patente del vehiculo
     * @param marca       marca del vehiculo ({@link Marca})
     * @param modelo      nombre del modelo comercial
     * @param anio        anio de fabricacion (Wrapper {@link Integer})
     * @param color       color exterior ({@link Color})
     * @param condicion   condicion Nuevo 0 Km o Usado ({@link CondicionVehiculo})
     * @param kilometraje kilometros recorridos (Wrapper {@link Integer})
     * @param precio      precio de lista en dolares/pesos (Wrapper {@link Double})
     * @throws DatosVehiculoInvalidosException si algun parametro incumple las invariantes del dominio
     */
    protected Vehiculo(
            String codigo,
            Marca marca,
            String modelo,
            Integer anio,
            Color color,
            CondicionVehiculo condicion,
            Integer kilometraje,
            Double precio) throws DatosVehiculoInvalidosException {
        setCodigo(codigo);
        setMarca(marca);
        setModelo(modelo);
        setAnio(anio);
        setColor(color);
        validarYAsignarCondicionYKilometraje(condicion, kilometraje);
        setPrecio(precio);
    }

    /**
     * Valida de manera conjunta la coherencia entre la condicion (Nuevo 0 Km vs. Usado)
     * y el kilometraje declarado.
     *
     * @param nuevaCondicion   condicion comercial
     * @param nuevoKilometraje kilometraje en formato Wrapper {@link Integer}
     * @throws DatosVehiculoInvalidosException si un 0 Km tiene kilometraje mayor a 0,
     *                                         o si un usado tiene kilometraje menor o igual a 0
     */
    public final void validarYAsignarCondicionYKilometraje(
            CondicionVehiculo nuevaCondicion,
            Integer nuevoKilometraje) throws DatosVehiculoInvalidosException {
        if (nuevaCondicion == null) {
            throw new DatosVehiculoInvalidosException("La condicion del vehiculo no puede ser nula.");
        }
        if (nuevoKilometraje == null || nuevoKilometraje.intValue() < 0) {
            throw new DatosVehiculoInvalidosException("El kilometraje debe ser un numero entero mayor o igual a 0.");
        }

        // Remark: Regla de negocio central del escenario:
        // Nuevo -> exactamente 0 Km; Usado -> kilometraje recorrido (> 0 Km)
        if (Boolean.TRUE.equals(nuevaCondicion.getEsCeroKilometro()) && nuevoKilometraje.intValue() != 0) {
            throw new DatosVehiculoInvalidosException(
                    "Un vehiculo NUEVO (0 Km) no puede registrar kilometraje recorrido (" + nuevoKilometraje + " Km).");
        }
        if (Boolean.FALSE.equals(nuevaCondicion.getEsCeroKilometro()) && nuevoKilometraje.intValue() <= 0) {
            throw new DatosVehiculoInvalidosException(
                    "Un vehiculo USADO debe registrar un kilometraje recorrido mayor a 0 Km.");
        }

        this.condicion = nuevaCondicion;
        this.kilometraje = nuevoKilometraje;
    }

    /**
     * Metodo abstracto polimorfico que calcula el costo estimado de patentamiento o transferencia
     * segun las caracteristicas particulares de cada subclase de vehiculo.
     *
     * @return monto estimado como Wrapper {@link Double}
     */
    public abstract Double calcularGastoAdministrativo();

    /**
     * Obtiene el codigo identificatorio unico del vehiculo.
     *
     * @return codigo normalizado en mayusculas
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Establece el codigo identificatorio del vehiculo validando que no sea vacio ni contenga separadores CSV.
     *
     * @param codigo identificador o patente
     * @throws DatosVehiculoInvalidosException si el codigo es nulo, vacio o contiene ';'
     */
    public void setCodigo(String codigo) throws DatosVehiculoInvalidosException {
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new DatosVehiculoInvalidosException("El codigo del vehiculo no puede estar vacio.");
        }
        if (codigo.contains(";")) {
            throw new DatosVehiculoInvalidosException("El codigo no puede contener el caracter reservado ';'.");
        }
        this.codigo = codigo.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Obtiene la marca del vehiculo.
     *
     * @return constante {@link Marca}
     */
    public Marca getMarca() {
        return marca;
    }

    /**
     * Asigna la marca del vehiculo.
     *
     * @param marca constante {@link Marca} no nula
     * @throws DatosVehiculoInvalidosException si la marca es nula
     */
    public void setMarca(Marca marca) throws DatosVehiculoInvalidosException {
        if (marca == null) {
            throw new DatosVehiculoInvalidosException("La marca del vehiculo es obligatoria.");
        }
        this.marca = marca;
    }

    /**
     * Obtiene el modelo del vehiculo.
     *
     * @return nombre del modelo
     */
    public String getModelo() {
        return modelo;
    }

    /**
     * Asigna el modelo del vehiculo.
     *
     * @param modelo nombre comercial del modelo
     * @throws DatosVehiculoInvalidosException si el modelo es nulo, vacio o contiene ';'
     */
    public void setModelo(String modelo) throws DatosVehiculoInvalidosException {
        if (modelo == null || modelo.trim().isEmpty()) {
            throw new DatosVehiculoInvalidosException("El modelo del vehiculo no puede estar vacio.");
        }
        if (modelo.contains(";")) {
            throw new DatosVehiculoInvalidosException("El modelo no puede contener el caracter reservado ';'.");
        }
        this.modelo = modelo.trim();
    }

    /**
     * Obtiene el anio de fabricacion como Wrapper {@link Integer}.
     *
     * @return anio del vehiculo
     */
    public Integer getAnio() {
        return anio;
    }

    /**
     * Establece el anio de fabricacion validando un rango logico.
     *
     * @param anio anio como Wrapper {@link Integer}
     * @throws DatosVehiculoInvalidosException si el anio es nulo o fuera del rango permitido
     */
    public void setAnio(Integer anio) throws DatosVehiculoInvalidosException {
        Integer anioMaximo = Integer.valueOf(Year.now().getValue() + 1);
        if (anio == null || anio.compareTo(ANIO_MINIMO) < 0 || anio.compareTo(anioMaximo) > 0) {
            throw new DatosVehiculoInvalidosException(
                    "El anio de fabricacion debe estar comprendido entre " + ANIO_MINIMO + " y " + anioMaximo + ".");
        }
        this.anio = anio;
    }

    /**
     * Obtiene el color del vehiculo.
     *
     * @return constante {@link Color}
     */
    public Color getColor() {
        return color;
    }

    /**
     * Asigna el color del vehiculo.
     *
     * @param color constante {@link Color}
     * @throws DatosVehiculoInvalidosException si el color es nulo
     */
    public void setColor(Color color) throws DatosVehiculoInvalidosException {
        if (color == null) {
            throw new DatosVehiculoInvalidosException("El color del vehiculo es obligatorio.");
        }
        this.color = color;
    }

    /**
     * Obtiene la condicion comercial del vehiculo (Nuevo 0 Km o Usado).
     *
     * @return constante {@link CondicionVehiculo}
     */
    public CondicionVehiculo getCondicion() {
        return condicion;
    }

    /**
     * Asigna la condicion del vehiculo ajustando o validando el kilometraje.
     *
     * @param condicion constante {@link CondicionVehiculo}
     * @throws DatosVehiculoInvalidosException si la condicion es nula
     */
    public void setCondicion(CondicionVehiculo condicion) throws DatosVehiculoInvalidosException {
        if (condicion == null) {
            throw new DatosVehiculoInvalidosException("La condicion del vehiculo no puede ser nula.");
        }
        this.condicion = condicion;
        if (Boolean.TRUE.equals(condicion.getEsCeroKilometro())) {
            this.kilometraje = Integer.valueOf(0);
        } else if (this.kilometraje == null || this.kilometraje.intValue() == 0) {
            this.kilometraje = Integer.valueOf(1);
        }
    }

    /**
     * Obtiene el kilometraje recorrido como Wrapper {@link Integer}.
     *
     * @return kilometraje en kilometros
     */
    public Integer getKilometraje() {
        return kilometraje;
    }

    /**
     * Asigna el kilometraje verificando la coherencia con la condicion actual.
     *
     * @param kilometraje kilometros recorridos como Wrapper {@link Integer}
     * @throws DatosVehiculoInvalidosException si el kilometraje contradice la condicion Nuevo/Usado
     */
    public void setKilometraje(Integer kilometraje) throws DatosVehiculoInvalidosException {
        validarYAsignarCondicionYKilometraje(this.condicion, kilometraje);
    }

    /**
     * Obtiene el precio del vehiculo como Wrapper {@link Double}.
     *
     * @return precio del vehiculo
     */
    public Double getPrecio() {
        return precio;
    }

    /**
     * Asigna el precio de venta validando que sea positivo.
     *
     * @param precio valor monetario positivo como Wrapper {@link Double}
     * @throws DatosVehiculoInvalidosException si el precio es nulo, NaN o menor/igual a cero
     */
    public void setPrecio(Double precio) throws DatosVehiculoInvalidosException {
        if (precio == null || precio.isNaN() || precio.doubleValue() <= 0.0) {
            throw new DatosVehiculoInvalidosException("El precio del vehiculo debe ser un valor mayor a cero.");
        }
        this.precio = precio;
    }

    /**
     * Implementacion del contrato {@link IDescriptibleDirectivo#obtenerFichaDirectivo()}.
     * Presenta exactamente los atributos solicitados por los directivos:
     * Marca, Modelo, Anio, Color y Carroceria (o Tipo de Motocicleta), junto a su condicion.
     *
     * @return resumen ejecutivo del vehiculo
     */
    @Override
    public String obtenerFichaDirectivo() {
        String detalleKm = Boolean.TRUE.equals(condicion.getEsCeroKilometro())
                ? "0 Km (Nuevo)"
                : String.format(Locale.US, "Usado (%,d Km)", kilometraje);

        return String.format(
                Locale.US,
                "[%-11s | Cod: %-8s] Marca: %-12s | Modelo: %-15s | Anio: %4d | Color: %-15s | Carroceria/Tipo: %-22s | Estado: %-18s | Precio: USD %,.2f",
                obtenerTipoVehiculo(),
                codigo,
                marca.getNombreMostrar(),
                modelo,
                anio,
                color.getDescripcion(),
                obtenerDetalleCarroceriaOTipo(),
                detalleKm,
                precio
        );
    }

    /**
     * Compara dos vehiculos por marca, modelo y codigo para su ordenamiento natural en colecciones.
     *
     * @param otro otro vehiculo con el cual comparar
     * @return valor negativo, cero o positivo segun el orden natural
     */
    @Override
    public int compareTo(Vehiculo otro) {
        if (otro == null) {
            return 1;
        }
        int cmpMarca = this.marca.getNombreMostrar().compareToIgnoreCase(otro.marca.getNombreMostrar());
        if (cmpMarca != 0) {
            return cmpMarca;
        }
        int cmpModelo = this.modelo.compareToIgnoreCase(otro.modelo);
        if (cmpModelo != 0) {
            return cmpModelo;
        }
        return this.codigo.compareToIgnoreCase(otro.codigo);
    }

    /**
     * Sobreescritura de {@code equals}: dos vehiculos se consideran iguales si poseen
     * el mismo codigo identificatorio normalizado (sin importar mayusculas/minusculas).
     *
     * @param obj objeto a comparar
     * @return {@code true} si ambos representan el mismo codigo de vehiculo
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Vehiculo)) {
            return false;
        }
        Vehiculo other = (Vehiculo) obj;
        if (this.codigo == null || other.codigo == null) {
            return false;
        }
        return this.codigo.equalsIgnoreCase(other.codigo);
    }

    /**
     * Sobreescritura de {@code hashCode} en estricta correspondencia con {@link #equals(Object)}.
     *
     * @return codigo hash calculado a partir del identificador en mayusculas
     */
    @Override
    public int hashCode() {
        return Objects.hash(codigo == null ? null : codigo.toUpperCase(Locale.ROOT));
    }

    /**
     * Sobreescritura de {@code toString} que expone la informacion completa del vehiculo.
     *
     * @return representacion textual del vehiculo
     */
    @Override
    public String toString() {
        return obtenerFichaDirectivo();
    }
}
