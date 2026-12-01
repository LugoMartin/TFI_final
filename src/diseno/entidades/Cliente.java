package diseno.entidades;

import diseno.excepciones.DatosClienteInvalidosException;
import java.io.Serializable;
import java.util.Locale;
import java.util.Objects;

/**
 * Entidad que modela a un cliente de la Concesionaria Multimarcas, ya sea comprador
 * de una unidad o particular que entrega un usado como parte de pago.
 * <p>Cumple el esquema <b>Diseno vs. Negocio</b> (paquete {@code diseno}) y el patron
 * <b>JavaBean / POJO</b>: atributos privados, constructor vacio publico, constructores
 * parametrizados, metodos accesores, {@link Serializable} y sobreescritura de
 * {@link #equals(Object)}, {@link #hashCode()} y {@link #toString()}.</p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class Cliente implements Serializable, Comparable<Cliente> {

    private static final long serialVersionUID = 1L;

    /** Cantidad minima de digitos admitida para el DNI. */
    public static final Integer DIGITOS_MINIMOS_DNI = Integer.valueOf(7);

    /** Cantidad maxima de digitos admitida para el DNI. */
    public static final Integer DIGITOS_MAXIMOS_DNI = Integer.valueOf(8);

    /** Documento nacional de identidad normalizado (solo digitos, clave unica). */
    private String dni;
    /** Nombre de pila del cliente. */
    private String nombre;
    /** Apellido del cliente. */
    private String apellido;
    /** Telefono de contacto normalizado. */
    private String telefono;
    /** Correo electronico de contacto. */
    private String email;
    /** Direccion declarada por el cliente. */
    private String direccion;

    /**
     * Constructor por defecto sin argumentos requerido por la especificacion JavaBean.
     */
    public Cliente() {
        // Remark: Inicializacion neutra por defecto para compatibilidad JavaBean
        this.dni = "00000000";
        this.nombre = "Sin-Nombre";
        this.apellido = "Sin-Apellido";
        this.telefono = "000000000";
        this.email = "sin-dato@correo.com";
        this.direccion = "Sin-Direccion";
    }

    /**
     * Constructor completo de un cliente.
     *
     * @param dni       documento nacional de identidad (se normaliza a solo digitos)
     * @param nombre    nombre de pila
     * @param apellido  apellido
     * @param telefono  telefono de contacto
     * @param email     correo electronico de contacto
     * @param direccion direccion declarada
     * @throws DatosClienteInvalidosException si algun dato incumple las invariantes del dominio
     */
    public Cliente(String dni, String nombre, String apellido, String telefono, String email, String direccion)
            throws DatosClienteInvalidosException {
        setDni(dni);
        setNombre(nombre);
        setApellido(apellido);
        setTelefono(telefono);
        setEmail(email);
        setDireccion(direccion);
    }

    /**
     * Obtiene el DNI normalizado del cliente.
     *
     * @return DNI compuesto unicamente por digitos
     */
    public String getDni() {
        return dni;
    }

    /**
     * Establece el DNI del cliente admitiendo puntos y espacios como separadores,
     * normalizando el valor a solo digitos.
     *
     * @param dni documento nacional de identidad
     * @throws DatosClienteInvalidosException si el DNI no posee entre 7 y 8 digitos
     */
    public void setDni(String dni) throws DatosClienteInvalidosException {
        if (dni == null || dni.trim().isEmpty()) {
            throw new DatosClienteInvalidosException("El DNI del cliente no puede estar vacio.");
        }
        String normalizado = dni.trim().replace(".", "").replace(" ", "").replace("-", "");
        if (normalizado.contains(";")) {
            throw new DatosClienteInvalidosException("El DNI no puede contener el caracter reservado ';'.");
        }
        if (!normalizado.matches("\\d{" + DIGITOS_MINIMOS_DNI + "," + DIGITOS_MAXIMOS_DNI + "}")) {
            throw new DatosClienteInvalidosException(
                    "El DNI debe contener entre " + DIGITOS_MINIMOS_DNI + " y " + DIGITOS_MAXIMOS_DNI
                            + " digitos numericos.");
        }
        this.dni = normalizado;
    }

    /**
     * Obtiene el nombre de pila del cliente.
     *
     * @return nombre
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Establece el nombre de pila del cliente.
     *
     * @param nombre nombre no vacio
     * @throws DatosClienteInvalidosException si el nombre es nulo, vacio o contiene ';'
     */
    public void setNombre(String nombre) throws DatosClienteInvalidosException {
        this.nombre = validarTextoObligatorio(nombre, "El nombre del cliente");
    }

    /**
     * Obtiene el apellido del cliente.
     *
     * @return apellido
     */
    public String getApellido() {
        return apellido;
    }

    /**
     * Establece el apellido del cliente.
     *
     * @param apellido apellido no vacio
     * @throws DatosClienteInvalidosException si el apellido es nulo, vacio o contiene ';'
     */
    public void setApellido(String apellido) throws DatosClienteInvalidosException {
        this.apellido = validarTextoObligatorio(apellido, "El apellido del cliente");
    }

    /**
     * Obtiene el telefono de contacto del cliente.
     *
     * @return telefono
     */
    public String getTelefono() {
        return telefono;
    }

    /**
     * Establece el telefono de contacto admitiendo espacios, guiones, parentesis y el prefijo '+' .
     *
     * @param telefono telefono de contacto
     * @throws DatosClienteInvalidosException si el telefono no posee entre 6 y 15 digitos
     */
    public void setTelefono(String telefono) throws DatosClienteInvalidosException {
        if (telefono == null || telefono.trim().isEmpty()) {
            throw new DatosClienteInvalidosException("El telefono del cliente no puede estar vacio.");
        }
        String valor = telefono.trim();
        if (valor.contains(";")) {
            throw new DatosClienteInvalidosException("El telefono no puede contener el caracter reservado ';'.");
        }
        String soloDigitos = valor.replaceAll("[^0-9]", "");
        if (soloDigitos.length() < 6 || soloDigitos.length() > 15) {
            throw new DatosClienteInvalidosException(
                    "El telefono debe contener entre 6 y 15 digitos numericos.");
        }
        this.telefono = valor;
    }

    /**
     * Obtiene el correo electronico del cliente.
     *
     * @return email
     */
    public String getEmail() {
        return email;
    }

    /**
     * Establece el correo electronico validando su forma basica (usuario@dominio.ext).
     *
     * @param email correo electronico de contacto
     * @throws DatosClienteInvalidosException si el correo no respeta el formato esperado
     */
    public void setEmail(String email) throws DatosClienteInvalidosException {
        if (email == null || email.trim().isEmpty()) {
            throw new DatosClienteInvalidosException("El email del cliente no puede estar vacio.");
        }
        String valor = email.trim();
        if (valor.contains(";")) {
            throw new DatosClienteInvalidosException("El email no puede contener el caracter reservado ';'.");
        }
        if (!valor.matches("^[^@\\s;]+@[^@\\s;]+\\.[A-Za-z]{2,}$")) {
            throw new DatosClienteInvalidosException(
                    "El email '" + valor + "' no respeta el formato esperado (ejemplo: nombre@dominio.com).");
        }
        this.email = valor;
    }

    /**
     * Obtiene la direccion declarada por el cliente.
     *
     * @return direccion
     */
    public String getDireccion() {
        return direccion;
    }

    /**
     * Establece la direccion declarada por el cliente.
     *
     * @param direccion direccion no vacia
     * @throws DatosClienteInvalidosException si la direccion es nula, vacia o contiene ';'
     */
    public void setDireccion(String direccion) throws DatosClienteInvalidosException {
        this.direccion = validarTextoObligatorio(direccion, "La direccion del cliente");
    }

    /**
     * Devuelve el nombre completo en formato "Apellido, Nombre" para informes y comprobantes.
     *
     * @return nombre completo ordenado por apellido
     */
    public String obtenerApellidoNombre() {
        return apellido + ", " + nombre;
    }

    /**
     * Valida un texto obligatorio y rechaza el caracter separador de archivos.
     *
     * @param valor   texto a validar
     * @param etiqueta nombre del campo para el mensaje de error
     * @return texto sin espacios extremos
     * @throws DatosClienteInvalidosException si el texto es nulo, vacio o contiene ';'
     */
    private String validarTextoObligatorio(String valor, String etiqueta) throws DatosClienteInvalidosException {
        if (valor == null || valor.trim().isEmpty()) {
            throw new DatosClienteInvalidosException(etiqueta + " no puede estar vacio.");
        }
        if (valor.contains(";")) {
            throw new DatosClienteInvalidosException(
                    etiqueta + " no puede contener el caracter reservado ';'.");
        }
        return valor.trim();
    }

    /**
     * Serializa el cliente en una linea CSV para su almacenamiento en archivo.
     *
     * @return registro separado por punto y coma ({@code ;})
     */
    public String aRegistroArchivo() {
        return dni + ";" + nombre + ";" + apellido + ";" + telefono + ";" + email + ";" + direccion;
    }

    /**
     * Reconstruye un cliente a partir de una linea CSV.
     *
     * @param linea registro separado por punto y coma
     * @return instancia de {@link Cliente} validada
     * @throws DatosClienteInvalidosException si la cantidad de campos o los valores son invalidos
     */
    public static Cliente desdeRegistroArchivo(String linea) throws DatosClienteInvalidosException {
        if (linea == null) {
            throw new DatosClienteInvalidosException("El registro de cliente no puede ser nulo.");
        }
        String[] campos = linea.split(";");
        if (campos.length != 6) {
            throw new DatosClienteInvalidosException(
                    "Formato invalido de cliente: se esperaban 6 columnas y se encontraron " + campos.length + ".");
        }
        return new Cliente(
                campos[0].trim(),
                campos[1].trim(),
                campos[2].trim(),
                campos[3].trim(),
                campos[4].trim(),
                campos[5].trim()
        );
    }

    /**
     * Compara dos clientes por apellido, nombre y DNI para su ordenamiento natural.
     *
     * @param otro otro cliente con el cual comparar
     * @return valor negativo, cero o positivo segun el orden natural
     */
    @Override
    public int compareTo(Cliente otro) {
        if (otro == null) {
            return 1;
        }
        int cmpApellido = this.apellido.compareToIgnoreCase(otro.apellido);
        if (cmpApellido != 0) {
            return cmpApellido;
        }
        int cmpNombre = this.nombre.compareToIgnoreCase(otro.nombre);
        if (cmpNombre != 0) {
            return cmpNombre;
        }
        return this.dni.compareTo(otro.dni);
    }

    /**
     * Dos clientes son iguales cuando comparten el mismo DNI normalizado.
     *
     * @param obj objeto a comparar
     * @return {@code true} si ambos representan el mismo documento
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Cliente)) {
            return false;
        }
        Cliente other = (Cliente) obj;
        return this.dni != null && this.dni.equals(other.dni);
    }

    /**
     * Hash coherente con {@link #equals(Object)}.
     *
     * @return codigo hash calculado a partir del DNI
     */
    @Override
    public int hashCode() {
        return Objects.hash(dni);
    }

    /**
     * Representacion textual completa del cliente.
     *
     * @return ficha del cliente
     */
    @Override
    public String toString() {
        return String.format(
                Locale.US,
                "[DNI: %-8s] Cliente: %-28s | Tel: %-15s | Email: %-28s | Direccion: %s",
                dni,
                obtenerApellidoNombre(),
                telefono,
                email,
                direccion
        );
    }
}
