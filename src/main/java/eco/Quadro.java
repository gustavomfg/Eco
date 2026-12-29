package eco;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ObservableList;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.util.Duration;

/** O quadro infinito: a câmera (arrastar e zoom), os cartões e os traços por cima deles. */
final class Quadro extends Pane {

    private static final double ZOOM_MIN = 0.1, ZOOM_MAX = 5;
    private static final KeyCombination DESFAZER = KeyCombination.valueOf("Shortcut+Z");

    private final Pasta pasta;
    private final Consumer<String> avisar;
    private final BiConsumer<String, Runnable> aoApagar;

    private final Fundo fundo = new Fundo();
    private final Pane cartoes = new Pane();
    private final Pane tracos = new Pane();
    private final Pane mundo = new Pane(cartoes, tracos);
    private final Translate camera = new Translate();
    private final Scale zoom = new Scale(1, 1);
    final ObjectProperty<Ferramenta> ferramenta = new SimpleObjectProperty<>(Ferramenta.SELECIONAR);
    final BooleanBinding vazio = Bindings.isEmpty(cartoes.getChildren()).and(Bindings.isEmpty(tracos.getChildren()));

    /** Como voltar atrás em cada ação, da mais nova para a mais antiga. Cada uma diz se deu certo. */
    private final Deque<BooleanSupplier> desfazer = new ArrayDeque<>();
    private final PauseTransition salvarLogo = new PauseTransition(Duration.millis(600));

    private double pegaX, pegaY;
    private boolean arrastando;
    private Traco riscando;
    private boolean desenhoAlterado;

    /** aoApagar recebe o que dizer e como desfazer aquela exclusão. */
    Quadro(Pasta pasta, Consumer<String> avisar, BiConsumer<String, Runnable> aoApagar) {
        this.pasta = pasta;
        this.avisar = avisar;
        this.aoApagar = aoApagar;
        getStyleClass().add("quadro");
        setFocusTraversable(true);
        mundo.getTransforms().addAll(camera, zoom);
        for (Pane camada : List.of(mundo, cartoes, tracos)) camada.setPickOnBounds(false);
        getChildren().addAll(fundo, mundo);
        fundo.widthProperty().bind(widthProperty());
        fundo.heightProperty().bind(heightProperty());
        for (var muda : List.of(widthProperty(), heightProperty(), backgroundProperty(),
                camera.xProperty(), camera.yProperty(), zoom.xProperty())) {
            muda.addListener(o -> desenharFundo());
        }
        salvarLogo.setOnFinished(e -> salvar());

        setOnMousePressed(this::pegar);
        setOnMouseDragged(this::arrastar);
        setOnMouseReleased(this::soltar);
        setOnMouseClicked(e -> {
            if (ferramenta.get() == Ferramenta.SELECIONAR && e.getTarget() == this && e.getButton() == MouseButton.PRIMARY
                    && e.getClickCount() == 2 && e.isStillSincePress()) {
                criar(e.getX(), e.getY());
            }
        });
        addEventFilter(ScrollEvent.SCROLL, this::rolar);
        setOnKeyPressed(this::tecla);
        ferramenta.addListener((o, antes, agora) -> {
            // Com o lápis, os cartões deixam o mouse passar: dá para riscar por cima deles.
            mundo.setMouseTransparent(agora == Ferramenta.LAPIS);
            setCursor(agora == Ferramenta.LAPIS ? Cursor.CROSSHAIR : null);
            requestFocus();
        });
    }

    ObservableList<Node> cartoes() {
        return cartoes.getChildren();
    }

    ObservableList<Node> tracos() {
        return tracos.getChildren();
    }

    void setFundo(Fundo.Tipo tipo) {
        fundo.tipo = tipo;
        desenharFundo();
    }

    private void desenharFundo() {
        fundo.desenhar(camera.getX(), camera.getY(), zoom.getX(), corDoFundo());
    }

    /** A cor vem do CSS, conforme o tema. */
    private Color corDoFundo() {
        var b = getBackground();
        return b != null && !b.getFills().isEmpty() && b.getFills().getFirst().getFill() instanceof Color c
                ? c : Color.WHITE;
    }

