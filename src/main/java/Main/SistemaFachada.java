package Main;

import Viajes.*;
import com.google.maps.GeocodingApi;
import com.google.maps.model.GeocodingResult;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.Comparator;

public class SistemaFachada {

    private final GestorUsuarios gestorUsuarios;
    private final Sistema sistema;
    private final GooglePlacesService placesService;
    private final DistanceCalculator distanceCalculator;
    private final SistemaTarifas sistemaTarifas;
    private final SistemaDescuentos sistemaDescuentos;


    public SistemaFachada() {
        System.out.println("\n🔧 Inicializando Sistema Fachada...");
        this.gestorUsuarios = new GestorUsuarios();
        this.sistema = new Sistema(gestorUsuarios);
        this.placesService = new GooglePlacesService("AIzaSyANSjuB18QTmlgtVaLy7KpAhs-GaihbdJ0");
        this.distanceCalculator = new DistanceCalculator();
        this.sistemaTarifas = new SistemaTarifas();
        this.sistemaDescuentos = new SistemaDescuentos();
        inicializarConductoresPorDefecto();
        System.out.println("✅ Sistema Fachada inicializado\n");
    }

    // ========================================
    // GESTIÓN DE USUARIOS
    // ========================================

    public boolean registrarCliente(String nombre, String apellido, String dni,
                                    int edad, String contrasena, String gmail) {
        return gestorUsuarios.registrarCliente(nombre, apellido, dni, edad, contrasena, gmail);
    }

    public boolean registrarConductor(String nombre, String apellido, String dni,
                                      int edad, String contrasena, String gmail,
                                      String modeloAuto, String patenteAuto,
                                      boolean tieneAire, int capacidad,
                                      double latitud, double longitud) {
        return gestorUsuarios.registrarConductor(
                nombre, apellido, dni, edad, contrasena, gmail,
                modeloAuto, patenteAuto, tieneAire, capacidad,
                latitud, longitud
        );
    }

    public ResultadoLogin iniciarSesion(String email, String contrasena) {
        return sistema.iniciarSesionYActivar(email, contrasena);
    }

    public Usuario obtenerUsuario(String email) {
        return gestorUsuarios.iniciarSesion(email).orElse(null);
    }

    // ========================================
    // GESTIÓN DE CONDUCTORES
    // ========================================

    public void activarConductor(Conductor conductor) {
        sistema.activarConductor(conductor);
    }

    public void desactivarConductor(Conductor conductor) {
        sistema.desactivarConductor(conductor);
    }

    // ========================================
    // AUTOCOMPLETADO Y RUTAS
    // ========================================

