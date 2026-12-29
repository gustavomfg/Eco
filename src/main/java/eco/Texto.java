package eco;

import java.util.Locale;

import javafx.beans.value.ChangeListener;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.text.Text;

/** Texto solto no quadro. Dois cliques editam; clicar fora ou Esc termina. */
final class Texto extends Forma {

    static final double LETRA = 20, LINHA = 24;

    private final Text visivel = new Text();
    private final TextArea campo = new TextArea();
    private boolean editando;

    Texto(double x, double y, String conteudo) {
        visivel.getStyleClass().add("texto-solto");
        visivel.setTextOrigin(VPos.TOP);
        visivel.setPickOnBounds(true);
        campo.getStyleClass().add("campo-solto");
        campo.setVisible(false);
        campo.setText(conteudo);
        visivel.textProperty().bind(campo.textProperty());
        // O campo cresce junto com o que se digita.
        visivel.layoutBoundsProperty().addListener(o -> ajustar());
        ajustar();
        getChildren().addAll(visivel, campo);
        relocar(x, y);

        campo.textProperty().addListener(o -> {
            if (ouvinte != null) ouvinte.digitou(this);
        });
        campo.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                requestFocus();
                e.consume();
            }
        });
        setOnMouseClicked(e -> {
            if (!editando && e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) editar();
            e.consume();
        });
    }

    private void ajustar() {
        var b = visivel.getLayoutBounds();
        campo.setPrefSize(b.getWidth() + 2 * LETRA, b.getHeight() + LINHA);
    }

    String conteudo() {
        return campo.getText();
    }

    void trocar(String conteudo) {
        campo.setText(conteudo);
    }

    void editar() {
        String antes = conteudo();
        editando = true;
        visivel.setVisible(false);
        campo.setVisible(true);
        campo.requestFocus();
        campo.end();
        // Olha o foco da cena, e não o do campo: trocar de janela não pode encerrar a edição.
        var foco = getScene().focusOwnerProperty();
        foco.addListener(new ChangeListener<Node>() {
            @Override
            public void changed(javafx.beans.value.ObservableValue<? extends Node> o, Node velho, Node novo) {
                if (novo == campo) return;
                foco.removeListener(this);
                editando = false;
                campo.setVisible(false);
                visivel.setVisible(true);
                ouvinte.editou(Texto.this, antes);
            }
        });
    }

    @Override
    void puxar(double x, double y) {}

    @Override
    double tamanho() {
        return Double.MAX_VALUE;
    }

    @Override
    String svg() {
        if (conteudo().isBlank()) return "";
        var s = new StringBuilder("<text stroke=\"none\" fill=\"#1b1b1f\" xml:space=\"preserve\">");
        double y = getLayoutY() + LETRA; // no SVG, o y é o da base das letras
        for (String linha : conteudo().split("\n", -1)) {
            s.append(String.format(Locale.ROOT, "<tspan x=\"%.2f\" y=\"%.2f\">", getLayoutX(), y))
                    .append(escapar(linha)).append("</tspan>");
            y += LINHA;
        }
        return s.append("</text>").toString();
    }

    /** Um caractere que o XML não aceita (vindo de um colar) deixaria o desenho inteiro ilegível. */
    private static String escapar(String linha) {
        var s = new StringBuilder();
        linha.codePoints().forEach(c -> {
            switch (c) {
                case '&' -> s.append("&amp;");
                case '<' -> s.append("&lt;");
                case '>' -> s.append("&gt;");
                default -> {
                    boolean vale = c == '\t' || c >= 0x20 && c < 0xD800 || c > 0xDFFF && c < 0xFFFE || c > 0xFFFF;
                    if (vale) s.appendCodePoint(c);
                }
            }
        });
        return s.toString();
    }

    @Override
    String apagada() {
        return "Texto apagado";
    }
}