    /** O quadro inteiro numa imagem, no dobro do tamanho, seja qual for a posição da câmera. Não pode estar vazio. */
    WritableImage imagem() {
        requestFocus(); // sem seleção nem cursor de texto na foto
        // Tema recém-trocado ou cartão recém-criado: a foto não pode sair antes de a tela se atualizar.
        getScene().getRoot().applyCss();
        getScene().getRoot().layout();
        double x = camera.getX(), y = camera.getY(), z = zoom.getX();
        try {
            olhar(0, 0, 1);
            var tudo = new ArrayList<Node>(cartoes());
            tudo.addAll(tracos());
            Bounds b = tudo.getFirst().getBoundsInParent();
            for (Node n : tudo) {
                Bounds c = n.getBoundsInParent();
                double x0 = Math.min(b.getMinX(), c.getMinX()), y0 = Math.min(b.getMinY(), c.getMinY());
                b = new BoundingBox(x0, y0,
                        Math.max(b.getMaxX(), c.getMaxX()) - x0, Math.max(b.getMaxY(), c.getMaxY()) - y0);
            }
            double margem = 40, w = b.getWidth() + 2 * margem, h = b.getHeight() + 2 * margem;
            // Quadros enormes saem menores, para a imagem caber na memória.
            double escala = Math.min(2, 8000 / Math.max(w, h));
            var opcoes = new SnapshotParameters();
            opcoes.setFill(corDoFundo());
            opcoes.setTransform(new Scale(escala, escala));
            opcoes.setViewport(new javafx.geometry.Rectangle2D(
                    (b.getMinX() - margem) * escala, (b.getMinY() - margem) * escala, w * escala, h * escala));
            return mundo.snapshot(opcoes, null);
        } finally {
            olhar(x, y, z);
        }
    }

    private void olhar(double x, double y, double z) {
        camera.setX(x);
        camera.setY(y);
        zoom.setX(z);
        zoom.setY(z);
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
        carregarDesenho();
    }

    private void carregarDesenho() throws IOException {
        String svg;
        try {
            svg = pasta.lerDesenho();
            if (svg.isBlank()) return;
            for (List<Point2D> pontos : Desenho.deSvg(svg)) {
                Traco t = novoTraco();
                for (Point2D p : pontos) t.adicionar(p.getX(), p.getY());
                tracos().add(t);
            }
        } catch (IOException e) {
            pasta.separarDesenho();
            avisar.accept("Não consegui ler o desenho; guardei o arquivo como \"desenho ilegível\"");
        }
    }

    /** Grava os textos e o desenho, se mudaram. Devolve false se algo não pôde ser salvo. */
    boolean salvar() {
        salvarLogo.stop();
        boolean ok = true;
        for (Node n : cartoes()) ok &= salvar((Cartao) n);
        return ok & salvarDesenho();
    }

    private boolean salvarDesenho() {
        if (!desenhoAlterado) return true;
        try {
            pasta.escreverDesenho(Desenho.paraSvg(tracos().stream().map(n -> ((Traco) n).pontos()).toList()));
            desenhoAlterado = false;
            return true;
        } catch (IOException e) {
            avisar.accept("Não consegui salvar o desenho");
            return false;
        }
    }

