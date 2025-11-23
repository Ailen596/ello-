package Main;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class GestorUsuarios {

    // ✅ CAMBIO: Ahora usa .json en lugar de .dat
    private static final String ARCHIVO_USUARIOS = "usuarios.json";

    private final List<Usuario> usuarios;
    private final ObjectMapper objectMapper;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@gmail\\.com$");

    public GestorUsuarios() {
        // ✅ Configurar ObjectMapper para JSON
        this.objectMapper = new ObjectMapper()
                .enable(SerializationFeature.INDENT_OUTPUT)
                .registerModule(new JavaTimeModule());

        System.out.println("\n🔧 INICIALIZANDO GESTOR DE USUARIOS...");
        this.usuarios = cargarUsuarios();
        System.out.println("   ✅ Gestor inicializado con " + usuarios.size() + " usuarios\n");
        mostrarEstadisticas();
    }

    // ========================================
    // PERSISTENCIA CON JSON
    // ========================================

    public void guardarUsuarios() {
        try {
            File archivo = new File(ARCHIVO_USUARIOS);
            System.out.println("\n💾 GUARDANDO USUARIOS...");
            System.out.println("   📍 Ruta: " + archivo.getAbsolutePath());
            System.out.println("   👥 Cantidad: " + usuarios.size());

            // Mostrar qué se va a guardar
            if (!usuarios.isEmpty()) {
                System.out.println("   📋 Usuarios que se guardarán:");
                for (int i = 0; i < usuarios.size(); i++) {
                    Usuario u = usuarios.get(i);
                    String tipo = u instanceof Cliente ? "Cliente" : "Conductor";
                    System.out.printf("      %d. [%s] %s (%s)%n", (i + 1), tipo, u.nombreCompleto(), u.getGmail());
                }
            }

            // ✅ Guardar como JSON
            objectMapper.writeValue(archivo, usuarios);

            // Verificar
            if (archivo.exists()) {
                System.out.println("\n   ✅✅✅ GUARDADO EXITOSO ✅✅✅");
                System.out.println("   📦 Tamaño: " + archivo.length() + " bytes");
                System.out.println("   📝 Última modificación: " + new java.util.Date(archivo.lastModified()));
            }

        } catch (IOException e) {
            System.err.println("\n   ❌ ERROR AL GUARDAR");
            System.err.println("   Mensaje: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private List<Usuario> cargarUsuarios() {
        File file = new File(ARCHIVO_USUARIOS);

        System.out.println("\n📂 INTENTANDO CARGAR USUARIOS...");
        System.out.println("   📍 Ruta absoluta: " + file.getAbsolutePath());
        System.out.println("   📁 Archivo existe: " + (file.exists() ? "✅ SÍ" : "❌ NO"));

        if (file.exists()) {
            System.out.println("   📦 Tamaño: " + file.length() + " bytes");
        }

        if (file.exists() && file.length() > 0) {
            try {
                // ✅ Leer JSON y deserializar
                List<Usuario> cargados = objectMapper.readValue(
                        file,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, Usuario.class)
                );

                System.out.println("   ✅ CARGADOS EXITOSAMENTE: " + cargados.size() + " usuarios");

                // Mostrar usuarios cargados
                if (!cargados.isEmpty()) {
                    System.out.println("\n   👥 USUARIOS RECUPERADOS DEL ARCHIVO:");
                    System.out.println("   " + "─".repeat(50));
                    for (int i = 0; i < cargados.size(); i++) {
                        Usuario u = cargados.get(i);
                        String tipo = u instanceof Cliente ? "Cliente  👤" : "Conductor 🚗";
                        String premium = "";
                        if (u instanceof Conductor conductor) {
                            premium = conductor.isPremium() ? " ⭐ PREMIUM" : "";
                        }
                        System.out.printf("   %d. [%s] %s (%s)%s%n",
                                (i + 1), tipo, u.nombreCompleto(), u.getGmail(), premium);
                    }
                    System.out.println("   " + "─".repeat(50));
                }

                return cargados;

            } catch (IOException e) {
                System.err.println("\n   ❌ ERROR AL CARGAR USUARIOS:");
                System.err.println("   Tipo: " + e.getClass().getSimpleName());
                System.err.println("   Mensaje: " + e.getMessage());
                e.printStackTrace();

                // Crear backup
                try {
                    File backup = new File(ARCHIVO_USUARIOS + ".backup");
                    java.nio.file.Files.copy(
                            file.toPath(),
                            backup.toPath(),
                            java.nio.file.StandardCopyOption.REPLACE_EXISTING
                    );
                    System.out.println("   ✅ Backup creado: " + backup.getName());
                } catch (IOException backupError) {
                    System.err.println("   ⚠️  No se pudo crear backup");
                }

                return new ArrayList<>();
            }
        }

        System.out.println("   ℹ️  Archivo no existe o está vacío");
        System.out.println("   📝 Se creará al registrar el primer usuario\n");
        return new ArrayList<>();
    }

    // ========================================
    // ESTADÍSTICAS
    // ========================================

    public void mostrarEstadisticas() {
        int clientes = (int) usuarios.stream().filter(u -> u instanceof Cliente).count();
        int conductores = (int) usuarios.stream().filter(u -> u instanceof Conductor).count();
        int conductoresDisponibles = (int) usuarios.stream()
                .filter(u -> u instanceof Conductor)
                .map(u -> (Conductor) u)
                .filter(Conductor::isDisponible)
                .count();

        System.out.println("\n╔════════════════════════════════════╗");
        System.out.println("║  📊 ESTADÍSTICAS DE USUARIOS       ║");
        System.out.println("╠════════════════════════════════════╣");
        System.out.println("║  👤 Clientes: " + String.format("%-18d", clientes) + " ║");
        System.out.println("║  🚗 Conductores: " + String.format("%-15d", conductores) + " ║");
        System.out.println("║  🟢 Disponibles: " + String.format("%-15d", conductoresDisponibles) + " ║");
        System.out.println("║  📝 Total: " + String.format("%-21d", usuarios.size()) + " ║");
        System.out.println("╚════════════════════════════════════╝\n");
    }

    // ========================================
    // REGISTRO
    // ========================================

    public boolean registrarCliente(String nombre, String apellido, String dni,
                                    int edad, String contrasena, String gmail) {
        System.out.println("\n📝 Registrando cliente...");
        System.out.println("   📧 Email: " + gmail);

        if (!validarEmail(gmail)) {
            System.err.println("   ❌ Email inválido: " + gmail);
            return false;
        }

        if (buscarUsuarioPorEmail(gmail).isPresent()) {
            System.err.println("   ❌ Email ya registrado: " + gmail);
            return false;
        }

        Cliente nuevoCliente = new Cliente(nombre, apellido, dni, edad, contrasena, gmail);
        usuarios.add(nuevoCliente);

        System.out.println("   ✅ Cliente agregado a la lista");
        guardarUsuarios();

        System.out.println("   🎉 Cliente registrado exitosamente!");
        mostrarEstadisticas();
        return true;
    }

    public boolean registrarConductor(String nombre, String apellido, String dni,
                                      int edad, String contrasena, String gmail,
                                      String modeloAuto, String patenteAuto,
                                      boolean tieneAireParam, int capacidadParam,
                                      double latitudParam, double longitudParam) {
        System.out.println("\n🚗 Registrando conductor...");
        System.out.println("   📧 Email: " + gmail);
        System.out.println("   🚙 Modelo: " + modeloAuto);
        System.out.println("   🆔 Patente: " + patenteAuto);
        System.out.println("   ❄️  Aire: " + (tieneAireParam ? "SÍ" : "NO"));
        System.out.println("   👥 Capacidad: " + capacidadParam);
        System.out.println("   📍 Ubicación: " + latitudParam + ", " + longitudParam);

        if (!validarEmail(gmail)) {
            System.err.println("   ❌ Email inválido: " + gmail);
            return false;
        }

        if (buscarUsuarioPorEmail(gmail).isPresent()) {
            System.err.println("   ❌ Email ya registrado: " + gmail);
            return false;
        }

        Conductor nuevoConductor = new Conductor(
                nombre, apellido, dni, edad, contrasena, gmail,
                modeloAuto, patenteAuto,
                tieneAireParam, capacidadParam,
                latitudParam, longitudParam
        );

        // ✅ Si tiene aire → Premium
        if (tieneAireParam) {
            nuevoConductor.setPremium(true);
            System.out.println("   ⭐ Conductor marcado como PREMIUM (tiene aire acondicionado)");
        }

        usuarios.add(nuevoConductor);
        System.out.println("   ✅ Conductor agregado a la lista");

        guardarUsuarios();

        System.out.println("   🎉 Conductor registrado exitosamente!");
        mostrarEstadisticas();
        return true;
    }

    // ========================================
    // LOGIN Y BÚSQUEDA
    // ========================================

    public ResultadoLogin iniciarSesionConContrasena(String email, String contrasena) {
        System.out.println("\n🔐 Intentando iniciar sesión...");
        System.out.println("   📧 Email: " + email);

        Optional<Usuario> usuarioOpt = buscarUsuarioPorEmail(email);

        if (usuarioOpt.isEmpty()) {
            System.out.println("   ❌ Usuario no encontrado");
            return ResultadoLogin.USUARIO_NO_ENCONTRADO;
        }

        Usuario usuario = usuarioOpt.get();

        if (!usuario.getContrasena().equals(contrasena)) {
            System.out.println("   ❌ Contraseña incorrecta");
            return ResultadoLogin.CONTRASENA_INCORRECTA;
        }

        System.out.println("   ✅ Login exitoso: " + usuario.nombreCompleto());

        if (usuario instanceof Cliente) {
            System.out.println("   👤 Tipo: Cliente");
            return ResultadoLogin.CLIENTE_LOGUEADO;
        } else if (usuario instanceof Conductor) {
            System.out.println("   🚗 Tipo: Conductor");
            return ResultadoLogin.CONDUCTOR_LOGUEADO;
        }

        return ResultadoLogin.USUARIO_NO_ENCONTRADO;
    }

    public Optional<Usuario> iniciarSesion(String email) {
        return buscarUsuarioPorEmail(email);
    }

    private Optional<Usuario> buscarUsuarioPorEmail(String email) {
        return usuarios.stream()
                .filter(u -> u.getGmail().equalsIgnoreCase(email))
                .findFirst();
    }

    // ========================================
    // UTILIDADES
    // ========================================

    public List<Cliente> obtenerTodosLosClientes() {
        return usuarios.stream()
                .filter(usuario -> usuario instanceof Cliente)
                .map(usuario -> (Cliente) usuario)
                .toList();
    }

    public List<Conductor> obtenerConductoresDisponibles() {
        return usuarios.stream()
                .filter(usuario -> usuario instanceof Conductor)
                .map(usuario -> (Conductor) usuario)
                .filter(Conductor::isDisponible)
                .toList();
    }

    private boolean validarEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }

    public int getTotalUsuarios() {
        return usuarios.size();
    }

    public List<Usuario> getTodosLosUsuarios() {
        return new ArrayList<>(usuarios);
    }
}