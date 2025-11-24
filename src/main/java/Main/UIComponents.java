package Main;

import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Clase utilitaria que contiene métodos para crear componentes UI reutilizables.
 * Mantiene la consistencia visual en toda la aplicación.
 */
public class UIComponents {

    private final Stage stage;
    private static final String API_KEY = "AIzaSyANSjuB18QTmlgtVaLy7KpAhs-GaihbdJ0";

    public UIComponents(Stage stage) {
        this.stage = stage;
    }

    // ========================================
    // BOTONES
    // ========================================

    public Button crearBotonPrincipal(String texto) {
        Button btn = new Button(texto);
        btn.styleProperty().bind(Bindings.concat(
                "-fx-font-size: ", stage.widthProperty().divide(40), "px; ",
                "-fx-padding: ", stage.heightProperty().divide(50), " ", stage.widthProperty().divide(20), ";"
        ));
        return btn;
    }

    public Button crearBotonSecundario(String texto) {
        Button btn = new Button(texto);
        btn.styleProperty().bind(Bindings.concat(
                "-fx-font-size: ", stage.widthProperty().divide(45), "px; ",
                "-fx-padding: ", stage.heightProperty().divide(60), " ", stage.widthProperty().divide(15), ";"
        ));
        return btn;
    }

    public Button crearBotonAccion(String texto) {
        Button btn = new Button(texto);
        btn.styleProperty().bind(Bindings.concat(
                "-fx-font-size: ", stage.widthProperty().divide(55), "px; ",
                "-fx-padding: ", stage.heightProperty().divide(70), " ", stage.widthProperty().divide(25), ";"
        ));
        return btn;
    }

    public Button crearBotonVolver() {
        Button btn = new Button("← Volver");
        btn.styleProperty().bind(Bindings.concat(
                "-fx-font-size: ", stage.widthProperty().divide(70), "px;"
        ));
        return btn;
    }

    // ========================================
    // LABELS
    // ========================================

    public Label crearTituloSeccion(String texto) {
        Label lbl = new Label(texto);
        lbl.styleProperty().bind(Bindings.concat(
                "-fx-font-size: ", stage.widthProperty().divide(30), "px; -fx-font-weight: bold;"
        ));
        return lbl;
    }

    public Label crearLabelCampo(String texto) {
        Label lbl = new Label(texto);
        lbl.styleProperty().bind(Bindings.concat(
                "-fx-font-size: ", stage.widthProperty().divide(60), "px;"
        ));
        return lbl;
    }

    public Label crearLabelMensaje() {
        Label lbl = new Label("");
        lbl.setWrapText(true);
        lbl.setMaxWidth(600);
        lbl.setAlignment(Pos.CENTER);
        lbl.styleProperty().bind(Bindings.concat(
                "-fx-font-weight: bold; -fx-font-size: ", stage.widthProperty().divide(60), "px;"
        ));
        return lbl;
    }

    // ========================================
    // CAMPOS DE TEXTO
    // ========================================

    public TextField crearCampoTexto(String prompt) {
        TextField txt = new TextField();
        txt.setPromptText(prompt);
        txt.maxWidthProperty().bind(stage.widthProperty().divide(4));
        txt.prefHeightProperty().bind(stage.heightProperty().divide(20));
        txt.styleProperty().bind(Bindings.concat(
                "-fx-font-size: ", stage.widthProperty().divide(70), "px;"
        ));
        return txt;
    }

    // ========================================
    // MANEJO DE MENSAJES
    // ========================================

    public void mostrarMensajeError(Label label, String mensaje) {
        label.setText(mensaje);
        label.setTextFill(Color.RED);
        label.setVisible(true);
    }

    public void mostrarMensajeExito(Label label, String mensaje) {
        label.setText(mensaje);
        label.setTextFill(Color.GREEN);
        label.setVisible(true);
    }

    public void mostrarMensajeCarga(Label label, String mensaje) {
        label.setText(mensaje);
        label.setTextFill(Color.web("#2196F3"));
        label.setVisible(true);
    }

    // ========================================
    // ESTILOS
    // ========================================

    public void aplicarGradiente(VBox root, String colorInicio, String colorFin) {
        root.setStyle("-fx-background-color: linear-gradient(to bottom, " + colorInicio + " 0%, " + colorFin + " 100%);");
    }

    // ========================================
    // ✅ COMPONENTE DE MAPA SIMPLIFICADO
    // ========================================

