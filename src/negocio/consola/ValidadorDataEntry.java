package negocio.consola;

import diseno.entidades.Vehiculo;
import diseno.enums.Color;
import diseno.enums.CondicionVehiculo;
import diseno.enums.Marca;
import diseno.enums.TipoCarroceria;
import diseno.enums.TipoMotocicleta;
import diseno.excepciones.DatosVehiculoInvalidosException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import negocio.vehiculos.Automovil;
import negocio.vehiculos.Camioneta;
import negocio.vehiculos.Motocicleta;

/**
 * Componente utilitario del paquete {@code negocio} especializado en los controles
 * de entrada de datos por consola ("data-entry").
 * <p>
 * Garantiza que cada dato solicitado al operador sea validado sintactica y semanticamente
 * antes de construir o modificar objetos del dominio, empleando clases Wrapper
 * ({@link Integer}, {@link Double}, {@link Boolean}, {@link Character}) y manejo
 * controlado de excepciones.
 * </p>
 *
 * @author Concesionaria Multimarcas TFI
 * @version 1.0
 */
public class ValidadorDataEntry {

    private final Scanner scanner;

    /**
     * Construye el validador de entradas vinculandolo al flujo de lectura de consola.
     *
     * @param scanner instancia de {@link Scanner} activa
     */
    public ValidadorDataEntry(Scanner scanner) {
        this.scanner = scanner;
    }

    /**
     * Solicita al usuario una cadena de texto obligatoria, impidiendo entradas vacias
     * o que contengan el caracter separador de archivos ({@code ;}).
     *
     * @param mensajePrompt mensaje de solicitud a mostrar por consola
     * @return cadena validada y sin espacios extremos
     */
    public String leerTextoObligatorio(String mensajePrompt) {
        while (true) {
            System.out.print(mensajePrompt);
            if (!scanner.hasNextLine()) {
                return "SIN-DATO";
            }
            String entrada = scanner.nextLine().trim();
            if (entrada.isEmpty()) {
                System.out.println("  [Error Data-Entry] El campo es obligatorio y no puede quedar vacio.");
                continue;
            }
            if (entrada.contains(";")) {
                System.out.println("  [Error Data-Entry] El texto no puede contener el caracter reservado ';'.");
                continue;
            }
            return entrada;
        }
    }

    /**
     * Solicita un numero entero dentro de un rango cerrado {@code [minimo, maximo]},
     * retornando el resultado como un objeto Wrapper {@link Integer}.
     *
     * @param mensajePrompt mensaje de solicitud por consola
     * @param minimo        valor minimo permitido (Wrapper {@link Integer})
     * @param maximo        valor maximo permitido (Wrapper {@link Integer})
     * @return valor entero validado como {@link Integer}
     */
    public Integer leerEnteroEnRango(String mensajePrompt, Integer minimo, Integer maximo) {
        while (true) {
            System.out.print(mensajePrompt);
            if (!scanner.hasNextLine()) {
                return minimo;
            }
            String entrada = scanner.nextLine().trim();
            try {
                // Remark: Uso explicito de Integer.valueOf() (Wrapper) para conversion y validacion
                Integer valor = Integer.valueOf(entrada);
                if (valor.compareTo(minimo) < 0 || valor.compareTo(maximo) > 0) {
                    System.out.println("  [Error Data-Entry] Debe ingresar un numero entero entre "
                            + minimo + " y " + maximo + ".");
                    continue;
                }
                return valor;
            } catch (NumberFormatException ex) {
                System.out.println("  [Error Data-Entry] Entrada invalida ('" + entrada
                        + "'). Ingrese unicamente digitos enteros.");
            }
        }
    }

