package eco;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

import javafx.animation.PauseTransition;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.util.Duration;

/** O quadro infinito: a câmera (arrastar e zoom) e os cartões. */
final class Quadro extends Pane {

    private static final double ZOOM_MIN = 0.1, ZOOM_MAX = 5;
    private static final KeyCombination DESFAZER = KeyCombination.valueOf("Shortcut+Z");

    private record Apagado(Path naLixeira, String nome, String texto, double x, double y) {}

    private final Pasta pasta;
    private final Consumer<String> avisar;
    private final Runnable aoApagar;

    private final Pane mundo = new Pane();
    private final Translate camera = new Translate();
    private final Scale zoom = new Scale(1, 1);
    private final Deque<Apagado> apagados = new ArrayDeque<>();
    private final PauseTransition salvarLogo = new PauseTransition(Duration.millis(600));

    private double pegaX, pegaY;
    private boolean arrastando;

    Quadro(Pasta pasta, Consumer<String> avisar, Runnable aoApagar) {
        this.pasta = pasta;
        this.avisar = avisar;
        this.aoApagar = aoApagar;
        getStyleClass().add("quadro");
        setFocusTraversable(true);
        mundo.getTransforms().addAll(camera, zoom);
        mundo.setPickOnBounds(false);
        getChildren().add(mundo);
        salvarLogo.setOnFinished(e -> salvar());

        setOnMousePressed(this::pegar);
        setOnMouseDragged(this::arrastar);
        setOnMouseReleased(e -> arrastando = false);
        setOnMouseClicked(e -> {
            if (e.getTarget() == this && e.getButton() == MouseButton.PRIMARY
                    && e.getClickCount() == 2 && e.isStillSincePress()) {
                criar(e.getX(), e.getY());
            }
        });
        addEventFilter(ScrollEvent.SCROLL, this::rolar);
        setOnKeyPressed(this::tecla);
    }

    ObservableList<Node> cartoes() {
        return mundo.getChildren();
    }

    void carregar() throws IOException {
        List<String> nomes = pasta.cartoes();
        int semLugar = 0;
        for (String nome : nomes) {
            double[] p = pasta.posicao(nome);
            if (p == null) {
                // .md posto na pasta à mão: aparece em fila, sem ficar um sobre o outro.
                p = new double[] {60 + (semLugar % 4) * 290, 60 + (semLugar / 4) * 200};
                semLugar++;
            }
            try {
                adicionar(nome, pasta.ler(nome), p[0], p[1]);
            } catch (IOException e) {
                avisar.accept("Não consegui ler " + nome);
            }
        }
    }

    /** Grava os textos alterados. Devolve false se algum não pôde ser salvo. */
    boolean salvar() {
        salvarLogo.stop();
        boolean ok = true;
        for (Node n : cartoes()) ok &= salvar((Cartao) n);
        return ok;
    }

    private boolean salvar(Cartao c) {
        if (!c.alterado) return true;
        try {
            pasta.escrever(c.nome, c.texto.getText());
            c.alterado = false;
            return true;
        } catch (IOException e) {
            avisar.accept("Não consegui salvar " + c.nome);
            return false;
        }
    }

    void desfazerApagar() {
        Apagado a = apagados.peek();
        if (a == null) return;
        try {
            String nome = pasta.restaurar(a.naLixeira, a.nome);
            apagados.pop();
            Cartao c = adicionar(nome, a.texto, a.x, a.y);
            guardarPosicao(c);
            c.requestFocus();
        } catch (IOException e) {
            avisar.accept("Não consegui trazer o cartão de volta");
        }
    }

    private void criar(double x, double y) {
        var p = mundo.parentToLocal(x, y);
        String nome = pasta.nomeLivre();
        try {
            pasta.escrever(nome, "");
        } catch (IOException e) {
            avisar.accept("Não consegui criar o cartão");
            return;
        }
        Cartao c = adicionar(nome, "", p.getX() - Cartao.LARGURA / 2, p.getY() - Cartao.ALTURA / 2);
        guardarPosicao(c);
        c.texto.requestFocus();
    }

    private Cartao adicionar(String nome, String texto, double x, double y) {
        var ref = new Cartao[1];
        var c = new Cartao(nome, texto, x, y, () -> guardarPosicao(ref[0]), () -> apagar(ref[0]));
        ref[0] = c;
        c.texto.textProperty().addListener((o, antes, depois) -> {
            c.alterado = true;
            salvarLogo.playFromStart();
        });
        cartoes().add(c);
        return c;
    }

    private void apagar(Cartao c) {
        if (!salvar(c)) return;
        try {
            Path onde = pasta.apagar(c.nome);
            apagados.push(new Apagado(onde, c.nome, c.texto.getText(), c.getLayoutX(), c.getLayoutY()));
        } catch (IOException e) {
            avisar.accept("Não consegui apagar o cartão");
            return;
        }
        requestFocus();
        cartoes().remove(c);
        aoApagar.run();
    }

    private void guardarPosicao(Cartao c) {
        try {
            pasta.guardarPosicao(c.nome, c.getLayoutX(), c.getLayoutY());
        } catch (IOException e) {
            avisar.accept("Não consegui salvar a posição do cartão");
        }
    }

    private void pegar(MouseEvent e) {
        if (e.getTarget() != this) return;
        requestFocus();
        pegaX = e.getX() - camera.getX();
        pegaY = e.getY() - camera.getY();
        arrastando = true;
    }

    private void arrastar(MouseEvent e) {
        if (!arrastando) return;
        camera.setX(e.getX() - pegaX);
        camera.setY(e.getY() - pegaY);
    }

    private void rolar(ScrollEvent e) {
        for (Node n : cartoes()) if (n.isHover() && ((Cartao) n).querScroll()) return;
        double antes = zoom.getX();
        double depois = Math.clamp(antes * Math.exp(e.getDeltaY() * 0.0025), ZOOM_MIN, ZOOM_MAX);
        var p = sceneToLocal(e.getSceneX(), e.getSceneY());
        // O ponto sob o cursor fica parado.
        camera.setX(p.getX() - (p.getX() - camera.getX()) * depois / antes);
        camera.setY(p.getY() - (p.getY() - camera.getY()) * depois / antes);
        zoom.setX(depois);
        zoom.setY(depois);
        e.consume();
    }

    /** Só chega aqui o que o texto em edição não usou; ainda assim, digitar 0 não pode mexer no quadro. */
    private void tecla(KeyEvent e) {
        if (e.getTarget() instanceof javafx.scene.control.TextInputControl) return;
        if (e.getCode() == KeyCode.DIGIT0 || e.getCode() == KeyCode.NUMPAD0) {
            camera.setX(0);
            camera.setY(0);
            zoom.setX(1);
            zoom.setY(1);
        } else if (DESFAZER.match(e)) {
            desfazerApagar();
        }
    }
}
