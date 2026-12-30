package eco;

import java.util.EnumMap;
import java.util.Map;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** A lista de atalhos, por cima da janela. Clicar em um e apertar as teclas novas troca. */
final class PainelAtalhos extends StackPane {

    private static final String DICA = "Clique em um atalho e aperte as teclas novas.";

    private final Atalhos atalhos;
    private final Runnable aoMudar;
    private final Runnable fechar;
    private final Map<Atalhos.Acao, Button> botoes = new EnumMap<>(Atalhos.Acao.class);
    private final Label recado = new Label();
    /** A ação à espera das teclas novas, ou null. */
    private Atalhos.Acao esperando;

    PainelAtalhos(Atalhos atalhos, Runnable aoMudar, Runnable fechar) {
        this.atalhos = atalhos;
        this.aoMudar = aoMudar;
        this.fechar = fechar;
        getStyleClass().add("veu");

        var titulo = new Label("Atalhos");
        titulo.getStyleClass().add("titulo");
        var linhas = new VBox(4);
        for (Atalhos.Acao a : Atalhos.Acao.values()) {
            if (a == Atalhos.Acao.INICIO || a == Atalhos.Acao.NOVO) linhas.getChildren().add(new Region());
            var b = botao("", () -> esperar(a));
            b.getStyleClass().add("atalho");
            botoes.put(a, b);
            var espaco = new Region();
            HBox.setHgrow(espaco, Priority.ALWAYS);
            var linha = new HBox(new Label(a.nome), espaco, b);
            linha.getStyleClass().add("linha-atalho");
            linhas.getChildren().add(linha);
        }
        var fixos = new Label("Não mudam: Ctrl+Z desfaz, Ctrl+1 a 9 troca de quadro, Ctrl+Shift+1 a 9 manda a seleção, "
                + "Delete apaga e Esc sai.");
        fixos.getStyleClass().add("miudo");
        fixos.setWrapText(true);
        fixos.setMinHeight(Region.USE_PREF_SIZE);
        var rolagem = new ScrollPane(linhas);
        rolagem.getStyleClass().add("lista");
        rolagem.setFitToWidth(true);
        rolagem.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rolagem.setFocusTraversable(false);
        rolagem.setMinHeight(60);
        VBox.setVgrow(rolagem, Priority.ALWAYS);

        recado.setWrapText(true);
        recado.setMinHeight(Region.USE_PREF_SIZE);
        var espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        var pronto = botao("Fechar", fechar);
        pronto.getStyleClass().add("principal");
        var rodape = new HBox(botao("Restaurar padrão", this::restaurar), espaco, pronto);
        rodape.getStyleClass().add("botoes");

        var painel = new VBox(titulo, recado, rolagem, fixos, rodape);
        painel.getStyleClass().addAll("painel", "atalhos");
        painel.setPrefWidth(440);
        painel.setMaxSize(440, Region.USE_PREF_SIZE);
        setMargin(painel, new javafx.geometry.Insets(14));
        painel.setOnMousePressed(e -> {
            parar();
            e.consume();
        });
        getChildren().add(painel);
        setOnMousePressed(e -> fechar.run());
        addEventFilter(KeyEvent.KEY_PRESSED, this::tecla);
        addEventHandler(KeyEvent.ANY, e -> e.consume()); // nada daqui aciona os atalhos do menu
        parar();
    }

    private void esperar(Atalhos.Acao a) {
        parar();
        esperando = a;
        botoes.get(a).setText("Aperte as teclas…");
        botoes.get(a).getStyleClass().add("esperando");
        dizer("“" + a.nome + "”: aperte as teclas novas. Backspace deixa sem atalho, Esc desiste.", false);
        requestFocus();
    }

    private void parar() {
        esperando = null;
        botoes.forEach((a, b) -> {
            String t = atalhos.escrito(a);
            b.setText(t.isEmpty() ? "sem atalho" : t);
            b.getStyleClass().removeAll("esperando", "vazio");
            if (t.isEmpty()) b.getStyleClass().add("vazio");
        });
        dizer(DICA, false);
    }

    private void tecla(KeyEvent e) {
        e.consume();
        if (e.getCode() == KeyCode.ESCAPE) {
            if (esperando != null) parar();
            else fechar.run();
            return;
        }
        if (esperando == null || e.getCode().isModifierKey()) return;
        var a = esperando;
        if (e.getCode() == KeyCode.BACK_SPACE || e.getCode() == KeyCode.DELETE) {
            atalhos.tirar(a);
        } else {
            String problema = atalhos.trocar(a, e);
            if (problema != null) {
                dizer(problema + ". Tente outra, ou Esc para desistir.", true); // continua esperando
                return;
            }
        }
        parar();
        aoMudar.run();
        String t = atalhos.escrito(a);
        dizer("“" + a.nome + "” " + (t.isEmpty() ? "ficou sem atalho." : "agora é " + t + "."), false);
    }

    private void restaurar() {
        atalhos.restaurar();
        parar();
        aoMudar.run();
        dizer("Todos voltaram ao padrão.", false);
    }

    private void dizer(String t, boolean erro) {
        recado.setText(t);
        recado.getStyleClass().remove("erro");
        if (erro) recado.getStyleClass().add("erro");
    }

    private static Button botao(String texto, Runnable acao) {
        var b = new Button(texto);
        b.setFocusTraversable(false);
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setOnAction(e -> acao.run());
        return b;
    }
}
