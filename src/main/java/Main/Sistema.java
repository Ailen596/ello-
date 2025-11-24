package Main;

import Viajes.Viaje;
import Viajes.TipoViaje;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class Sistema {

    private static final String ARCHIVO_VIAJES = "viajes.json";

    // DEPENDENCIAS
    private GestorUsuarios gestorUsuarios;
    private List<Viaje> viajes;
    private ObjectMapper objectMapper;
    private ServicioConductorCercano servicioConductorCercano; // ✅ NUEVO

    // CONSTRUCTOR
    public Sistema(GestorUsuarios gestorUsuarios) {
        this.gestorUsuarios = gestorUsuarios;
        this.objectMapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
        this.servicioConductorCercano = new ServicioConductorCercano(); // ✅ NUEVO
        this.viajes = cargarViajes();
    }

    // ========================================
    // FACHADA DE LOGIN - CON VALIDACIÓN DE CONTRASEÑA
    // ========================================
    public ResultadoLogin iniciarSesionYActivar(String email, String contrasena) {
        var resultadoBusqueda = gestorUsuarios.iniciarSesion(email);

        if (resultadoBusqueda.isEmpty()) {
            System.out.println("❌ Usuario no encontrado: " + email);
            return ResultadoLogin.USUARIO_NO_ENCONTRADO;
        }

        Usuario usuario = resultadoBusqueda.get();

        if (!usuario.getContrasena().equals(contrasena)) {
            System.out.println("❌ Contraseña incorrecta para: " + email);
            return ResultadoLogin.CONTRASENA_INCORRECTA;
        }

        System.out.println("✅ Login exitoso: " + email);

        if (usuario instanceof Conductor conductor) {
            activarConductor(conductor);
            return ResultadoLogin.CONDUCTOR_LOGUEADO;
        }

        if (usuario instanceof Cliente) {
            return ResultadoLogin.CLIENTE_LOGUEADO;
        }

        return ResultadoLogin.ERROR_GENERAL;
    }

    // ========================================
    // LÓGICA DE NEGOCIO DEL CONDUCTOR
    // ========================================

    public void activarConductor(Conductor conductor) {
        if (conductor != null) {
            conductor.setDisponible(true);
            gestorUsuarios.guardarUsuarios();
            System.out.println("✅ Conductor activado: " + conductor.nombreCompleto());
        }
    }

    public void desactivarConductor(Conductor conductor) {
        if (conductor != null) {
            conductor.setDisponible(false);
            gestorUsuarios.guardarUsuarios();
            System.out.println("⚠️ Conductor desactivado: " + conductor.nombreCompleto());
        }
    }

    // ========================================
    // ✅ MEJORADO: OBTENER CONDUCTOR DISPONIBLE CON STREAMS
    // ========================================

    /**
     * Obtiene el conductor disponible más cercano al cliente.
     * Usa ServicioConductorCercano con Java Streams.
     *
     * @param ubicacionCliente Ubicación del cliente (opcional)
     * @return Conductor asignado o null si no hay disponibles
     */
    public Conductor obtenerConductorDisponible(Conductor.Coordenada ubicacionCliente) {
        List<Conductor> disponibles = gestorUsuarios.obtenerConductoresDisponibles();

        if (disponibles.isEmpty()) {
            System.out.println("❌ No hay conductores disponibles");
            return null;
        }

        // Si no hay ubicación del cliente, usar ubicación por defecto (centro de Rosario)
        Conductor.Coordenada ubicacion = ubicacionCliente != null
                ? ubicacionCliente
                : new Conductor.Coordenada(-32.9468, -60.6393);

        // DEBUG: Mostrar información detallada
        servicioConductorCercano.debugConductores(disponibles, ubicacion);

        // Buscar conductor más cercano usando Streams
        Optional<Conductor> conductorOpt = servicioConductorCercano
                .encontrarMasCercano(disponibles, ubicacion);

        if (conductorOpt.isPresent()) {
            Conductor seleccionado = conductorOpt.get();
            double distancia = seleccionado.distanciaA(ubicacion);

            System.out.println("✅ Conductor asignado: " + seleccionado.nombreCompleto());
            System.out.println("   📍 Distancia al cliente: " + String.format("%.2f km", distancia));
            System.out.println("   🚗 Auto: " + seleccionado.getModeloAuto());
            System.out.println("   📍 Ubicación actual: " + seleccionado.getUbicacion());

            return seleccionado;
        }

        System.out.println("❌ No se pudo asignar conductor");
        return null;
    }

    /**
     * Sobrecarga del método anterior para mantener compatibilidad.
     * Si no se pasa ubicación, usa el centro de Rosario.
     */
    public Conductor obtenerConductorDisponible() {
        return obtenerConductorDisponible(null);
    }

    /**
     * ✅ NUEVO: Obtiene conductor cercano para un tipo de viaje específico
     * Usa preferencia por premium si el viaje es Lujo
     */
    public Conductor obtenerConductorParaViaje(Conductor.Coordenada ubicacionCliente,
                                               TipoViaje tipoViaje) {
        List<Conductor> disponibles = gestorUsuarios.obtenerConductoresDisponibles();

        if (disponibles.isEmpty()) {
            return null;
        }

        Conductor.Coordenada ubicacion = ubicacionCliente != null
                ? ubicacionCliente
                : new Conductor.Coordenada(-32.9468, -60.6393);

        // Si es viaje de lujo, preferir conductores premium
        boolean preferirPremium = (tipoViaje == TipoViaje.Lujo);

        Optional<Conductor> conductorOpt = servicioConductorCercano
                .encontrarConPreferencia(disponibles, ubicacion, preferirPremium);

        return conductorOpt.orElse(null);
    }

    /**
     * ✅ NUEVO: Obtiene estadísticas de conductores disponibles
     */
    public ServicioConductorCercano.EstadisticasConductores obtenerEstadisticasConductores(
            Conductor.Coordenada ubicacionCliente) {

        List<Conductor> disponibles = gestorUsuarios.obtenerConductoresDisponibles();

        Conductor.Coordenada ubicacion = ubicacionCliente != null
                ? ubicacionCliente
                : new Conductor.Coordenada(-32.9468, -60.6393);

        return servicioConductorCercano.calcularEstadisticas(disponibles, ubicacion);
    }

    // ========================================
    // GESTIÓN DE VIAJES
    // ========================================
    public void agregarViaje(Viaje viaje) {
        viajes.add(viaje);
        guardarViajes();
        System.out.println("✅ Viaje agregado al sistema");
    }

    public List<Viaje> obtenerViajes() {
        return new ArrayList<>(viajes);
    }

    private void guardarViajes() {
        try {
            objectMapper.writeValue(new File(ARCHIVO_VIAJES), viajes);
        } catch (IOException e) {
            System.err.println("Error al guardar viajes: " + e.getMessage());
        }
    }

    private List<Viaje> cargarViajes() {
        File archivo = new File(ARCHIVO_VIAJES);

        if (!archivo.exists() || archivo.length() == 0) {
            System.out.println("⚠️ Archivo de viajes vacío o no existe. Iniciando lista vacía.");
            return new ArrayList<>();
        }

        try {
            return objectMapper.readValue(archivo, new TypeReference<List<Viaje>>() {});
        } catch (IOException e) {
            System.err.println("❌ Error al cargar viajes (archivo corrupto): " + e.getMessage());
            System.err.println("   Se creará un nuevo archivo al guardar el próximo viaje.");

            try {
                Files.copy(archivo.toPath(),
                        new File(ARCHIVO_VIAJES + ".backup").toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
                System.out.println("✅ Backup creado: viajes.json.backup");
            } catch (IOException backupError) {
                System.err.println("⚠️ No se pudo crear backup: " + backupError.getMessage());
            }

            return new ArrayList<>();
        }
    }
}