    /**
     * Solicita un numero decimal dentro de un rango {@code [minimo, maximo]},
     * retornando el resultado como un objeto Wrapper {@link Double}.
     *
     * @param mensajePrompt mensaje de solicitud por consola
     * @param minimo        valor minimo permitido (Wrapper {@link Double})
     * @param maximo        valor maximo permitido (Wrapper {@link Double})
     * @return valor decimal validado como {@link Double}
     */
    public Double leerDecimalEnRango(String mensajePrompt, Double minimo, Double maximo) {
        while (true) {
            System.out.print(mensajePrompt);
            if (!scanner.hasNextLine()) {
                return minimo;
            }
            String entrada = scanner.nextLine().trim().replace(',', '.');
            try {
                // Remark: Uso explicito de Double.valueOf() (Wrapper)
                Double valor = Double.valueOf(entrada);
                if (valor.isNaN() || valor.compareTo(minimo) < 0 || valor.compareTo(maximo) > 0) {
                    System.out.println("  [Error Data-Entry] Debe ingresar un valor numerico entre "
                            + minimo + " y " + maximo + ".");
                    continue;
                }
                return valor;
            } catch (NumberFormatException ex) {
                System.out.println("  [Error Data-Entry] Valor numerico invalido ('" + entrada
                        + "'). Ejemplo valido: 25000.50");
            }
        }
    }

    /**
     * Solicita una confirmacion logica Si/No (S/N) y la devuelve como un objeto Wrapper {@link Boolean}.
     *
     * @param mensajePrompt pregunta a presentar al usuario
     * @return {@code Boolean.TRUE} si respondio afirmativamente; {@code Boolean.FALSE} si respondio negativamente
     */
    public Boolean leerConfirmacionSiNo(String mensajePrompt) {
        while (true) {
            System.out.print(mensajePrompt + " (S/N): ");
            if (!scanner.hasNextLine()) {
                return Boolean.FALSE;
            }
            String entrada = scanner.nextLine().trim();
            if (entrada.isEmpty()) {
                System.out.println("  [Error Data-Entry] Ingrese 'S' para Si o 'N' para No.");
                continue;
            }
            // Remark: Uso del Wrapper Character para normalizar la inicial ingresada
            Character inicial = Character.valueOf(Character.toUpperCase(entrada.charAt(0)));
            if (inicial.equals(Character.valueOf('S')) || entrada.equalsIgnoreCase("SI")) {
                return Boolean.TRUE;
            }
            if (inicial.equals(Character.valueOf('N')) || entrada.equalsIgnoreCase("NO")) {
                return Boolean.FALSE;
            }
            System.out.println("  [Error Data-Entry] Respuesta no reconocida. Ingrese 'S' (Si) o 'N' (No).");
        }
    }

    /**
     * Presenta el listado numerado de marcas y solicita seleccionar una valida.
     *
     * @return constante {@link Marca} seleccionada
     */
    public Marca seleccionarMarca() {
        Marca[] marcas = Marca.values();
        System.out.println("  --- Marcas Disponibles ---");
        for (int i = 0; i < marcas.length; i++) {
            System.out.printf("   %2d) %-14s (%s)%n", Integer.valueOf(i + 1),
                    marcas[i].getNombreMostrar(), marcas[i].getPaisOrigen());
        }
        while (true) {
            System.out.print("  Seleccione Marca (numero o nombre): ");
            if (!scanner.hasNextLine()) {
                return Marca.TOYOTA;
            }
            String entrada = scanner.nextLine();
            try {
                return Marca.desdeTextoOIndice(entrada);
            } catch (DatosVehiculoInvalidosException ex) {
                System.out.println("  [Error Data-Entry] " + ex.getMessage());
            }
        }
    }

    /**
     * Presenta el listado numerado de colores y solicita seleccionar uno valido.
     *
     * @return constante {@link Color} seleccionada
     */
    public Color seleccionarColor() {
        Color[] colores = Color.values();
        System.out.println("  --- Colores Disponibles ---");
        for (int i = 0; i < colores.length; i++) {
            System.out.printf("   %2d) %s%n", Integer.valueOf(i + 1), colores[i].getDescripcion());
        }
        while (true) {
            System.out.print("  Seleccione Color (numero o nombre): ");
            if (!scanner.hasNextLine()) {
                return Color.BLANCO;
            }
            String entrada = scanner.nextLine();
            try {
                return Color.desdeTextoOIndice(entrada);
            } catch (DatosVehiculoInvalidosException ex) {
                System.out.println("  [Error Data-Entry] " + ex.getMessage());
            }
        }
    }

