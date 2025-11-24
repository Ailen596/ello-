package Main;

import Viajes.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class SistemaFachada {

    private final GestorUsuarios gestorUsuarios;
    private final Sistema sistema;
    private final GooglePlacesService placesService;
    private final DistanceCalculator distanceCalculator;
    private final SistemaTarifas sistemaTarifas;
    private final SistemaDescuentos sistemaDescuentos;

    public SistemaFachada() {
        this.gestorUsuarios = new GestorUsuarios();
        this.sistema = new Sistema(gestorUsuarios);
        this.placesService = new GooglePlacesService("AIzaSyANSjuB18QTmlgtVaLy7KpAhs-GaihbdJ0");
        this.distanceCalculator = new DistanceCalculator();
        this.sistemaTarifas = new SistemaTarifas();
        this.sistemaDescuentos = new SistemaDescuentos();

        // Inicializar conductores por defecto SOLO si no existen
        inicializarConductoresPorDefecto();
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

    public Conductor obtenerConductorDisponible() {
        return sistema.obtenerConductorDisponible();
    }

    // ========================================
    // AUTOCOMPLETADO DE LUGARES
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

    /**
     * Obtiene las coordenadas de una dirección usando Google Places API
     */
    public CompletableFuture<AppController.Coordenadas> obtenerCoordenadasAsync(String direccion) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Obtener el placeId de la dirección
                String placeId = placesService.obtenerPlaceId(direccion);

                // Obtener los detalles del lugar (incluye coordenadas)
                var detalles = placesService.obtenerDetalles(placeId);

                double lat = detalles.geometry.location.lat;
                double lng = detalles.geometry.location.lng;

                return new AppController.Coordenadas(lat, lng);

            } catch (Exception e) {
                System.err.println("❌ Error al obtener coordenadas: " + e.getMessage());
                // Retornar coordenadas por defecto (Centro de Rosario)
                return new AppController.Coordenadas(-32.9468, -60.6393);
            }
        });
    }

    // ========================================
    // CÁLCULO DE RUTAS
    // ========================================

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
                cliente,
                origen,
                destino
        );

        SistemaTarifas.ResultadoTarifa resultado = sistemaTarifas.calcularTarifaConDescuentos(
                ruta.distanciaMetros(),
                tipo,
                descuentos
        );

        String resumenDescuentos = "";
        if (descuentos.length > 0) {
            resumenDescuentos = sistemaDescuentos.obtenerResumenDescuentos(
                    cliente,
                    origen,
                    destino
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
    // GESTIÓN DE VIAJES
    // ========================================

    public ResultadoViaje crearViaje(Ruta ruta, Cliente cliente, TipoViaje tipo, String destino) {
        if (cliente == null) {
            return new ResultadoViaje(false, "No hay cliente en sesión", null);
        }

        Conductor conductor = sistema.obtenerConductorDisponible();

        if (conductor == null) {
            return new ResultadoViaje(false, "No hay conductores disponibles", null);
        }

        conductor.setDisponible(false);
        gestorUsuarios.guardarUsuarios();

        Viaje viaje = switch (tipo) {
            case Estandar -> new ViajeEstandar(ruta, cliente, conductor);
            case XL -> new ViajeXL(ruta, cliente, conductor);
            case Lujo -> new ViajeLujo(ruta, cliente, conductor);
        };

        sistema.agregarViaje(viaje);

        return new ResultadoViaje(true, "Viaje creado exitosamente", viaje);
    }

    // ========================================
    // INICIALIZACIÓN DE CONDUCTORES POR DEFECTO
    // ========================================

    private void inicializarConductoresPorDefecto() {
        // ✅ CAMBIO: Solo verificar si hay conductores EN MEMORIA
        // No verificar el archivo, porque GestorUsuarios ya lo cargó
        List<Conductor> conductores = gestorUsuarios.obtenerConductoresDisponibles();

        if (!conductores.isEmpty()) {
            System.out.println("✅ " + conductores.size() + " conductores ya cargados desde archivo");
            return; // Ya hay conductores, no crear nuevos
        }

        // Solo crear conductores por defecto si NO hay ninguno en memoria
        System.out.println("⚠️ No hay conductores registrados. Creando conductores por defecto...");

        String[][] datosConductores = {
                {"Carlos", "Pérez", "30123456", "28", "carlos123", "carlos@gmail.com", "Toyota Corolla 2020", "ABC123", "-32.9468", "-60.6393"},
                {"María", "González", "31234567", "32", "maria123", "maria@gmail.com", "Honda Civic 2019", "DEF456", "-32.9500", "-60.6400"},
                {"Juan", "Rodríguez", "32345678", "25", "juan123", "juan.conductor@gmail.com", "Chevrolet Onix 2021", "GHI789", "-32.9550", "-60.6450"},
                {"Ana", "Martínez", "33456789", "30", "ana123", "ana@gmail.com", "Ford Focus 2018", "JKL012", "-32.9400", "-60.6350"},
                {"Pedro", "López", "34567890", "27", "pedro123", "pedro@gmail.com", "Volkswagen Gol 2020", "MNO345", "-32.9520", "-60.6420"}
        };

        for (String[] datos : datosConductores) {
            gestorUsuarios.registrarConductor(
                    datos[0],  // nombre
                    datos[1],  // apellido
                    datos[2],  // dni
                    Integer.parseInt(datos[3]),  // edad
                    datos[4],  // contraseña
                    datos[5],  // gmail
                    datos[6],  // modeloAuto
                    datos[7],  // patenteAuto
                    true,      // tieneAire
                    4,         // capacidad
                    Double.parseDouble(datos[8]),  // latitud
                    Double.parseDouble(datos[9])   // longitud
            );
        }

        System.out.println("✅ 5 conductores por defecto creados exitosamente");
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

    public record ResultadoViaje(
            boolean exitoso,
            String mensaje,
            Viaje viaje
    ) {}

    public record ResultadoPrecio(
            double tarifaBase,
            double descuentoPorcentaje,
            double tarifaFinal,
            String resumenDescuentos,
            String detalleCompleto
    ) {}
}