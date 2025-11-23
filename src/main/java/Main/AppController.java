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
    private TipoUsuario rolSeleccionado; // ⭐ NUEVO: Guardar qué rol eligió el usuario
    private String origenSeleccionado;
    private String destinoSeleccionado;
    private Ruta rutaActual;

    public AppController(Stage stage) {
        this.stage = stage;
        this.sistema = new SistemaFachada();

        // ✅ DIAGNÓSTICO - ELIMINAR DESPUÉS DE PROBAR
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🧪 TEST DE DIAGNÓSTICO DEL SISTEMA");
        System.out.println("=".repeat(60));

        // Test 1: Registrar usuario de prueba
        System.out.println("\n📝 TEST 1: Registrando usuario de prueba...");
        boolean registrado = sistema.registrarCliente(
                "TestDiag",
                "Usuario",
                "99999999",
                25,
                "test123",
                "testdiag@gmail.com"
        );
        System.out.println("Resultado: " + (registrado ? "✅ REGISTRADO" : "❌ FALLÓ"));

        // Test 2: Verificar que se guardó
        System.out.println("\n🔍 TEST 2: Verificando archivo...");
        Usuario usuarioTest = sistema.obtenerUsuario("testdiag@gmail.com");
        if (usuarioTest != null) {
            System.out.println("✅ Usuario encontrado en memoria:");
            System.out.println("   Nombre: " + usuarioTest.nombreCompleto());
            System.out.println("   Email: " + usuarioTest.getGmail());
            System.out.println("   Contraseña guardada: " + usuarioTest.getContrasena());
        } else {
            System.out.println("❌ Usuario NO encontrado en memoria");
        }

        // Test 3: Intentar login
        System.out.println("\n🔐 TEST 3: Probando login con contraseña correcta...");
        ResultadoLogin resultadoLogin = sistema.iniciarSesion("testdiag@gmail.com", "test123");
        System.out.println("Resultado: " + resultadoLogin);

        System.out.println("\n" + "=".repeat(60));
        System.out.println("FIN DEL DIAGNÓSTICO - Revisa los mensajes arriba ⬆️");
        System.out.println("=".repeat(60) + "\n");
        // FIN DIAGNÓSTICO

        this.navegador = new NavegadorPantallas(stage);
        this.uiFactory = new UIFactory(this, stage);

        registrarPantallas();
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
        // Valores por defecto para el vehículo
        String modeloAuto = "Auto estándar";
        String patenteAuto = "TEMP-" + dni.substring(Math.max(0, dni.length() - 4));
        boolean tieneAire = true;
        int capacidad = 4;

        // Ubicación por defecto: Centro de Rosario
        double latitud = -32.9468;
        double longitud = -60.6393;

        boolean exitoso = sistema.registrarConductor(
                nombre, apellido, dni, edad, contrasena, gmail,
                modeloAuto, patenteAuto, tieneAire, capacidad,
                latitud, longitud
        );

        if (exitoso) {
            return new ResultadoOperacion(true, "✅ Registro exitoso! Ahora puedes iniciar sesión");
        } else {
            return new ResultadoOperacion(false, "❌ Email inválido o ya registrado (debe ser @gmail.com)");
        }
    }

    // ========================================
    // ✅ MÉTODO CORREGIDO: Ahora usa el rol previamente seleccionado
    // ========================================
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
                // ✅ Verificar que el rol seleccionado coincida
                if (rolSeleccionado == TipoUsuario.CONDUCTOR) {
                    return new ResultadoOperacion(false,
                            "❌ Esta cuenta es de CLIENTE, no de CONDUCTOR.\n" +
                                    "Vuelve y selecciona 'Iniciar como Cliente'");
                }

                // Guardar usuario en sesión y navegar
                usuarioActual = sistema.obtenerUsuario(email);
                navegarA(Pantalla.BIENVENIDA_CLIENTE);
                return new ResultadoOperacion(true, "✅ Bienvenido!");

            case CONDUCTOR_LOGUEADO:
                // ✅ Verificar que el rol seleccionado coincida
                if (rolSeleccionado == TipoUsuario.CLIENTE) {
                    return new ResultadoOperacion(false,
                            "❌ Esta cuenta es de CONDUCTOR, no de CLIENTE.\n" +
                                    "Vuelve y selecciona 'Iniciar como Conductor'");
                }

                // Guardar usuario en sesión y navegar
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

    // ========================================
    // ✅ MÉTODO MODIFICADO: Ahora solo guarda el rol, no navega
    // ========================================
    /**
     * Guarda el rol que el usuario seleccionó ANTES de hacer login.
     * El login real se hace en iniciarSesion() después de ingresar credenciales.
     */
    public void seleccionarRol(TipoUsuario rol) {
        this.rolSeleccionado = rol;
        System.out.println("✅ Rol seleccionado: " + rol);
    }

    public void cerrarSesion() {
        if (usuarioActual instanceof Conductor conductor) {
            sistema.desactivarConductor(conductor);
        }

        usuarioActual = null;
        rolSeleccionado = null; // ⭐ Limpiar también el rol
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

    public ResultadoOperacion confirmarViaje(TipoViaje tipo) {
        if (!(usuarioActual instanceof Cliente cliente)) {
            return new ResultadoOperacion(false, "Error: No hay cliente en sesión");
        }

        if (rutaActual == null) {
            return new ResultadoOperacion(false, "Error: No hay ruta calculada");
        }

        SistemaFachada.ResultadoViaje resultado = sistema.crearViaje(rutaActual, cliente, tipo);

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