    /**
     * Presenta las condiciones comerciales (Nuevo 0 Km / Usado) y retorna la elegida.
     *
     * @return constante {@link CondicionVehiculo}
     */
    public CondicionVehiculo seleccionarCondicion() {
        CondicionVehiculo[] condiciones = CondicionVehiculo.values();
        System.out.println("  --- Condicion del Vehiculo ---");
        for (int i = 0; i < condiciones.length; i++) {
            System.out.printf("   %2d) %s%n", Integer.valueOf(i + 1), condiciones[i].getEtiqueta());
        }
        while (true) {
            System.out.print("  Seleccione Condicion (1=Nuevo 0 Km, 2=Usado): ");
            if (!scanner.hasNextLine()) {
                return CondicionVehiculo.NUEVO;
            }
            String entrada = scanner.nextLine();
            try {
                return CondicionVehiculo.desdeTextoOIndice(entrada);
            } catch (DatosVehiculoInvalidosException ex) {
                System.out.println("  [Error Data-Entry] " + ex.getMessage());
            }
        }
    }

    /**
     * Presenta unicamente las carrocerias compatibles con Automovil o con Camioneta
     * y valida la seleccion del operador.
     *
     * @param esParaAutomovil {@code Boolean.TRUE} si es para Automovil; {@code Boolean.FALSE} si es para Camioneta
     * @return constante {@link TipoCarroceria} compatible
     */
    public TipoCarroceria seleccionarCarroceriaCompatible(Boolean esParaAutomovil) {
        List<TipoCarroceria> compatibles = new ArrayList<>();
        for (TipoCarroceria tc : TipoCarroceria.values()) {
            boolean aplica = Boolean.TRUE.equals(esParaAutomovil)
                    ? Boolean.TRUE.equals(tc.getAptoAutomovil())
                    : Boolean.TRUE.equals(tc.getAptoCamioneta());
            if (aplica) {
                compatibles.add(tc);
            }
        }

        String categoria = Boolean.TRUE.equals(esParaAutomovil) ? "Automovil" : "Camioneta";
        System.out.println("  --- Tipos de Carroceria para " + categoria + " ---");
        for (int i = 0; i < compatibles.size(); i++) {
            System.out.printf("   %2d) %s%n", Integer.valueOf(i + 1), compatibles.get(i).getDescripcion());
        }

        Integer opcion = leerEnteroEnRango(
                "  Seleccione el numero de carroceria (1-" + compatibles.size() + "): ",
                Integer.valueOf(1),
                Integer.valueOf(compatibles.size())
        );
        return compatibles.get(opcion.intValue() - 1);
    }

    /**
     * Presenta los tipos de motocicleta disponibles y valida la seleccion del operador.
     *
     * @return constante {@link TipoMotocicleta} seleccionada
     */
    public TipoMotocicleta seleccionarTipoMotocicleta() {
        TipoMotocicleta[] tipos = TipoMotocicleta.values();
        System.out.println("  --- Tipos de Motocicleta Disponibles ---");
        for (int i = 0; i < tipos.length; i++) {
            System.out.printf("   %2d) %s%n", Integer.valueOf(i + 1), tipos[i].getDescripcion());
        }
        while (true) {
            System.out.print("  Seleccione Tipo de Motocicleta (numero o nombre): ");
            if (!scanner.hasNextLine()) {
                return TipoMotocicleta.STREET;
            }
            String entrada = scanner.nextLine();
            try {
                return TipoMotocicleta.desdeTextoOIndice(entrada);
            } catch (DatosVehiculoInvalidosException ex) {
                System.out.println("  [Error Data-Entry] " + ex.getMessage());
            }
        }
    }
}