    private void desenhoMudou() {
        desenhoAlterado = true;
        salvarLogo.playFromStart();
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

    private void desfazer(BooleanSupplier acao) {
        if (acao != null && desfazer.contains(acao) && acao.getAsBoolean()) desfazer.remove(acao);
    }

    private boolean restaurar(Path naLixeira, String antigo, String texto, double x, double y) {
        try {
            String nome = pasta.restaurar(naLixeira, antigo);
            Cartao c = adicionar(nome, texto, x, y);
            guardarPosicao(c);
            c.requestFocus();
            return true;
        } catch (IOException e) {
            avisar.accept("Não consegui trazer o cartão de volta");
            return false;
        }
    }

    private Traco novoTraco() {
        var ref = new Traco[1];
        ref[0] = new Traco((x, y) -> {
            desenhoMudou();
            desfazer.push(() -> {
                ref[0].relocar(x, y);
                desenhoMudou();
                return true;
            });
        }, () -> apagar(ref[0]));
        return ref[0];
    }

    private void apagar(Traco t) {
        int lugar = tracos().indexOf(t);
        requestFocus();
        tracos().remove(t);
        desenhoMudou();
        BooleanSupplier volta = () -> {
            tracos().add(Math.min(lugar, tracos().size()), t);
            desenhoMudou();
            t.requestFocus();
            return true;
        };
        desfazer.push(volta);
        aoApagar.accept("Traço apagado", () -> desfazer(volta));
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
        Path onde;
        try {
            onde = pasta.apagar(c.nome);
        } catch (IOException e) {
            avisar.accept("Não consegui apagar o cartão");
            return;
        }
        requestFocus();
        cartoes().remove(c);
        BooleanSupplier volta = () -> restaurar(onde, c.nome, c.texto.getText(), c.getLayoutX(), c.getLayoutY());
        desfazer.push(volta);
        aoApagar.accept("Cartão apagado", () -> desfazer(volta));
    }

    private void guardarPosicao(Cartao c) {
        try {
            pasta.guardarPosicao(c.nome, c.getLayoutX(), c.getLayoutY());
        } catch (IOException e) {
            avisar.accept("Não consegui salvar a posição do cartão");
        }
    }

    private void pegar(MouseEvent e) {
        if (e.getTarget() != this || riscando != null) return;
        requestFocus();
        if (ferramenta.get() == Ferramenta.LAPIS && e.getButton() == MouseButton.PRIMARY) {
            var p = mundo.parentToLocal(e.getX(), e.getY());
            riscando = novoTraco();
            riscando.adicionar(p.getX(), p.getY());
            tracos().add(riscando);
            return;
        }
        pegaX = e.getX() - camera.getX();
        pegaY = e.getY() - camera.getY();
        arrastando = true;
    }

    private void arrastar(MouseEvent e) {
        if (riscando != null) {
            var p = mundo.parentToLocal(e.getX(), e.getY());
            // Pontos colados demais só deixam a linha tremida e o arquivo grande.
            if (p.distance(riscando.ultimo()) * zoom.getX() >= 2) riscando.adicionar(p.getX(), p.getY());
        } else if (arrastando) {
            camera.setX(e.getX() - pegaX);
            camera.setY(e.getY() - pegaY);
        }
    }

    private void soltar(MouseEvent e) {
        arrastando = false;
        if (riscando == null || e.getButton() != MouseButton.PRIMARY) return;
        Traco feito = riscando;
        riscando = null;
        desenhoMudou();
        desfazer.push(() -> {
            if (feito.isFocused()) requestFocus();
            tracos().remove(feito);
            desenhoMudou();
            return true;
        });
    }

    private void rolar(ScrollEvent e) {
        for (Node n : cartoes()) if (n.isHover() && ((Cartao) n).querScroll()) return;
        double antes = zoom.getX();
        double depois = Math.clamp(antes * Math.exp(e.getDeltaY() * 0.0025), ZOOM_MIN, ZOOM_MAX);
        var p = sceneToLocal(e.getSceneX(), e.getSceneY());
        // O ponto sob o cursor fica parado.
        olhar(p.getX() - (p.getX() - camera.getX()) * depois / antes,
                p.getY() - (p.getY() - camera.getY()) * depois / antes, depois);
        e.consume();
    }

    /** Só chega aqui o que o texto em edição não usou; ainda assim, digitar 0 não pode mexer no quadro. */
    private void tecla(KeyEvent e) {
        if (e.getTarget() instanceof javafx.scene.control.TextInputControl) return;
        if (e.getCode() == KeyCode.DIGIT0 || e.getCode() == KeyCode.NUMPAD0) {
            olhar(0, 0, 1);
        } else if (DESFAZER.match(e)) {
            if (riscando == null) desfazer(desfazer.peek());
        } else if (e.getCode() == KeyCode.ESCAPE) {
            ferramenta.set(Ferramenta.SELECIONAR);
            requestFocus();
        } else if (!e.isShortcutDown() && !e.isAltDown()) {
            for (Ferramenta f : Ferramenta.values()) if (f.tecla == e.getCode()) ferramenta.set(f);
        }
    }
}