    public CompletableFuture<List<String>> autocompletarAsync(String texto) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return placesService.autocompletar(texto);
            } catch (Exception e) {
                e.printStackTrace();
                return List.of();
            }
        });
    }

    public CompletableFuture<Ruta> calcularRutaAsync(String origen, String destino) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return distanceCalculator.calculateRoute(origen, destino);
            } catch (Exception e) {
                throw new RuntimeException("Error al calcular ruta: " + e.getMessage(), e);
            }
        });
    }

    // ========================================
    // CÁLCULO DE PRECIOS
    // ========================================

    public ResultadoPrecio calcularPrecioViaje(Ruta ruta, Cliente cliente, TipoViaje tipo,
                                               String origen, String destino) {
        double[] descuentos = sistemaDescuentos.calcularTodosLosDescuentos(
                cliente, origen, destino
        );

        SistemaTarifas.ResultadoTarifa resultado = sistemaTarifas.calcularTarifaConDescuentos(
                ruta.distanciaMetros(), tipo, descuentos
        );

        String resumenDescuentos = "";
        if (descuentos.length > 0) {
            resumenDescuentos = sistemaDescuentos.obtenerResumenDescuentos(
                    cliente, origen, destino
            );
        }

        return new ResultadoPrecio(
                resultado.tarifaBase(),
                resultado.descuentoPorcentaje(),
                resultado.tarifaFinal(),
                resumenDescuentos,
                resultado.formatoDetallado()
        );
    }

    // ========================================
    // ✅ GESTIÓN DE VIAJES MEJORADA
    // ========================================

    /**
     * ✅ VERSIÓN ORIGINAL (sin parámetro destino) - para mantener compatibilidad
     */
    public ResultadoViaje crearViaje(Ruta ruta, Cliente cliente, TipoViaje tipo) {
        return crearViaje(ruta, cliente, tipo, null);
    }

    /**
     * ✅ VERSIÓN CON ACTUALIZACIÓN DE UBICACIÓN
     */
    public ResultadoViaje crearViaje(Ruta ruta, Cliente cliente, TipoViaje tipo, String destino) {
        if (cliente == null) {
            return new ResultadoViaje(false, "No hay cliente en sesión", null);
        }

        // ✅ Obtener conductor compatible con el tipo de viaje
        Conductor conductor = obtenerConductorParaTipoViaje(tipo);

        if (conductor == null) {
            String mensaje = switch (tipo) {
                case Estandar -> "No hay conductores disponibles";
                case XL -> "No hay conductores XL disponibles (se requiere capacidad 5+)";
                case Lujo -> "No hay conductores premium disponibles para viajes de lujo";
            };
            return new ResultadoViaje(false, mensaje, null);
        }

        // Marcar conductor como no disponible
        conductor.setDisponible(false);

        // ✅ ACTUALIZAR UBICACIÓN DEL CONDUCTOR AL DESTINO usando Streams
        if (destino != null && !destino.trim().isEmpty()) {
            actualizarUbicacionConductorAlDestino(conductor, destino)
                    .ifPresentOrElse(
                            nuevaUbicacion -> {
                                conductor.setUbicacion(nuevaUbicacion);
                                System.out.println("✅ Ubicación del conductor actualizada a: " + nuevaUbicacion);
                            },
                            () -> System.err.println("⚠️ No se pudo actualizar la ubicación del conductor")
                    );
        }

        // Guardar cambios
        gestorUsuarios.guardarUsuarios();

        Viaje viaje = switch (tipo) {
            case Estandar -> new ViajeEstandar(ruta, cliente, conductor);
            case XL -> new ViajeXL(ruta, cliente, conductor);
            case Lujo -> new ViajeLujo(ruta, cliente, conductor);
        };

        sistema.agregarViaje(viaje);

        return new ResultadoViaje(true, "Viaje creado exitosamente", viaje);
    }

    /**
     * ✅ NUEVO: Obtiene conductor compatible con tipo de viaje usando Streams
     */
    private Conductor obtenerConductorParaTipoViaje(TipoViaje tipo) {
        List<Conductor> disponibles = gestorUsuarios.obtenerConductoresDisponibles();

        if (disponibles.isEmpty()) {
            return null;
        }

        // Ubicación por defecto (centro de Rosario)
        Conductor.Coordenada ubicacionCliente = new Conductor.Coordenada(-32.9468, -60.6393);

        System.out.println("🔍 Buscando conductor para viaje tipo: " + tipo);

        // ✅ Filtrar conductores según requisitos del tipo de viaje
        Optional<Conductor> conductorOpt = disponibles.stream()
                .filter(c -> esCompatibleConTipoViaje(c, tipo))
                .peek(c -> System.out.println("   ✓ Candidato: " + c.nombreCompleto() +
                        " - Distancia: " + String.format("%.2f km", c.distanciaA(ubicacionCliente))))
                .min(Comparator.comparingDouble(c -> c.distanciaA(ubicacionCliente)));

        if (conductorOpt.isPresent()) {
            Conductor seleccionado = conductorOpt.get();
            System.out.println("✅ Conductor asignado: " + seleccionado.nombreCompleto());
            return seleccionado;
        }

        System.out.println("❌ No hay conductores compatibles disponibles");
        return null;
    }

    /**
     * ✅ NUEVO: Verifica si un conductor es compatible con el tipo de viaje
     */
    private boolean esCompatibleConTipoViaje(Conductor conductor, TipoViaje tipo) {
        return switch (tipo) {
            case Estandar -> true; // Cualquier conductor puede hacer viajes estándar
            case XL -> conductor.getCapacidadPasajeros() >= 5; // Se requiere auto grande
            case Lujo -> conductor.isPremium(); // Solo conductores premium
        };
    }

    /**
     * ✅ NUEVO: Actualiza ubicación del conductor al destino usando Streams
     */
    private Optional<Conductor.Coordenada> actualizarUbicacionConductorAlDestino(
            Conductor conductor,
            String destino) {

        if (destino == null || destino.trim().isEmpty()) {
            return Optional.empty();
        }

        try {
            String destinoCompleto = destino + ", Rosario, Santa Fe, Argentina";

            GeocodingResult[] results = GeocodingApi.geocode(
                    distanceCalculator.context,
                    destinoCompleto
            ).await();

            // ✅ Usar Streams para procesar resultados
            return java.util.Arrays.stream(results)
                    .findFirst()
                    .map(result -> result.geometry.location)
                    .map(location -> new Conductor.Coordenada(
                            location.lat,
                            location.lng
                    ));

        } catch (Exception e) {
            System.err.println("❌ Error al geocodificar destino: " + e.getMessage());
            return Optional.empty();
        }
    }

    // ========================================
    // INICIALIZACIÓN DE CONDUCTORES
    // ========================================

    private void inicializarConductoresPorDefecto() {
        // ✅ CAMBIO: Ahora busca usuarios.json
        java.io.File archivoUsuarios = new java.io.File("usuarios.json");
        boolean archivoExiste = archivoUsuarios.exists();
        int totalUsuarios = gestorUsuarios.getTotalUsuarios();

        System.out.println("\n🔍 VERIFICANDO INICIALIZACIÓN DE CONDUCTORES");
        System.out.println("   📁 ¿Archivo usuarios.json existe? " + (archivoExiste ? "✅ SÍ" : "❌ NO"));
        System.out.println("   👥 Total usuarios en memoria: " + totalUsuarios);

        if (!archivoExiste || totalUsuarios == 0) {
            System.out.println("   ⚠️  No hay datos previos. Creando conductores por defecto...");
            crearConductoresPorDefecto();
        } else {
            System.out.println("   ✅ Ya hay usuarios cargados. NO se crearán conductores por defecto.");

            List<Conductor> conductores = gestorUsuarios.obtenerConductoresDisponibles();
            List<Cliente> clientes = gestorUsuarios.obtenerTodosLosClientes();

            System.out.println("   📊 Usuarios cargados:");
            System.out.println("      🚗 Conductores: " + conductores.size());
            System.out.println("      👤 Clientes: " + clientes.size());
        }

        System.out.println("════════════════════════════════════════\n");
    }

    private void crearConductoresPorDefecto() {
        String[][] datosConductores = {
                {"Carlos", "Pérez", "30123456", "28", "carlos123", "carlos@gmail.com",
                        "Toyota Corolla 2020", "ABC123", "-32.9468", "-60.6393"},
                {"María", "González", "31234567", "32", "maria123", "maria@gmail.com",
                        "Honda Civic 2019", "DEF456", "-32.9500", "-60.6400"},
                {"Juan", "Rodríguez", "32345678", "25", "juan123", "juan.conductor@gmail.com",
                        "Chevrolet Onix 2021", "GHI789", "-32.9550", "-60.6450"},
                {"Ana", "Martínez", "33456789", "30", "ana123", "ana@gmail.com",
                        "Ford Focus 2018", "JKL012", "-32.9400", "-60.6350"},
                {"Pedro", "López", "34567890", "27", "pedro123", "pedro@gmail.com",
                        "Volkswagen Gol 2020", "MNO345", "-32.9520", "-60.6420"}
        };

        int creados = 0;
        for (String[] datos : datosConductores) {
            boolean exito = gestorUsuarios.registrarConductor(
                    datos[0], datos[1], datos[2], Integer.parseInt(datos[3]),
                    datos[4], datos[5], datos[6], datos[7], true, 4,
                    Double.parseDouble(datos[8]), Double.parseDouble(datos[9])
            );
            if (exito) creados++;
        }

        System.out.println("   ✅ " + creados + " conductores creados exitosamente");
    }

    // ========================================
    // LIMPIEZA DE RECURSOS
    // ========================================

    public void cerrarRecursos() {
        placesService.cerrar();
        distanceCalculator.closeContext();
    }

    // ========================================
    // RECORDS
    // ========================================

    public record ResultadoViaje(boolean exitoso, String mensaje, Viaje viaje) {}

    public record ResultadoPrecio(
            double tarifaBase,
            double descuentoPorcentaje,
            double tarifaFinal,
            String resumenDescuentos,
            String detalleCompleto
    ) {}

    public CompletableFuture<AppController.Coordenadas> obtenerCoordenadasAsync(String direccion) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String placeId = placesService.obtenerPlaceId(direccion);
                var detalles = placesService.obtenerDetalles(placeId);

                double lat = detalles.geometry.location.lat;
                double lon = detalles.geometry.location.lng;

                return new AppController.Coordenadas(lat, lon);
            } catch (Exception e) {
                // Fallback: Centro de Rosario
                return new AppController.Coordenadas(-32.9468, -60.6393);
            }
        });
    }
}