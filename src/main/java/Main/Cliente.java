package Main;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class Cliente extends Usuario {

    //  AGREGAR serialVersionUID (OBLIGATORIO)
    private static final long serialVersionUID = 3L;

    private int viajesRealizados;
    private List<RegistroViaje> historialViajes;

    // Constructor vacío
    public Cliente() {
        super();
        this.viajesRealizados = 0;
        this.historialViajes = new ArrayList<>();
    }

    //  Constructor simplificado para registro (ESTE ES EL QUE USAS)
    public Cliente(String nombre, String apellido, String dni,
                   int edad, String contrasena, String gmail) {
        super(nombre, apellido, dni, edad, contrasena, gmail);
        this.viajesRealizados = 0;
        this.historialViajes = new ArrayList<>();
    }

    //  ELIMINAR el constructor con @JsonCreator
    // Ya no lo necesitas con serialización binaria

    // GETTERS Y SETTERS
    public int getViajesRealizados() {
        return viajesRealizados;
    }

    public void setViajesRealizados(int viajes) {
        this.viajesRealizados = viajes;
    }

    public List<RegistroViaje> getHistorialViajes() {
        return historialViajes;
    }

    public void setHistorialViajes(List<RegistroViaje> historial) {
        this.historialViajes = historial;
    }

    /**
     * Agrega un viaje al historial del cliente
     */
    public void agregarViaje(String origen, String destino, LocalDate fecha) {
        this.historialViajes.add(new RegistroViaje(origen, destino, fecha));
        this.viajesRealizados++;
    }

    /**
     * Record que representa un viaje realizado
     *  También debe ser Serializable
     */
    public record RegistroViaje(
            String origen,
            String destino,
            LocalDate fecha
    ) implements Serializable {
        //  Los records también necesitan serialVersionUID
        private static final long serialVersionUID = 101L;
    }
}