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
import javafx.beans.value.ChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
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

/** O quadro infinito: a câmera (arrastar e zoom), os cartões e as formas por cima deles. */
final class Quadro extends Pane implements Forma.Ouvinte {

    private static final double ZOOM_MIN = 0.1, ZOOM_MAX = 5;
    private static final KeyCombination DESFAZER = KeyCombination.valueOf("Shortcut+Z");

    private final Pasta pasta;
    private final Consumer<String> avisar;
    private final BiConsumer<String, Runnable> aoApagar;

    private final Fundo fundo = new Fundo();
    private final Pane cartoes = new Pane();
    private final Pane formas = new Pane();
    private final Translate camera = new Translate();
    private final Scale zoom = new Scale(1, 1);
    private final Moldura moldura = new Moldura(zoom.xProperty(), this::redimensionou);
    private final Pontas pontas = new Pontas(zoom.xProperty(), this::redimensionou);
    private final Pane mundo = new Pane(cartoes, formas, moldura, pontas);
    private final ChangeListener<Node> foco = (o, antes, agora) -> {
        Forma escolhida = agora instanceof Forma f && formas().contains(f) ? f : null;
        moldura.envolver(escolhida);
        pontas.mostrar(escolhida instanceof Seta s ? s : null);
    };
    final ObjectProperty<Ferramenta> ferramenta = new SimpleObjectProperty<>(Ferramenta.SELECIONAR);
    final BooleanBinding vazio = Bindings.isEmpty(cartoes.getChildren()).and(Bindings.isEmpty(formas.getChildren()));

    /** Como voltar atrás em cada ação, da mais nova para a mais antiga. Cada uma diz se deu certo. */
    private final Deque<BooleanSupplier> desfazer = new ArrayDeque<>();
    private final PauseTransition salvarLogo = new PauseTransition(Duration.millis(600));

    /** Com o que desenhar a próxima forma. */
    Pincel pincel = Pincel.PADRAO;

    private double pegaX, pegaY;
    private boolean arrastando;
    private Forma fazendo;
    private boolean desenhoAlterado;

    /** aoApagar recebe o que dizer e como desfazer aquela exclusão. */
    Quadro(Pasta pasta, Consumer<String> avisar, BiConsumer<String, Runnable> aoApagar) {
        this.pasta = pasta;
        this.avisar = avisar;
        this.aoApagar = aoApagar;
        getStyleClass().add("quadro");
        setFocusTraversable(true);
        mundo.getTransforms().addAll(camera, zoom);
        for (Pane camada : List.of(mundo, cartoes, formas)) camada.setPickOnBounds(false);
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
        // O desenho selecionado é o que tem o foco.
        sceneProperty().addListener((o, antes, agora) -> {
            if (antes != null) antes.focusOwnerProperty().removeListener(foco);
            if (agora != null) agora.focusOwnerProperty().addListener(foco);
        });
        ferramenta.addListener((o, antes, agora) -> {
            // Desenhando, os cartões deixam o mouse passar: dá para riscar por cima deles.
            mundo.setMouseTransparent(agora != Ferramenta.SELECIONAR);
            setCursor(switch (agora) {
                case SELECIONAR -> null;
                case TEXTO -> Cursor.TEXT;
                default -> Cursor.CROSSHAIR;
            });
            requestFocus();
        });
    }

    ObservableList<Node> cartoes() {
        return cartoes.getChildren();
    }

