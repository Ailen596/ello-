package Main;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class GestorUsuarios {

    private static final String ARCHIVO_USUARIOS = "usuarios.json";

    private final List<Usuario> usuarios;
    private final ObjectMapper objectMapper;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@gmail\\.com$");

    public GestorUsuarios() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // ✅ NUEVO: Configurar para que escriba el type id
        this.objectMapper.configure(
                com.fasterxml.jackson.databind.MapperFeature.SORT_PROPERTIES_ALPHABETICALLY,
                false
        );
        this.objectMapper.setVisibility(
                com.fasterxml.jackson.annotation.PropertyAccessor.FIELD,
                com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.ANY
        );

        this.usuarios = cargarUsuarios();
        mostrarEstadisticas();
    }

    // ========================================
    // PERSISTENCIA CON JSON
    // ========================================

    public void guardarUsuarios() {
        try {
            File archivo = new File(ARCHIVO_USUARIOS);
            System.out.println("\n💾 Intentando guardar usuarios...");
            System.out.println("   📍 Ruta completa: " + archivo.getAbsolutePath());
            System.out.println("   📝 Usuarios a guardar: " + usuarios.size());

            // ✅ DEBUG: Mostrar qué usuarios se van a guardar
            System.out.println("\n   👥 Lista de usuarios a guardar:");
            for (Usuario u : usuarios) {
                String tipo = u instanceof Cliente ? "Cliente" : "Conductor";
                System.out.println("      - [" + tipo + "] " + u.nombreCompleto() + " (" + u.getGmail() + ")");
            }

            objectMapper.writeValue(archivo, usuarios);

            // Verificar que se guardó
            if (archivo.exists()) {
                System.out.println("\n✅ ✅ ✅ ARCHIVO GUARDADO EXITOSAMENTE ✅ ✅ ✅");
                System.out.println("   📦 Tamaño: " + archivo.length() + " bytes");
                System.out.println("   📍 Ubicación: " + archivo.getAbsolutePath());

                // ✅ NUEVO: Leer y mostrar el contenido guardado
                String contenido = new String(java.nio.file.Files.readAllBytes(archivo.toPath()));
                System.out.println("\n   📄 Contenido guardado (primeros 500 caracteres):");
                System.out.println("   " + "─".repeat(50));
                System.out.println(contenido.substring(0, Math.min(500, contenido.length())) + "...");
                System.out.println("   " + "─".repeat(50));
            } else {
                System.err.println("\n❌ ❌ ❌ EL ARCHIVO NO SE CREÓ ❌ ❌ ❌");
            }

        } catch (IOException e) {
            System.err.println("\n❌ ❌ ❌ ERROR AL GUARDAR ❌ ❌ ❌");
            System.err.println("Mensaje: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private List<Usuario> cargarUsuarios() {
        File file = new File(ARCHIVO_USUARIOS);
        System.out.println("\n📂 Intentando cargar usuarios...");
        System.out.println("   📍 Ruta completa: " + file.getAbsolutePath());
        System.out.println("   ❓ Existe: " + (file.exists() ? "✅ SÍ" : "❌ NO"));

        if (file.exists()) {
            System.out.println("   📦 Tamaño del archivo: " + file.length() + " bytes");
        }

        if (file.exists() && file.length() > 0) {
            try {
                // Leer el contenido raw del archivo para debug
                String contenidoJSON = new String(java.nio.file.Files.readAllBytes(file.toPath()));
                System.out.println("\n   📄 Contenido del archivo JSON:");
                System.out.println("   " + "─".repeat(50));
                System.out.println(contenidoJSON);
                System.out.println("   " + "─".repeat(50));

                // ✅ NUEVO: Configurar ObjectMapper para ser más permisivo
                ObjectMapper readerMapper = new ObjectMapper();
                readerMapper.registerModule(new JavaTimeModule());
                readerMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

                // ✅ Hacer que ignore propiedades desconocidas y sea más flexible
                readerMapper.configure(
                        com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
                        false
                );
                readerMapper.configure(
                        com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES,
                        false
                );

                // ✅ SOLUCIÓN: Leer como JsonNode primero y agregar tipoUsuario manualmente
                com.fasterxml.jackson.databind.JsonNode rootNode = readerMapper.readTree(file);

                List<Usuario> cargados = new ArrayList<>();

                if (rootNode.isArray()) {
                    for (com.fasterxml.jackson.databind.JsonNode node : rootNode) {
                        // ✅ Detectar tipo de usuario por sus campos
                        boolean esConductor = node.has("modeloAuto") || node.has("disponible");
                        boolean esCliente = node.has("viajesRealizados") || node.has("historialViajes");

                        // Si no tiene tipoUsuario, agregarlo
                        if (!node.has("tipoUsuario")) {
                            System.out.println("   ⚠️  Usuario sin tipoUsuario detectado: " + node.get("gmail").asText());

                            com.fasterxml.jackson.databind.node.ObjectNode objectNode =
                                    (com.fasterxml.jackson.databind.node.ObjectNode) node;

                            if (esConductor) {
                                objectNode.put("tipoUsuario", "Conductor");
                                System.out.println("      ✅ Agregado como Conductor");
                            } else if (esCliente) {
                                objectNode.put("tipoUsuario", "Cliente");
                                System.out.println("      ✅ Agregado como Cliente");
                            } else {
                                // Por defecto, si no se puede determinar, asumir Cliente
                                objectNode.put("tipoUsuario", "Cliente");
                                System.out.println("      ⚠️  Tipo no determinado, asumido como Cliente");
                            }
                        }

                        // Deserializar el nodo corregido
                        Usuario usuario = readerMapper.treeToValue(node, Usuario.class);
                        cargados.add(usuario);
                    }
                }

                System.out.println("\n   ✅ Cargados: " + cargados.size() + " usuarios");

                // Mostrar usuarios cargados
                if (!cargados.isEmpty()) {
                    System.out.println("\n👥 Usuarios recuperados:");
                    cargados.forEach(u -> {
                        String tipo = u instanceof Cliente ? "Cliente" : "Conductor";
                        System.out.println("   - [" + tipo + "] " + u.nombreCompleto() + " (" + u.getGmail() + ") - Contraseña: " + u.getContrasena());
                    });

                    // ✅ IMPORTANTE: Guardar inmediatamente con tipoUsuario corregido
                    System.out.println("\n💾 Guardando archivo corregido con tipoUsuario...");
                    objectMapper.writeValue(file, cargados);
                    System.out.println("   ✅ Archivo actualizado con tipos de usuario");
                }

                return cargados;

            } catch (IOException e) {
                System.err.println("❌ Error al cargar usuarios: " + e.getMessage());
                e.printStackTrace();
                return new ArrayList<>();
            }
        }

        System.out.println("   ℹ️  Archivo no existe o está vacío");
        System.out.println("   📝 Se creará al registrar el primer usuario");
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
        usuarios.add(nuevoConductor);

        System.out.println("   ✅ Conductor agregado a la lista");

        guardarUsuarios();

        System.out.println("   🎉 Conductor registrado exitosamente!");
        mostrarEstadisticas();
        return true;
    }

    // ========================================
    // INICIO DE SESIÓN Y BÚSQUEDA
    // ========================================

    public ResultadoLogin iniciarSesionConContrasena(String email, String contrasena) {
        System.out.println("\n🔐 Intentando iniciar sesión...");
        System.out.println("   📧 Email buscado: " + email);
        System.out.println("   🔑 Contraseña ingresada: " + contrasena);
        System.out.println("   📊 Usuarios en memoria: " + usuarios.size());

        // DEBUG: Listar todos los emails cargados
        System.out.println("\n   📋 Usuarios disponibles:");
        for (Usuario u : usuarios) {
            String tipo = u instanceof Cliente ? "Cliente" : "Conductor";
            System.out.println("      - [" + tipo + "] " + u.getGmail() + " (Contraseña: " + u.getContrasena() + ")");
        }
        System.out.println();

        Optional<Usuario> usuarioOpt = buscarUsuarioPorEmail(email);

        if (usuarioOpt.isEmpty()) {
            System.out.println("   ❌ Usuario no encontrado con email: " + email);
            System.out.println("   💡 Verifica que el email sea exactamente igual (mayúsculas/minúsculas)");
            return ResultadoLogin.USUARIO_NO_ENCONTRADO;
        }

        Usuario usuario = usuarioOpt.get();
        System.out.println("   ✅ Usuario encontrado: " + usuario.nombreCompleto());
        System.out.println("   🔑 Contraseña guardada: " + usuario.getContrasena());
        System.out.println("   🔑 Contraseña ingresada: " + contrasena);

        if (!usuario.getContrasena().equals(contrasena)) {
            System.out.println("   ❌ Contraseña incorrecta");
            System.out.println("   💡 La contraseña guardada y la ingresada no coinciden");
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

    // ========================================
    // DEBUG
    // ========================================

    public void verificarArchivo() {
        File archivo = new File(ARCHIVO_USUARIOS);
        System.out.println("\n🔍 VERIFICACIÓN DEL ARCHIVO");
        System.out.println("   📍 Ruta: " + archivo.getAbsolutePath());
        System.out.println("   ❓ Existe: " + (archivo.exists() ? "✅ SÍ" : "❌ NO"));
        if (archivo.exists()) {
            System.out.println("   📦 Tamaño: " + archivo.length() + " bytes");
            System.out.println("   📝 Usuarios en memoria: " + usuarios.size());
        }
    }

    public void listarUsuarios() {
        System.out.println("\n📋 LISTA DE USUARIOS (" + usuarios.size() + ")");
        System.out.println("═".repeat(50));

        if (usuarios.isEmpty()) {
            System.out.println("   (No hay usuarios registrados)");
        } else {
            for (int i = 0; i < usuarios.size(); i++) {
                Usuario u = usuarios.get(i);
                String tipo = u instanceof Cliente ? "👤 Cliente" : "🚗 Conductor";
                System.out.printf("%d. %s - %s (%s)%n",
                        (i + 1), tipo, u.nombreCompleto(), u.getGmail());
            }
        }
        System.out.println("═".repeat(50));
    }
}