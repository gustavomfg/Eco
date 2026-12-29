package eco;

import java.util.function.UnaryOperator;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Um painel por cima da janela, com um campo ou só para confirmar. Enter confirma, Esc desiste. */
final class Pergunta extends StackPane {

    private final TextField campo;
    private final Label erro = new Label();
    private final boolean temCampo;
    private final UnaryOperator<String> confirmar;
    private final Runnable fechar;

    /**
     * O meio e a dica podem ser null, e sem dica não há campo. confirmar recebe o que foi escrito e devolve o
     * que há de errado, ou null se deu certo. Sem confirmar, é só um recado.
     */
    Pergunta(String titulo, Node meio, String dica, String valor, String acao, UnaryOperator<String> confirmar,
            Runnable fechar) {
        this(titulo, meio, dica, valor, acao, confirmar, fechar, new TextField());
    }

    /** O campo pode ser um de senha, que não mostra o que se escreve. */
    Pergunta(String titulo, Node meio, String dica, String valor, String acao, UnaryOperator<String> confirmar,
            Runnable fechar, TextField campo) {
        this.campo = campo;
        this.confirmar = confirmar;
        this.fechar = fechar;
        getStyleClass().add("veu");

        var cabeca = new Label(titulo);
        cabeca.getStyleClass().add("titulo");
        campo.setText(valor);
        campo.setPromptText(dica);
        campo.setPrefColumnCount(24);
        campo.textProperty().addListener(o -> mostrarErro(null));
        erro.getStyleClass().add("erro");
        erro.setWrapText(true);
        mostrarErro(null);

        var sim = botao(acao, this::tentar);
        sim.getStyleClass().add("principal");
        var botoes = new HBox(sim);
        if (confirmar != null) botoes.getChildren().addFirst(botao("Cancelar", fechar));
        botoes.getStyleClass().add("botoes");

        var painel = new VBox(cabeca);
        if (meio != null) painel.getChildren().add(meio);
        temCampo = dica != null;
        if (temCampo) painel.getChildren().add(campo);
        painel.getChildren().addAll(erro, botoes);
        painel.getStyleClass().add("painel");
        painel.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        painel.setOnMousePressed(e -> e.consume());
        getChildren().add(painel);

        setOnMousePressed(e -> fechar.run());
        addEventFilter(KeyEvent.KEY_PRESSED, this::tecla);
        // O que o campo não usou não chega aos atalhos do menu.
        addEventHandler(KeyEvent.ANY, e -> e.consume());
    }

    void focar() {
        if (!temCampo) {
            requestFocus();
            return;
        }
        campo.requestFocus();
        campo.selectAll();
    }

    private void tecla(KeyEvent e) {
        if (e.getCode() == KeyCode.ENTER) tentar();
        else if (e.getCode() == KeyCode.ESCAPE) fechar.run();
        else if (e.getCode() == KeyCode.TAB) proximoCampo(); // sozinho, o Tab levaria o cursor para os cartões atrás
        else return;
        e.consume();
    }

    /** O meio também pode ter campos. */
    private void proximoCampo() {
        var campos = java.util.List.copyOf(lookupAll(".text-field"));
        if (campos.size() < 2) return;
        campos.get((campos.indexOf(getScene().getFocusOwner()) + 1) % campos.size()).requestFocus();
    }

    private void tentar() {
        String problema = confirmar == null ? null : confirmar.apply(campo.getText().strip());
        if (problema == null) fechar.run();
        else mostrarErro(problema);
    }

    void mostrarErro(String texto) {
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
