package eco;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.control.IndexRange;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Path;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

/** O texto de um cartão com o Markdown básico já formatado: "# Título" e **negrito**. Só mostra; quem edita é o cartão. */
final class Formatado extends ScrollPane {

    private static final Pattern TITULO = Pattern.compile("(#{1,3})[ \\t]+(?=\\S)");
    private static final Pattern NEGRITO = Pattern.compile("\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*");

    /** Um pedaço do texto original com um mesmo jeito. Nível 0 é texto comum. */
    record Pedaco(int inicio, int fim, int nivel, boolean negrito) {}

    private final TextFlow linhas = new TextFlow();
    private final Path grifo = new Path();
    private final StackPane corpo;
    private List<Pedaco> pedacos = List.of();
    private int tamanho;
    private IndexRange marcado = new IndexRange(0, 0);

    Formatado() {
        getStyleClass().add("formatado");
        grifo.getStyleClass().add("grifo");
        grifo.setManaged(false);
        grifo.setMouseTransparent(true);
        var camadas = new Pane(grifo, linhas) {
            @Override
            public javafx.geometry.Orientation getContentBias() {
                return javafx.geometry.Orientation.HORIZONTAL;
            }

            @Override
            protected double computePrefHeight(double largura) {
                return linhas.prefHeight(largura);
            }

            @Override
            protected void layoutChildren() {
                linhas.resizeRelocate(0, 0, getWidth(), getHeight());
                grifar();
            }
        };
        corpo = new StackPane(camadas);
        corpo.getStyleClass().add("corpo");
        corpo.setAlignment(Pos.TOP_LEFT);
        corpo.setMinHeight(Region.USE_PREF_SIZE);
        setContent(corpo);
        setFitToWidth(true);
        setFitToHeight(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setFocusTraversable(false);
    }

    /** O texto cru separado em pedaços, sem as marcas. Dentro de um bloco de código, nada é formatado. */
    static List<Pedaco> separar(String texto) {
        var r = new ArrayList<Pedaco>();
        boolean codigo = false;
        for (int i = 0; i <= texto.length();) {
            int quebra = texto.indexOf('\n', i), fim = quebra < 0 ? texto.length() : quebra + 1;
            String linha = texto.substring(i, quebra < 0 ? fim : quebra);
            boolean cerca = linha.stripLeading().startsWith("```");
            int de = i, nivel = 0;
            if (!codigo && !cerca) {
                var t = TITULO.matcher(linha);
                if (t.lookingAt()) {
                    nivel = t.group(1).length();
                    de += t.end();
                }
                var n = NEGRITO.matcher(linha).region(de - i, linha.length());
                while (n.find()) {
                    juntar(r, de, i + n.start(), nivel, false);
                    juntar(r, i + n.start(1), i + n.end(1), nivel, true);
                    de = i + n.end();
                }
            }
            if (cerca) codigo = !codigo;
            juntar(r, de, fim, nivel, false);
            if (quebra < 0) break;
            i = fim;
        }
        return r;
    }

    private static void juntar(List<Pedaco> r, int de, int ate, int nivel, boolean negrito) {
        if (de < ate) r.add(new Pedaco(de, ate, nivel, negrito || nivel > 0));
    }

    /** Se há algo para formatar. Sem isso, o próprio campo de texto mostra igual. */
    static boolean tem(String texto) {
        return separar(texto).stream().anyMatch(Pedaco::negrito);
    }

    void mostrar(String texto) {
        pedacos = separar(texto);
        tamanho = texto.length();
        linhas.getChildren().setAll(pedacos.stream().map(p -> {
            var t = new Text(texto.substring(p.inicio, p.fim));
            t.getStyleClass().add("trecho");
            if (p.negrito) {
                t.getStyleClass().add("negrito");
                t.fontProperty().addListener((o, antes, fonte) -> engrossar(t));
            }
            if (p.nivel > 0) t.getStyleClass().add("titulo-" + p.nivel);
            return t;
        }).toList());
    }

    /** O JavaFX não acha o negrito de fontes variáveis, como a Adwaita Sans: aí um contorno da mesma cor faz o papel dele. */
    private static void engrossar(Text t) {
        t.getStyleClass().remove("engrossado");
        if (t.getFont().getStyle().contains("Bold")) return;
        t.setStrokeWidth(t.getFont().getSize() * 0.05);
        t.getStyleClass().add("engrossado");
    }

    /** Grifa este trecho do texto cru. */
    void marcar(IndexRange trecho) {
        marcado = trecho;
        grifar();
    }

    private void grifar() {
        int de = paraVista(marcado.getStart()), ate = paraVista(marcado.getEnd());
        if (de < ate) grifo.getElements().setAll(linhas.getRangeShape(de, ate, false));
        else grifo.getElements().clear();
    }

    /** Rola até o grifo, se ele não está à vista; sem grifo, até esta parte do texto (0 é o começo, 1 o fim). */
    void rolarAte(double parte) {
        applyCss();
        layout();
        grifar();
        double sobra = corpo.getHeight() - getViewportBounds().getHeight();
        if (sobra <= 0) return;
        if (grifo.getElements().isEmpty()) {
            setVvalue(parte);
            return;
        }
        Bounds g = corpo.sceneToLocal(grifo.localToScene(grifo.getBoundsInLocal()));
        double alto = getVvalue() * sobra, visivel = getViewportBounds().getHeight();
        if (g.getMinY() >= alto && g.getMaxY() <= alto + visivel) return;
        // Um grifo maior que o cartão aparece pelo começo.
        double y = g.getHeight() > visivel ? g.getMinY() - 4 : g.getCenterY() - visivel / 2;
        setVvalue(Math.clamp(y / sobra, 0, 1));
    }

    /** A posição no texto cru do que está neste ponto da cena. */
    int posicao(double x, double y) {
        Point2D p = linhas.sceneToLocal(x, y);
        if (p.getY() > linhas.getHeight()) return tamanho;
        int resta = linhas.getHitInfo(p).getInsertionIndex();
        for (Pedaco q : pedacos) {
            if (resta < q.fim - q.inicio) return q.inicio + resta;
            resta -= q.fim - q.inicio;
        }
        return tamanho;
    }

    /** Quantas letras à vista vêm antes desta posição do texto cru. */
    private int paraVista(int cru) {
        int n = 0;
        for (Pedaco p : pedacos) n += Math.clamp(cru - p.inicio, 0, p.fim - p.inicio);
        return n;
    }
}
