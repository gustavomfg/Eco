package eco;

import java.util.function.UnaryOperator;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** O painel que pergunta o nome de um quadro, por cima da janela. Enter confirma, Esc desiste. */
final class PedirNome extends StackPane {

    private final TextField campo = new TextField();
    private final Label erro = new Label();
    private final UnaryOperator<String> confirmar;
    private final Runnable fechar;

    /** confirmar recebe o nome e devolve o que há de errado com ele, ou null se deu certo. */
    PedirNome(String titulo, String acao, String nome, UnaryOperator<String> confirmar, Runnable fechar) {
        this.confirmar = confirmar;
        this.fechar = fechar;
        getStyleClass().add("veu");

        var cabeca = new Label(titulo);
        cabeca.getStyleClass().add("titulo");
        campo.setText(nome);
        campo.setPromptText("Nome do quadro");
        campo.setPrefColumnCount(24);
        campo.textProperty().addListener(o -> mostrarErro(null));
        erro.getStyleClass().add("erro");
        erro.setWrapText(true);
        mostrarErro(null);

        var sim = botao(acao, this::tentar);
        sim.getStyleClass().add("principal");
        var botoes = new HBox(botao("Cancelar", fechar), sim);
        botoes.getStyleClass().add("botoes");

        var painel = new VBox(cabeca, campo, erro, botoes);
        painel.getStyleClass().add("painel");
        painel.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        painel.setOnMousePressed(e -> e.consume());
        getChildren().add(painel);

        setOnMousePressed(e -> fechar.run());
        addEventFilter(KeyEvent.KEY_PRESSED, this::tecla);
    }

    void focar() {
        campo.requestFocus();
        campo.selectAll();
    }

    private void tecla(KeyEvent e) {
        if (e.getCode() == KeyCode.ENTER) tentar();
        else if (e.getCode() == KeyCode.ESCAPE) fechar.run();
        else if (e.getCode() != KeyCode.TAB) return; // o Tab levaria o cursor para os cartões atrás
        e.consume();
    }

    private void tentar() {
        String problema = confirmar.apply(campo.getText().strip());
        if (problema == null) fechar.run();
        else mostrarErro(problema);
    }

    private void mostrarErro(String texto) {
        erro.setText(texto);
        erro.setVisible(texto != null);
        erro.setManaged(texto != null);
    }

    private static Button botao(String texto, Runnable acao) {
        var b = new Button(texto);
        b.setFocusTraversable(false);
        b.setOnAction(e -> acao.run());
        return b;
    }
}