    public VBox crearComponenteMapa(Ruta ruta) {
        VBox container = new VBox(15);
        container.setAlignment(Pos.CENTER);
        container.setPadding(new javafx.geometry.Insets(20));
        container.setMaxWidth(500);
        container.setStyle(
                "-fx-background-color: #FFFFFF; " +
                        "-fx-background-radius: 10; " +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 10, 0, 0, 2); " +
                        "-fx-padding: 20;"
        );

        // Título
        Label lblTitulo = new Label("📍 Información de la Ruta");
        lblTitulo.setStyle(
                "-fx-font-size: 20px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-text-fill: #2C3E50;"
        );

        // Info de distancia y tiempo
        HBox infoBox = new HBox(30);
        infoBox.setAlignment(Pos.CENTER);

        VBox distanciaBox = new VBox(5);
        distanciaBox.setAlignment(Pos.CENTER);
        Label lblDistanciaIcon = new Label("📏");
        lblDistanciaIcon.setStyle("-fx-font-size: 24px;");
        Label lblDistancia = new Label(ruta.distanciaTexto());
        lblDistancia.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #27AE60;");
        Label lblDistanciaLabel = new Label("Distancia");
        lblDistanciaLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7F8C8D;");
        distanciaBox.getChildren().addAll(lblDistanciaIcon, lblDistancia, lblDistanciaLabel);

        VBox tiempoBox = new VBox(5);
        tiempoBox.setAlignment(Pos.CENTER);
        Label lblTiempoIcon = new Label("⏱️");
        lblTiempoIcon.setStyle("-fx-font-size: 24px;");
        Label lblTiempo = new Label(ruta.tiempoTexto());
        lblTiempo.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #3498DB;");
        Label lblTiempoLabel = new Label("Tiempo estimado");
        lblTiempoLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #7F8C8D;");
        tiempoBox.getChildren().addAll(lblTiempoIcon, lblTiempo, lblTiempoLabel);

        infoBox.getChildren().addAll(distanciaBox, tiempoBox);

        // Separador
        Separator separator = new Separator();
        separator.setMaxWidth(400);
        separator.setStyle("-fx-background-color: #ECF0F1;");

        // Botón para abrir en Google Maps
        Button btnVerMapa = new Button("🗺️  Ver ruta en Google Maps");
        btnVerMapa.setStyle(
                "-fx-font-size: 16px; " +
                        "-fx-padding: 15 30; " +
                        "-fx-background-color: #2196F3; " +
                        "-fx-text-fill: white; " +
                        "-fx-background-radius: 8; " +
                        "-fx-font-weight: bold; " +
                        "-fx-cursor: hand; " +
                        "-fx-effect: dropshadow(gaussian, rgba(33,150,243,0.4), 10, 0, 0, 3);"
        );

        // Efecto hover
        btnVerMapa.setOnMouseEntered(e -> {
            btnVerMapa.setStyle(
                    "-fx-font-size: 16px; " +
                            "-fx-padding: 15 30; " +
                            "-fx-background-color: #1976D2; " +
                            "-fx-text-fill: white; " +
                            "-fx-background-radius: 8; " +
                            "-fx-font-weight: bold; " +
                            "-fx-cursor: hand; " +
                            "-fx-scale-x: 1.05; " +
                            "-fx-scale-y: 1.05; " +
                            "-fx-effect: dropshadow(gaussian, rgba(33,150,243,0.6), 15, 0, 0, 5);"
            );
        });

        btnVerMapa.setOnMouseExited(e -> {
            btnVerMapa.setStyle(
                    "-fx-font-size: 16px; " +
                            "-fx-padding: 15 30; " +
                            "-fx-background-color: #2196F3; " +
                            "-fx-text-fill: white; " +
                            "-fx-background-radius: 8; " +
                            "-fx-font-weight: bold; " +
                            "-fx-cursor: hand; " +
                            "-fx-effect: dropshadow(gaussian, rgba(33,150,243,0.4), 10, 0, 0, 3);"
            );
        });

        btnVerMapa.setOnAction(e -> abrirEnNavegador(ruta.linkMapa()));

        // Nota informativa
        Label lblNota = new Label("Se abrirá en tu navegador predeterminado");
        lblNota.setStyle("-fx-font-size: 11px; -fx-text-fill: #95A5A6; -fx-font-style: italic;");

        container.getChildren().addAll(
                lblTitulo,
                infoBox,
                separator,
                btnVerMapa,
                lblNota
        );

        return container;
    }

    private void abrirEnNavegador(String url) {
        try {
            java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
        } catch (Exception e) {
            System.err.println("Error al abrir navegador: " + e.getMessage());
        }
    }
}