    ObservableList<Node> formas() {
        return formas.getChildren();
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
            tudo.addAll(formas());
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
            for (Forma f : Desenho.deSvg(svg)) incluir(f);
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
            pasta.escreverDesenho(Desenho.paraSvg(formas().stream().map(n -> (Forma) n).toList()));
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

    private void incluir(Forma f) {
        f.ouvinte = this;
        formas().add(f);
    }

    /** Tira do quadro e devolve como pôr de volta no mesmo lugar. */
    private BooleanSupplier retirar(Forma f) {
        int lugar = formas().indexOf(f);
        formas().remove(f);
        desenhoMudou();
        return () -> {
            formas().add(Math.min(lugar, formas().size()), f);
            desenhoMudou();
            f.requestFocus();
            return true;
        };
    }

    private void desfazerCriacao(Forma f) {
        desfazer.push(() -> {
            if (f.isFocused()) requestFocus();
            formas().remove(f);
            desenhoMudou();
            return true;
        });
    }

    private void redimensionou(Forma f, Runnable voltar) {
        desenhoMudou();
        desfazer.push(() -> {
            voltar.run();
            desenhoMudou();
            return true;
        });
    }

    void pintar(Forma f, Pincel novo) {
        Pincel antes = f.pincel.get();
        if (novo.equals(antes)) return;
        f.pintar(novo);
        desenhoMudou();
        desfazer.push(() -> {
            f.pintar(antes);
            desenhoMudou();
            return true;
        });
    }

    @Override
    public void moveu(Forma f, double x, double y) {
        desenhoMudou();
        desfazer.push(() -> {
            f.relocar(x, y);
            desenhoMudou();
            return true;
        });
    }

    @Override
    public void apagar(Forma f) {
        requestFocus();
        BooleanSupplier volta = retirar(f);
        desfazer.push(volta);
        aoApagar.accept(f.apagada(), () -> desfazer(volta));
    }

    @Override
    public void digitou(Texto t) {
        desenhoMudou();
    }

    @Override
    public void editou(Texto t, String antes) {
        String agora = t.conteudo();
        if (agora.isBlank()) {
            // Texto vazio não fica no quadro. Se antes tinha algo, o desfazer traz de volta.
            BooleanSupplier volta = retirar(t);
            if (antes.isBlank()) return;
            desfazer.push(() -> {
                t.trocar(antes);
                return volta.getAsBoolean();
            });
        } else if (antes.isBlank()) {
            desfazerCriacao(t);
        } else if (!agora.equals(antes)) {
            desfazer.push(() -> {
                t.trocar(antes);
                return true;
            });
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
        if (e.getTarget() != this || fazendo != null) return;
        requestFocus();
        if (ferramenta.get() != Ferramenta.SELECIONAR && e.getButton() == MouseButton.PRIMARY) {
            var p = mundo.parentToLocal(e.getX(), e.getY());
            comecar(p.getX(), p.getY());
            return;
        }
        pegaX = e.getX() - camera.getX();
        pegaY = e.getY() - camera.getY();
        arrastando = true;
    }

    private void comecar(double x, double y) {
        if (ferramenta.get() == Ferramenta.TEXTO) {
            // Um pouco para trás: o segundo clique de um duplo cai dentro do campo, não ao lado.
            var t = new Texto(x - 3, y - Texto.LETRA * Texto.LINHA / 2, Texto.LETRA, "");
            incluir(t);
            ferramenta.set(Ferramenta.SELECIONAR);
            t.editar();
            return;
        }
        fazendo = switch (ferramenta.get()) {
            case RETANGULO -> new Retangulo(x, y);
            case SETA -> new Seta(x, y);
            default -> new Traco(x, y);
        };
        fazendo.pintar(fazendo instanceof Traco ? pincel : new Pincel(pincel.grossura(), Pincel.Ponta.REDONDA));
        incluir(fazendo);
    }

    private void arrastar(MouseEvent e) {
        if (fazendo != null) {
            var p = mundo.parentToLocal(e.getX(), e.getY());
            // Pontos colados demais só deixam a linha tremida e o arquivo grande.
            if (fazendo instanceof Traco t && p.distance(t.ultimo()) * zoom.getX() < 2) return;
            fazendo.puxar(p.getX(), p.getY());
        } else if (arrastando) {
            camera.setX(e.getX() - pegaX);
            camera.setY(e.getY() - pegaY);
        }
    }

    private void soltar(MouseEvent e) {
        arrastando = false;
        if (fazendo == null || e.getButton() != MouseButton.PRIMARY) return;
        Forma feita = fazendo;
        fazendo = null;
        if (feita.tamanho() * zoom.getX() < 5) {
            formas().remove(feita); // foi um clique, não um arrasto
            return;
        }
        desenhoMudou();
        desfazerCriacao(feita);
        if (!(feita instanceof Traco)) {
            // O lápis continua na mão; as formas voltam para a seleção, prontas para ajustar.
            ferramenta.set(Ferramenta.SELECIONAR);
            feita.requestFocus();
        }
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
            if (fazendo == null) desfazer(desfazer.peek());
        } else if (e.getCode() == KeyCode.ESCAPE) {
            ferramenta.set(Ferramenta.SELECIONAR);
            requestFocus();
        } else if (!e.isShortcutDown() && !e.isAltDown()) {
            for (Ferramenta f : Ferramenta.values()) if (f.tecla == e.getCode()) ferramenta.set(f);
        }
    }
}
