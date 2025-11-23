package Main;

import Viajes.*;
import javafx.stage.Stage;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class AppController {

    private final Stage stage;
    private final SistemaFachada sistema;
    private final NavegadorPantallas navegador;
    private final UIFactory uiFactory;

    // Estado de sesión
    private Usuario usuarioActual;
    private TipoUsuario rolSeleccionado;
    private String origenSeleccionado;
    private String destinoSeleccionado;
    private Ruta rutaActual;

    public AppController(Stage stage) {
        this.stage = stage;
        System.out.println("\n🚀 INICIANDO APLICACIÓN UBER\n");

        this.sistema = new SistemaFachada();
        this.navegador = new NavegadorPantallas(stage);
        this.uiFactory = new UIFactory(this, stage);
        registrarPantallas();

        System.out.println("✅ Aplicación lista\n");
    }

    // ========================================
    // INICIALIZACIÓN
    // ========================================

    private void registrarPantallas() {
        navegador.registrarPantalla(Pantalla.TITULO, () -> uiFactory.crearPantallaTitulo());
        navegador.registrarPantalla(Pantalla.LOGIN_REGISTRO, () -> uiFactory.crearPantallaLoginRegistro());
        navegador.registrarPantalla(Pantalla.SELECCION_TIPO_REGISTRO, () -> uiFactory.crearPantallaSeleccionTipoRegistro());
        navegador.registrarPantalla(Pantalla.REGISTRO_CLIENTE, () -> uiFactory.crearPantallaRegistroCliente());
        navegador.registrarPantalla(Pantalla.REGISTRO_CONDUCTOR, () -> uiFactory.crearPantallaRegistroConductor());
        navegador.registrarPantalla(Pantalla.LOGIN, () -> uiFactory.crearPantallaLogin());
        navegador.registrarPantalla(Pantalla.SELECCION_ROL_LOGIN, () -> uiFactory.crearPantallaSeleccionRolLogin());
        navegador.registrarPantalla(Pantalla.BIENVENIDA_CLIENTE, () -> uiFactory.crearPantallaBienvenidaCliente());
        navegador.registrarPantalla(Pantalla.DASHBOARD_CONDUCTOR, () -> uiFactory.crearPantallaDashboardConductor());
    }

    public void iniciar() {
        navegador.navegarA(Pantalla.TITULO);
    }

    // ========================================
    // NAVEGACIÓN
    // ========================================

    public void navegarA(Pantalla pantalla) {
        navegador.navegarA(pantalla);
    }

    // ========================================
    // OPERACIONES DE AUTENTICACIÓN
    // ========================================

    public ResultadoOperacion registrarCliente(String nombre, String apellido, String dni,
                                               int edad, String contrasena, String gmail) {
        boolean exitoso = sistema.registrarCliente(nombre, apellido, dni, edad, contrasena, gmail);

        if (exitoso) {
            return new ResultadoOperacion(true, "✅ Registro exitoso! Ahora puedes iniciar sesión");
        } else {
            return new ResultadoOperacion(false, "❌ Email inválido o ya registrado (debe ser @gmail.com)");
        }
    }

    public ResultadoOperacion registrarConductor(String nombre, String apellido, String dni,
                                                 int edad, String contrasena, String gmail,
                                                 String modelo, String patente,
                                                 boolean tieneAireParam, int capacidadParam,
                                                 double latitudParam, double longitudParam) {

        // ✅ CAMBIO: Ahora usa los valores recibidos directamente
        boolean exitoso = sistema.registrarConductor(
                nombre, apellido, dni, edad, contrasena, gmail,
                modelo,           // ✅ Usa el modelo recibido
                patente,          // ✅ Usa la patente recibida
                tieneAireParam,   // ✅ Usa el valor de aire recibido
                capacidadParam,   // ✅ Usa la capacidad recibida
                latitudParam,     // ✅ Usa la latitud recibida
                longitudParam     // ✅ Usa la longitud recibida
        );

        if (exitoso) {
            return new ResultadoOperacion(true, "✅ Registro exitoso! Ahora puedes iniciar sesión");
        } else {
            return new ResultadoOperacion(false, "❌ Email inválido o ya registrado (debe ser @gmail.com)");
        }
    }

// ========================================
// NUEVO: MÉTODO PARA OBTENER COORDENADAS DE UNA DIRECCIÓN
// ========================================

    /**
     * Obtiene las coordenadas (lat, lon) de una dirección usando Google Places API
     */
    public CompletableFuture<Coordenadas> obtenerCoordenadas(String direccion) {
        return sistema.obtenerCoordenadasAsync(direccion);
    }

    /**
     * Record para devolver coordenadas
     */
    public record Coordenadas(double latitud, double longitud) {}

    public ResultadoOperacion iniciarSesion(String email, String contrasena) {
        System.out.println("\n🔐 Iniciando sesión...");
        System.out.println("📧 Email: " + email);
        System.out.println("🎭 Rol seleccionado: " + rolSeleccionado);

        if (email == null || email.trim().isEmpty()) {
            return new ResultadoOperacion(false, "⚠️ Debe ingresar un email");
        }

        if (contrasena == null || contrasena.trim().isEmpty()) {
            return new ResultadoOperacion(false, "⚠️ Debe ingresar una contraseña");
        }

        // Intentar login
        ResultadoLogin resultado = sistema.iniciarSesion(email, contrasena);
        System.out.println("🎯 Resultado del login: " + resultado);

        switch (resultado) {
            case CLIENTE_LOGUEADO:
                if (rolSeleccionado == TipoUsuario.CONDUCTOR) {
                    return new ResultadoOperacion(false,
                            "❌ Esta cuenta es de CLIENTE, no de CONDUCTOR.\n" +
                                    "Vuelve y selecciona 'Iniciar como Cliente'");
                }

                usuarioActual = sistema.obtenerUsuario(email);
                navegarA(Pantalla.BIENVENIDA_CLIENTE);
                return new ResultadoOperacion(true, "✅ Bienvenido!");

            case CONDUCTOR_LOGUEADO:
                if (rolSeleccionado == TipoUsuario.CLIENTE) {
                    return new ResultadoOperacion(false,
                            "❌ Esta cuenta es de CONDUCTOR, no de CLIENTE.\n" +
                                    "Vuelve y selecciona 'Iniciar como Conductor'");
                }

                usuarioActual = sistema.obtenerUsuario(email);
                navegarA(Pantalla.DASHBOARD_CONDUCTOR);
                return new ResultadoOperacion(true, "✅ Bienvenido!");

            case USUARIO_NO_ENCONTRADO:
                return new ResultadoOperacion(false, "❌ Usuario no encontrado");

            case CONTRASENA_INCORRECTA:
                return new ResultadoOperacion(false, "❌ Contraseña incorrecta");

            default:
                return new ResultadoOperacion(false, "❌ Error al iniciar sesión");
        }
    }

    public void seleccionarRol(TipoUsuario rol) {
        this.rolSeleccionado = rol;
        System.out.println("✅ Rol seleccionado: " + rol);
    }

    public void cerrarSesion() {
        if (usuarioActual instanceof Conductor conductor) {
            sistema.desactivarConductor(conductor);
        }

        usuarioActual = null;
        rolSeleccionado = null;
        origenSeleccionado = null;
        destinoSeleccionado = null;
        rutaActual = null;

        navegarA(Pantalla.TITULO);
    }

    // ========================================
    // GESTIÓN DE VIAJES
    // ========================================

    public void setOrigen(String origen) {
        this.origenSeleccionado = origen;
    }

    public void setDestino(String destino) {
        this.destinoSeleccionado = destino;
    }

    public String getOrigen() {
        return origenSeleccionado;
    }

    public String getDestino() {
        return destinoSeleccionado;
    }

    public CompletableFuture<List<String>> autocompletarLugar(String texto) {
        return sistema.autocompletarAsync(texto);
    }

    public CompletableFuture<Ruta> calcularRuta() {
        if (origenSeleccionado == null || destinoSeleccionado == null) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Debe seleccionar origen y destino")
            );
        }

        return sistema.calcularRutaAsync(origenSeleccionado, destinoSeleccionado)
                .thenApply(ruta -> {
                    this.rutaActual = ruta;
                    return ruta;
                });
    }

    public SistemaFachada.ResultadoPrecio calcularPrecio(Ruta ruta, TipoViaje tipo) {
        Cliente cliente = getClienteActual();
        if (cliente == null) {
            throw new IllegalStateException("No hay cliente logueado");
        }

        return sistema.calcularPrecioViaje(ruta, cliente, tipo,
                origenSeleccionado, destinoSeleccionado);
    }

    // ✅ MÉTODO ACTUALIZADO: Ahora pasa el destino
    public ResultadoOperacion confirmarViaje(TipoViaje tipo) {
        if (!(usuarioActual instanceof Cliente cliente)) {
            return new ResultadoOperacion(false, "Error: No hay cliente en sesión");
        }

        if (rutaActual == null) {
            return new ResultadoOperacion(false, "Error: No hay ruta calculada");
        }

        // ✅ CAMBIO: Pasar el destino para actualizar ubicación del conductor
        SistemaFachada.ResultadoViaje resultado = sistema.crearViaje(
                rutaActual,
                cliente,
                tipo,
                destinoSeleccionado  // ✅ NUEVO parámetro
        );

        if (resultado.exitoso()) {
            Viaje viaje = resultado.viaje();
            String mensaje = String.format(
                    "🎉 ¡Viaje Confirmado!\nTipo: %s | Conductor: %s\nDistancia: %s | Tiempo: %s\n¡Buen viaje! 🚗",
                    tipo,
                    viaje.getConductor().getNombre(),
                    rutaActual.distanciaTexto(),
                    rutaActual.tiempoTexto()
            );

            origenSeleccionado = null;
            destinoSeleccionado = null;
            rutaActual = null;

            return new ResultadoOperacion(true, mensaje);
        } else {
            return new ResultadoOperacion(false, "❌ " + resultado.mensaje());
        }
    }

    // ========================================
    // GETTERS DE ESTADO
    // ========================================

    public Usuario getUsuarioActual() {
        return usuarioActual;
    }

    public Cliente getClienteActual() {
        return usuarioActual instanceof Cliente ? (Cliente) usuarioActual : null;
    }

    public Conductor getConductorActual() {
        return usuarioActual instanceof Conductor ? (Conductor) usuarioActual : null;
    }

    public Ruta getRutaActual() {
        return rutaActual;
    }

    public Stage getStage() {
        return stage;
    }

    // ========================================
    // LIMPIEZA
    // ========================================

    public void cerrarAplicacion() {
        sistema.cerrarRecursos();
    }

    // ========================================
    // RECORD: RESULTADO DE OPERACIÓN
    // ========================================

    public record ResultadoOperacion(
            boolean exitoso,
            String mensaje
    ) {}
}