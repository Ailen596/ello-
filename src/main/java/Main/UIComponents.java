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
    // COMPONENTE DE MAPA
    // ========================================

    public VBox crearComponenteMapa(Ruta ruta) {
        Label lblMapa = new Label("📍 Visualización del recorrido:");
        lblMapa.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 20 0 10 0;");

        // Info de la ruta
        Label lblInfo = new Label(String.format(
                "📏 Distancia: %s  |  ⏱️ Tiempo estimado: %s",
                ruta.distanciaTexto(),
                ruta.tiempoTexto()
        ));
        lblInfo.setStyle(
                "-fx-font-size: 14px; -fx-text-fill: #4CAF50; -fx-font-weight: bold; " +
                        "-fx-padding: 5 0 10 0; -fx-background-color: #E8F5E9; " +
                        "-fx-background-radius: 5; -fx-padding: 10;"
        );
        lblInfo.setMaxWidth(650);

        javafx.scene.web.WebView webView = new javafx.scene.web.WebView();
        webView.setPrefHeight(450);
        webView.setPrefWidth(650);

        String htmlContent = generarHTMLMapaIframe(ruta.linkMapa());
        webView.getEngine().loadContent(htmlContent);

        Button btnVerMapaCompleto = new Button("🗺️ Abrir en Google Maps");
        btnVerMapaCompleto.setStyle(
                "-fx-font-size: 13px; -fx-padding: 10 20; -fx-background-color: #2196F3; " +
                        "-fx-text-fill: white; -fx-background-radius: 5; -fx-font-weight: bold; " +
                        "-fx-cursor: hand;"
        );
        btnVerMapaCompleto.setOnAction(e -> abrirEnNavegador(ruta.linkMapa()));

        VBox container = new VBox(10, lblMapa, lblInfo, webView, btnVerMapaCompleto);
        container.setAlignment(Pos.CENTER);
        return container;
    }

    private String generarHTMLMapaIframe(String linkMapa) {
        String origen = "";
        String destino = "";

        if (linkMapa.contains("/dir/")) {
            try {
                String path = linkMapa.substring(linkMapa.indexOf("/dir/") + 5);
                String[] parts = path.split("/");
                if (parts.length >= 2) {
                    origen = parts[0];
                    destino = parts[1];
                }
            } catch (Exception e) {
                System.err.println("Error al parsear ruta: " + e.getMessage());
            }
        }

        String embedUrl;
        if (!origen.isEmpty() && !destino.isEmpty()) {
            try {
                String encodedOrigin = java.net.URLEncoder.encode(origen, java.nio.charset.StandardCharsets.UTF_8);
                String encodedDestination = java.net.URLEncoder.encode(destino, java.nio.charset.StandardCharsets.UTF_8);

                // Agregar idioma español y región Argentina
                embedUrl = String.format(
                        "https://www.google.com/maps/embed/v1/directions?key=%s&origin=%s&destination=%s&language=es&region=AR",
                        API_KEY, encodedOrigin, encodedDestination
                );
            } catch (Exception e) {
                embedUrl = generarMapaCentradoArgentina();
            }
        } else {
            // Si no hay ruta, mostrar mapa centrado en Argentina completa
            embedUrl = generarMapaCentradoArgentina();
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <style>
                * {
                    margin: 0;
                    padding: 0;
                    box-sizing: border-box;
                }
                body { 
                    background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                    overflow: hidden;
                    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                }
                .map-wrapper {
                    width: 100%%;
                    height: 100vh;
                    padding: 10px;
                    display: flex;
                    justify-content: center;
                    align-items: center;
                }
                .map-container {
                    width: 100%%;
                    height: 100%%;
                    border-radius: 12px;
                    overflow: hidden;
                    box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
                }
                iframe { 
                    width: 100%%; 
                    height: 100%%; 
                    border: none;
                }
            </style>
        </head>
        <body>
            <div class="map-wrapper">
                <div class="map-container">
                    <iframe src="%s" allowfullscreen loading="lazy"></iframe>
                </div>
            </div>
        </body>
        </html>
        """.formatted(embedUrl);
    }

    // AGREGAR ESTE MÉTODO NUEVO
    private String generarMapaCentradoArgentina() {
        // Centro geográfico de Argentina con zoom para ver todo el país
        return String.format(
                "https://www.google.com/maps/embed/v1/view?key=%s&center=-38.4161,-63.6167&zoom=5&language=es",
                API_KEY
        );
    }
    private void abrirEnNavegador(String url) {
        try {
            java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
        } catch (Exception e) {
            System.err.println("Error al abrir navegador: " + e.getMessage());
        }
    }
}
