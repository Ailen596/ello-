package Main;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class GestorUsuarios {

    private static final String ARCHIVO_USUARIOS = "usuarios.dat";

    private final List<Usuario> usuarios;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@gmail\\.com$");

    public GestorUsuarios() {
        this.usuarios = cargarUsuarios();
        mostrarEstadisticas();
    }

    // ========================================
    // PERSISTENCIA CON SERIALIZACIÓN BINARIA
    // ========================================

    //  CAMBIO 3: Guardar con ObjectOutputStream (SERIALIZACIÓN)
    public void guardarUsuarios() {
        try {
            File archivo = new File(ARCHIVO_USUARIOS);
            System.out.println("\n💾 Intentando guardar usuarios...");
            System.out.println("   📍 Ruta completa: " + archivo.getAbsolutePath());
            System.out.println("   📝 Usuarios a guardar: " + usuarios.size());

            FileOutputStream fos = new FileOutputStream(archivo);
            ObjectOutputStream oos = new ObjectOutputStream(fos);
            oos.writeObject(usuarios);
            oos.close();
            fos.close();

            // Verificar que se guardó
            if (archivo.exists()) {
                System.out.println("\n✅ ✅ ✅ ARCHIVO GUARDADO EXITOSAMENTE ✅ ✅ ✅");
                System.out.println("   📦 Tamaño: " + archivo.length() + " bytes");
                System.out.println("   📍 Ubicación: " + archivo.getAbsolutePath());
            } else {
                System.err.println("\n❌ ❌ ❌ EL ARCHIVO NO SE CREÓ ❌ ❌ ❌");
            }

        } catch (IOException e) {
            System.err.println("\n❌ ❌ ❌ ERROR AL GUARDAR ❌ ❌ ❌");
            System.err.println("Mensaje: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //  CAMBIO 4: Cargar con ObjectInputStream (DESERIALIZACIÓN)
    @SuppressWarnings("unchecked")
    private List<Usuario> cargarUsuarios() {
        File file = new File(ARCHIVO_USUARIOS);
        System.out.println("\n📂 Intentando cargar usuarios...");
        System.out.println("   📍 Ruta: " + file.getAbsolutePath());
        System.out.println("   ❓ Existe: " + (file.exists() ? "✅ SÍ" : "❌ NO"));

        if (file.exists() && file.length() > 0) {
            try {
                FileInputStream fis = new FileInputStream(file);
                ObjectInputStream ois = new ObjectInputStream(fis);
                List<Usuario> cargados = (List<Usuario>) ois.readObject();
                ois.close();
                fis.close();

                System.out.println("   ✅ Cargados: " + cargados.size() + " usuarios");

                // Mostrar usuarios cargados
                if (!cargados.isEmpty()) {
                    System.out.println("\n👥 Usuarios recuperados:");
                    cargados.forEach(u -> {
                        String tipo = u instanceof Cliente ? "Cliente" : "Conductor";
                        System.out.println("   - [" + tipo + "] " + u.nombreCompleto() + " (" + u.getGmail() + ")");
                    });
                }
                return cargados;

            } catch (IOException | ClassNotFoundException e) {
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
    // REGISTRO - CON TODOS LOS CAMPOS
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

    // ========================================
    // DEBUG - ÚTIL PARA VERIFICAR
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