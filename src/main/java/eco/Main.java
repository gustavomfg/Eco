package eco;

import java.io.IOException;
import java.nio.file.Path;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;

public final class Main extends Application {

    private final Label mensagem = new Label();
    private final Button desfazer = new Button("Desfazer");
    private final HBox aviso = new HBox(mensagem, desfazer);
    private final PauseTransition sumir = new PauseTransition(Duration.seconds(6));
    private Quadro quadro;

    @Override
    public void start(Stage janela) throws IOException {
        // Outra pasta pode ser passada como argumento; sem ele, ~/Eco/meu-quadro.
        var argumentos = getParameters().getRaw();
        Path onde = argumentos.isEmpty()
                ? Path.of(System.getProperty("user.home"), "Eco", "meu-quadro")
                : Path.of(argumentos.getFirst());

        quadro = new Quadro(new Pasta(onde), t -> avisar(t, false), () -> avisar("Cartão apagado", true));

        var dica = new Label("Dois cliques para criar um cartão");
        dica.getStyleClass().add("dica");
        dica.setMouseTransparent(true);
        dica.visibleProperty().bind(Bindings.isEmpty(quadro.cartoes()));

        aviso.getStyleClass().add("aviso");
        aviso.setVisible(false);
        aviso.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(aviso, Pos.BOTTOM_CENTER);
        desfazer.managedProperty().bind(desfazer.visibleProperty());
        desfazer.setFocusTraversable(false);
        desfazer.setOnAction(e -> {
            aviso.setVisible(false);
            quadro.desfazerApagar();
        });
        sumir.setOnFinished(e -> aviso.setVisible(false));

        var cena = new Scene(new StackPane(quadro, dica, aviso), 1200, 800);
        cena.getStylesheets().add(Main.class.getResource("eco.css").toExternalForm());

        quadro.carregar();
        janela.setTitle("Eco");
        janela.setScene(cena);
        // Se não deu para salvar, a janela fica aberta para o texto não se perder.
        janela.setOnCloseRequest(e -> {
            if (!quadro.salvar()) e.consume();
        });
        janela.show();
        quadro.requestFocus();
    }

    private void avisar(String texto, boolean comDesfazer) {
        mensagem.setText(texto);
        desfazer.setVisible(comDesfazer);
        aviso.setVisible(true);
        sumir.playFromStart();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
