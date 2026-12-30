package eco;

import java.io.IOException;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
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
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.util.Duration;

/** O quadro infinito: a câmera (arrastar e zoom), os cartões e as formas por cima deles. */
final class Quadro extends Pane implements Forma.Ouvinte, Cola {

    private static final double ZOOM_MIN = 0.1, ZOOM_MAX = 5;
    /** Distância, em pixels da tela, em que uma ponta de seta ainda gruda. */
    private static final double IMA = 12;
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
    private final Pontas pontas = new Pontas(zoom.xProperty(), this::redimensionou, this);
    private final Rectangle realce = new Rectangle();
    /** Dois ou mais juntos. Um só selecionado é o que tem o foco, e com um grupo o foco é do quadro. */
    private final Selecao grupo = new Selecao(zoom.xProperty());
    private final Pane mundo = new Pane(cartoes, formas, realce, grupo, moldura, pontas);
    /** Avisa quando a seleção muda, ou o texto de algo selecionado. */
    Runnable aoSelecionar = () -> {};
    private final ChangeListener<Node> foco = (o, antes, agora) -> {
        Alvo escolhida = dono(agora);
        for (Node n = agora; n != null; n = n.getParent()) if (n == mundo) grupo.limpar();
        moldura.envolver(escolhida);
        pontas.mostrar(escolhida instanceof Seta s ? s : null);
        // Escrevendo a pergunta, o cartão perde o foco, mas continua escolhido.
        if (agora != null && !dentro(agora) && grupo.vazia() && dono(antes) != null) grupo.marcar(List.of(dono(antes)));
        aoSelecionar.run();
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
    /** O que já estava selecionado quando o laço começou, ou null se não há laço. */
    private List<Alvo> antesDoLaco;
    private MoverGrupo movendo;
    private boolean alternando;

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
        realce.getStyleClass().add("realce");
        realce.setFill(null);
        realce.setMouseTransparent(true);
        realce.setVisible(false);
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
                    && e.getClickCount() == 2 && e.isStillSincePress() && !e.isShiftDown()) {
                criar(e.getX(), e.getY());
            }
        });
        // Antes dos cartões e formas: com Shift ou em grupo, o clique não é para eles.
        mundo.addEventFilter(MouseEvent.MOUSE_PRESSED, this::pegarGrupo);
        mundo.addEventFilter(MouseEvent.MOUSE_DRAGGED, this::arrastarGrupo);
        mundo.addEventFilter(MouseEvent.MOUSE_RELEASED, this::soltarGrupo);
        mundo.addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
            if (alternando) e.consume();
            alternando = false;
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
            grupo.limpar();
            requestFocus();
            aoSelecionar.run();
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

    /**
     * Põe uma resposta no quadro como cartão, perto de onde ela saiu, com uma seta para cada fonte. A seleção não
     * muda. Devolve o cartão, ou null se não deu para criar.
     */
    Cartao guardarResposta(String texto, List<Alvo> citados, List<Alvo> enviados, double coberto) {
        var fontes = citados.stream().filter(a -> a.getParent() != null).toList();
        var perto = fontes.isEmpty() ? enviados.stream().filter(a -> a.getParent() != null).toList() : fontes;
        double largura = 340, altura = Math.clamp(alturaDoTexto(texto, largura - 40) + 60, Cartao.ALTURA, 560);
        Point2D meio = mundo.parentToLocal((getWidth() - coberto) / 2, getHeight() / 2);
        Bounds em = perto.isEmpty() ? new BoundingBox(meio.getX() - largura / 2, meio.getY() - altura / 2, largura, altura)
                : aoLado(em(perto), largura, altura);

        String nome = pasta.nomeLivre();
        try {
            pasta.escrever(nome, texto);
        } catch (IOException e) {
            avisar.accept("Não consegui criar o cartão");
            return null;
        }
        Cartao c = adicionar(nome, texto, em.getMinX(), em.getMinY());
        c.tamanho(largura, altura);
        guardarPosicao(c);
        var setas = new ArrayList<Seta>();
        for (Alvo a : fontes) {
            Point2D daqui = centro(c.caixa()), ate = centro(a.caixa());
            var s = new Seta(daqui.getX(), daqui.getY());
            incluir(s);
            s.voltar(new Seta.Estado(daqui, ate, Ancora.em(c, daqui), Ancora.em(a, ate)));
            setas.add(s);
        }
        desenhoMudou();
        BooleanSupplier volta = () -> {
            if (c.getParent() != null && retirar(c) == null) return false;
            for (Seta s : setas) {
                grupo.tirar(s);
                formas().remove(s);
            }
            sobrouUm();
            return true;
        };
        desfazer.push(volta);
        aoApagar.accept("Resposta guardada como cartão", () -> desfazer(volta));
        var ver = new ArrayList<>(perto);
        ver.add(c);
        enquadrar(ver, coberto);
        realcar(Ancora.em(c, centro(c.caixa())));
        return c;
    }

    private static double alturaDoTexto(String texto, double largura) {
        var t = new Text(texto);
        t.setFont(Font.font(14));
        t.setWrappingWidth(largura);
        return t.getLayoutBounds().getHeight() * 1.1; // a letra do cartão pode ser um pouco maior
    }

    private static Point2D centro(Bounds b) {
        return new Point2D(b.getCenterX(), b.getCenterY());
    }

    private static Bounds em(List<Alvo> itens) {
        Bounds b = itens.getFirst().caixa();
        double x0 = b.getMinX(), y0 = b.getMinY(), x1 = b.getMaxX(), y1 = b.getMaxY();
        for (Alvo a : itens) {
            x0 = Math.min(x0, a.caixa().getMinX());
            y0 = Math.min(y0, a.caixa().getMinY());
            x1 = Math.max(x1, a.caixa().getMaxX());
            y1 = Math.max(y1, a.caixa().getMaxY());
        }
        return new BoundingBox(x0, y0, x1 - x0, y1 - y0);
    }

    /** Um lugar livre à direita disto: anda até não cobrir nenhum cartão ou desenho. */
    private Bounds aoLado(Bounds disto, double largura, double altura) {
        double x = disto.getMaxX() + 90, y = disto.getCenterY() - altura / 2;
        boolean livre;
        do {
            livre = true;
            var folgado = new BoundingBox(x - 20, y - 20, largura + 40, altura + 40);
            for (Pane camada : List.of(cartoes, formas)) {
                for (Node n : camada.getChildren()) {
                    Bounds b = ((Alvo) n).caixa();
                    if (n instanceof Seta || !b.intersects(folgado)) continue;
                    x = b.getMaxX() + 40;
                    livre = false;
                }
            }
        } while (!livre);
        return new BoundingBox(x, y, largura, altura);
    }

    /** Leva a câmera para que tudo isto apareça, afastando se preciso. O lado direito, com esta largura, está coberto. */
    void enquadrar(List<Alvo> itens, double coberto) {
        Bounds b = em(itens);
        double w = getWidth() - coberto, h = getHeight();
        double cabe = Math.min((w - 80) / b.getWidth(), (h - 160) / b.getHeight());
        double z = Math.clamp(Math.min(Math.max(zoom.getX(), 0.6), cabe), ZOOM_MIN, ZOOM_MAX);
        olhar(w / 2 - b.getCenterX() * z, h / 2 - b.getCenterY() * z, z);
    }

    /** Os textos selecionados, na ordem em que se lê. Só isto pode ir para a IA. */
    List<Consulta.Fonte> textosSelecionados() {
        var textos = new ArrayList<Consulta.Fonte>();
        for (Alvo a : selecionados()) {
            String t = a instanceof Cartao c ? c.texto.getText() : a instanceof Texto x ? x.conteudo() : "";
            if (!t.isBlank()) textos.add(new Consulta.Fonte(a, t));
        }
        return Leiame.emOrdem(textos, f -> f.alvo().caixa());
    }

    /**
     * Leva a câmera até a fonte e marca o trecho nela, sem mexer na seleção. O lado direito, com esta largura,
     * está coberto. Devolve false se a fonte foi apagada.
     */
    boolean mostrarFonte(Consulta.Citacao c, double coberto) {
        Alvo a = c.fonte().alvo();
        if (a.getParent() == null) return false;
        double z = zoom.getX() < 0.6 ? 1 : zoom.getX();
        Bounds b = a.caixa();
        olhar((getWidth() - coberto) / 2 - b.getCenterX() * z, getHeight() / 2 - b.getCenterY() * z, z);
        realcar(new Ancora(a, 0.5, 0.5));
        if (a instanceof Cartao cartao) {
            var onde = Consulta.achar(cartao.texto.getText(), c.trecho());
            if (onde == null) cartao.texto.deselect(); // o texto mudou depois da resposta
            else cartao.grifar(onde.start(), onde.end());
        }
        return true;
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

    /**
     * O quadro numa imagem, no dobro do tamanho, seja qual for a posição da câmera. Só com estes itens, ou inteiro se
     * a lista está vazia. O quadro não pode estar vazio.
     */
    WritableImage imagem(List<Alvo> so) {
        requestFocus(); // sem seleção nem cursor de texto na foto
        // Tema recém-trocado ou cartão recém-criado: a foto não pode sair antes de a tela se atualizar.
        getScene().getRoot().applyCss();
        getScene().getRoot().layout();
        double x = camera.getX(), y = camera.getY(), z = zoom.getX();
        grupo.setVisible(false);
        realcar(null);
        var tudo = new ArrayList<Node>(cartoes());
        tudo.addAll(formas());
        var fora = new ArrayList<Node>();
        if (!so.isEmpty()) {
            for (Node n : tudo) if (n.isVisible() && !so.contains(n)) fora.add(n);
            tudo.retainAll(so);
        }
        try {
            for (Node n : fora) n.setVisible(false);
            olhar(0, 0, 1);
            Bounds b = tudo.getFirst().getBoundsInParent();
            for (Node n : tudo) {
                Bounds c = n.getBoundsInParent();
                double x0 = Math.min(b.getMinX(), c.getMinX()), y0 = Math.min(b.getMinY(), c.getMinY());
                b = new BoundingBox(x0, y0,
                        Math.max(b.getMaxX(), c.getMaxX()) - x0, Math.max(b.getMaxY(), c.getMaxY()) - y0);
            }
            double margem = 40, w = b.getWidth() + 2 * margem, h = b.getHeight() + 2 * margem;
            // A imagem é vista reduzida, com uns 900 pontos de largura num README: a borda precisa aguentar.
            double borda = Math.clamp(w / 900, 1.5, 8);
            for (Node n : cartoes()) ((Cartao) n).paraFoto(borda);
            mundo.applyCss();
            // Quadros enormes saem menores, para a imagem caber na memória.
            double escala = Math.min(2, 8000 / Math.max(w, h));
            var opcoes = new SnapshotParameters();
            opcoes.setFill(corDoFundo());
            opcoes.setTransform(new Scale(escala, escala));
            opcoes.setViewport(new javafx.geometry.Rectangle2D(
                    (b.getMinX() - margem) * escala, (b.getMinY() - margem) * escala, w * escala, h * escala));
            return mundo.snapshot(opcoes, null);
        } finally {
            for (Node n : fora) n.setVisible(true);
            for (Node n : cartoes()) ((Cartao) n).paraFoto(0);
            grupo.setVisible(true);
            olhar(x, y, z);
        }
    }

    /** Os textos do quadro, dos cartões e soltos, e onde estão. */
    List<Leiame.Trecho> trechos() {
        var todos = new ArrayList<Leiame.Trecho>();
        for (Node n : cartoes()) todos.add(new Leiame.Trecho(((Cartao) n).caixa(), ((Cartao) n).texto.getText(), true));
        for (Node n : formas()) if (n instanceof Texto t) todos.add(new Leiame.Trecho(t.caixa(), t.conteudo(), false));
        return todos;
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
                Cartao c = adicionar(nome, pasta.ler(nome), p[0], p[1]);
                if (p.length == 4) c.tamanho(p[2], p[3]);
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
            ligarSetas();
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

    /** O mesmo cartão volta ao quadro, então as setas que estavam grudadas nele continuam valendo. */
    private boolean restaurar(String naLixeira, Cartao c) {
        try {
            c.nome = pasta.restaurar(naLixeira, c.nome);
        } catch (IOException e) {
            avisar.accept("Não consegui trazer o cartão de volta");
            return false;
        }
        cartoes().add(c);
        guardarPosicao(c);
        acompanhar(c);
        desenhoMudou();
        c.requestFocus();
        return true;
    }

    private void ligarSetas() {
        var alvos = new HashMap<String, Alvo>();
        for (Node n : cartoes()) alvos.put(((Alvo) n).chave(), (Alvo) n);
        // Só as que têm nome: as outras nunca tiveram seta grudada.
        for (Node n : formas()) if (n.getId() != null) alvos.putIfAbsent(((Alvo) n).chave(), (Alvo) n);
        for (Node n : formas()) if (n instanceof Seta s) s.ligar(alvos);
        for (Node n : formas()) if (n instanceof Seta s && s.seguir()) desenhoMudou();
    }

    /** O alvo se moveu, cresceu ou voltou: as setas grudadas nele vão junto. */
    private void acompanhar(Alvo alvo) {
        for (Node n : formas()) {
            if (!(n instanceof Seta s)) continue;
            boolean dele = s.ancora(false) != null && s.ancora(false).alvo() == alvo
                    || s.ancora(true) != null && s.ancora(true).alvo() == alvo;
            if (dele && s.seguir()) desenhoMudou();
        }
    }

    @Override
    public Ancora achar(Seta s, boolean fim) {
        Point2D p = s.ponta(fim), outra = s.ponta(!fim);
        Alvo melhor = null;
        for (Pane camada : List.of(cartoes, formas)) {
            for (Node n : camada.getChildren()) {
                var a = (Alvo) n;
                if (a instanceof Seta || s.ancora(!fim) != null && s.ancora(!fim).alvo() == a) continue;
                if (!a.pega(p, outra, IMA / zoom.getX())) continue;
                if (melhor == null || a.area() <= melhor.area()) melhor = a;
            }
        }
        return melhor == null ? null : Ancora.em(melhor, p);
    }

    @Override
    public void realcar(Ancora a) {
        realce.setVisible(a != null);
        if (a == null) return;
        Bounds c = a.alvo().caixa();
        double m = a.alvo().folga() + 3 / zoom.getX();
        realce.setX(c.getMinX() - m);
        realce.setY(c.getMinY() - m);
        realce.setWidth(c.getWidth() + 2 * m);
        realce.setHeight(c.getHeight() + 2 * m);
        realce.setArcWidth(24);
        realce.setArcHeight(24);
        realce.setStrokeWidth(3 / zoom.getX());
    }

    private void incluir(Forma f) {
        f.ouvinte = this;
        f.boundsInParentProperty().addListener((o, antes, agora) -> acompanhar(f));
        formas().add(f);
    }

    /** Tira do quadro e devolve como pôr de volta no mesmo lugar. */
    private BooleanSupplier retirar(Forma f) {
        int lugar = formas().indexOf(f);
        grupo.tirar(f);
        formas().remove(f);
        desenhoMudou();
        return () -> {
            formas().add(Math.min(lugar, formas().size()), f);
            acompanhar(f);
            if (f instanceof Seta s) s.seguir();
            desenhoMudou();
            f.requestFocus();
            return true;
        };
    }

    private void desfazerCriacao(Forma f) {
        desfazer.push(() -> {
            if (f.isFocused()) requestFocus();
            grupo.tirar(f);
            formas().remove(f);
            sobrouUm();
            desenhoMudou();
            return true;
        });
    }

    /** O cartão ou desenho a que o foco pertence. Escrevendo num cartão, é ele; editando um texto solto, nenhum. */
    private Alvo dono(Node foco) {
        if (foco instanceof Forma f) return formas().contains(f) ? f : null;
        for (Node n = foco; n != null; n = n.getParent()) {
            if (n instanceof Cartao c) return cartoes().contains(c) ? c : null;
        }
        return null;
    }

    /** O que está selecionado: o grupo, ou o cartão ou desenho que tem o foco. */
    List<Alvo> selecionados() {
        if (!grupo.vazia()) return grupo.itens();
        Alvo um = getScene() == null ? null : dono(getScene().getFocusOwner());
        return um == null ? List.of() : List.of(um);
    }

    /** Um grupo que ficou com um só volta a ser uma seleção comum. */
    private void sobrouUm() {
        if (grupo.itens().size() == 1) escolher(grupo.itens());
        else aoSelecionar.run();
    }

    void escolher(List<Alvo> quais) {
        if (quais.size() == 1) {
            grupo.limpar();
            ((Node) quais.getFirst()).requestFocus();
        } else {
            requestFocus();
            grupo.marcar(quais);
        }
        aoSelecionar.run();
    }

    /** O cartão ou desenho em que o mouse está, ou null se for uma alça ou outra coisa. */
    private Alvo sob(MouseEvent e) {
        Node n = (Node) e.getTarget();
        while (n != null && n.getParent() != cartoes && n.getParent() != formas) n = n.getParent();
        return (Alvo) n;
    }

    private void pegarGrupo(MouseEvent e) {
        alternando = false;
        realcar(null);
        if (movendo != null) {
            e.consume(); // outro botão no meio do arrasto
            return;
        }
        Alvo a = sob(e);
        if (a == null || e.getButton() != MouseButton.PRIMARY) return;
        boolean noTexto = false, noBotao = false, escrevendo = false;
        for (Node n = (Node) e.getTarget(); n != a; n = n.getParent()) {
            noTexto |= n instanceof TextInputControl || n instanceof Formatado;
            noBotao |= n instanceof Button;
            escrevendo |= n == getScene().getFocusOwner();
        }
        if (noBotao) return;
        if (e.isShiftDown()) {
            if (noTexto && escrevendo) return; // Shift e clique estendem a seleção do texto
            var quais = new ArrayList<>(selecionados());
            if (!quais.remove(a)) quais.add(a);
            escolher(quais);
            alternando = true;
            e.consume();
        } else if (grupo.tem(a) && !noTexto) {
            movendo = new MoverGrupo(a, mundo.sceneToLocal(e.getSceneX(), e.getSceneY()), grupo.itens());
            e.consume();
        }
    }

    private void arrastarGrupo(MouseEvent e) {
        if (movendo != null) movendo.levar(mundo.sceneToLocal(e.getSceneX(), e.getSceneY()));
        if (movendo != null || alternando) e.consume();
    }

    private void soltarGrupo(MouseEvent e) {
        if (alternando) e.consume();
        if (movendo == null) return;
        e.consume();
        if (e.getButton() != MouseButton.PRIMARY) return;
        MoverGrupo feito = movendo;
        movendo = null;
        if (e.isStillSincePress()) {
            feito.voltar();
            escolher(List.of(feito.pego)); // foi um clique: fica só ele
            return;
        }
        feito.itens.forEach(this::guardar);
        desfazer.push(() -> {
            feito.voltar();
            feito.itens.forEach(this::guardar);
            return true;
        });
    }

    /** Um arrasto do grupo inteiro, e onde cada um estava. */
    private static final class MoverGrupo {
        final Alvo pego;
        final List<Alvo> itens;
        private final Point2D de;
        private final List<Point2D> lugares = new ArrayList<>();
        private final HashMap<Seta, Seta.Estado> setas = new HashMap<>();

        MoverGrupo(Alvo pego, Point2D de, List<Alvo> itens) {
            this.pego = pego;
            this.de = de;
            this.itens = itens;
            for (Alvo a : itens) {
                lugares.add(new Point2D(((Node) a).getLayoutX(), ((Node) a).getLayoutY()));
                if (a instanceof Seta s) setas.put(s, s.estado());
            }
        }

        void levar(Point2D ate) {
            deslocar(ate.getX() - de.getX(), ate.getY() - de.getY());
        }

        void voltar() {
            deslocar(0, 0);
        }

        private void deslocar(double dx, double dy) {
            for (int i = 0; i < itens.size(); i++) {
                double x = lugares.get(i).getX() + dx, y = lugares.get(i).getY() + dy;
                if (itens.get(i) instanceof Cartao c) c.relocate(x, y);
                else if (itens.get(i) instanceof Forma f && !(f instanceof Seta)) f.relocar(x, y);
            }
            // As setas por último: uma ponta grudada fica com o alvo dela, tenha ele se movido ou não.
            setas.forEach((s, e) -> s.voltar(new Seta.Estado(e.inicio().add(dx, dy), e.fim().add(dx, dy),
                    e.noInicio(), e.noFim())));
        }
    }

    /** Apaga o grupo de uma vez, e desfazer traz todos juntos. */
    private void apagarGrupo() {
        var voltas = new ArrayDeque<BooleanSupplier>();
        var apagados = new ArrayList<Alvo>();
        for (Alvo a : grupo.itens()) {
            BooleanSupplier volta = a instanceof Cartao c ? retirar(c) : retirar((Forma) a);
            if (volta == null) continue; // o aviso de falha já apareceu, e o cartão continua no quadro
            voltas.push(volta);
            apagados.add(a);
        }
        if (apagados.isEmpty()) return;
        BooleanSupplier todos = () -> {
            while (!voltas.isEmpty()) {
                if (!voltas.peek().getAsBoolean()) return false;
                voltas.pop();
            }
            escolher(apagados);
            return true;
        };
        desfazer.push(todos);
        aoSelecionar.run();
        if (grupo.vazia()) {
            aoApagar.accept(apagados.size() == 1 ? "1 item apagado" : apagados.size() + " itens apagados",
                    () -> desfazer(todos));
        }
    }

    private boolean dentro(Node n) {
        while (n != null && n != this) n = n.getParent();
        return n == this;
    }

    private void redimensionou(Alvo a, Runnable voltar) {
        guardar(a);
        // Com o cursor ainda no texto, o Ctrl+Z desfaria a digitação em vez do tamanho.
        if (a instanceof Cartao c) c.requestFocus();
        desfazer.push(() -> {
            voltar.run();
            guardar(a);
            return true;
        });
    }

    private void guardar(Alvo a) {
        if (a instanceof Cartao c) guardarPosicao(c);
        else desenhoMudou();
    }

    private void moveu(Cartao c, double x, double y) {
        guardarPosicao(c);
        desfazer.push(() -> {
            c.relocate(x, y);
            guardarPosicao(c);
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
        if (f instanceof Seta s) {
            moveuSeta(s, x - s.getLayoutX(), y - s.getLayoutY());
            return;
        }
        desfazer.push(() -> {
            f.relocar(x, y);
            desenhoMudou();
            return true;
        });
    }

    /** Arrastar a seta inteira solta as pontas grudadas, a não ser que ainda estejam junto de um alvo. */
    private void moveuSeta(Seta s, double dx, double dy) {
        var agora = s.estado();
        var antes = new Seta.Estado(agora.inicio().add(dx, dy), agora.fim().add(dx, dy), agora.noInicio(), agora.noFim());
        s.grudar(false, null);
        s.grudar(true, null);
        if (antes.noInicio() != null) s.grudar(false, achar(s, false));
        if (antes.noFim() != null) s.grudar(true, achar(s, true));
        s.seguir();
        desfazer.push(() -> {
            s.voltar(antes);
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
        aoSelecionar.run();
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
        var c = new Cartao(nome, texto, x, y, (deX, deY) -> moveu(ref[0], deX, deY), () -> apagar(ref[0]));
        ref[0] = c;
        c.texto.textProperty().addListener((o, antes, depois) -> {
            c.alterado = true;
            salvarLogo.playFromStart();
            aoSelecionar.run();
        });
        c.boundsInParentProperty().addListener((o, antes, depois) -> acompanhar(c));
        cartoes().add(c);
        return c;
    }

    private void apagar(Cartao c) {
        BooleanSupplier volta = retirar(c);
        if (volta == null) return;
        sobrouUm();
        desfazer.push(volta);
        aoApagar.accept("Cartão apagado", () -> desfazer(volta));
    }

    /** Manda para a lixeira e devolve como trazer de volta, ou null se não deu certo. */
    private BooleanSupplier retirar(Cartao c) {
        if (!salvar(c)) return null;
        String onde;
        try {
            onde = pasta.apagar(c.nome);
        } catch (IOException e) {
            avisar.accept("Não consegui apagar o cartão");
            return null;
        }
        requestFocus();
        grupo.tirar(c);
        cartoes().remove(c);
        desenhoMudou(); // uma seta grudada nele fica solta no arquivo
        return () -> restaurar(onde, c);
    }

    private void guardarPosicao(Cartao c) {
        try {
            Bounds b = c.caixa();
            pasta.guardarPosicao(c.nome, b.getMinX(), b.getMinY(), b.getWidth(), b.getHeight());
        } catch (IOException e) {
            avisar.accept("Não consegui salvar a posição do cartão");
        }
    }

    private void pegar(MouseEvent e) {
        if (e.getTarget() != this || fazendo != null || antesDoLaco != null) return;
        realcar(null);
        boolean laco = ferramenta.get() == Ferramenta.SELECIONAR && e.isShiftDown()
                && e.getButton() == MouseButton.PRIMARY;
        List<Alvo> antes = selecionados();
        requestFocus();
        if (laco) {
            antesDoLaco = antes;
            grupo.marcar(antes);
            grupo.comecarLaco(mundo.parentToLocal(e.getX(), e.getY()));
            return;
        }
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
            if (fazendo instanceof Seta s) realcar(e.isShortcutDown() ? null : achar(s, true));
        } else if (antesDoLaco != null) {
            grupo.puxarLaco(mundo.parentToLocal(e.getX(), e.getY()));
            var quais = new ArrayList<>(antesDoLaco);
            for (Pane camada : List.of(cartoes, formas)) {
                for (Node n : camada.getChildren()) if (grupo.pegou((Alvo) n)) quais.add((Alvo) n);
            }
            grupo.marcar(quais);
        } else if (arrastando) {
            camera.setX(e.getX() - pegaX);
            camera.setY(e.getY() - pegaY);
        }
    }

    private void soltar(MouseEvent e) {
        // Arrastar o quadro mantém o grupo, para buscar mais longe; só o clique no vazio o desfaz.
        if (arrastando && e.isStillSincePress()) {
            grupo.limpar();
            aoSelecionar.run();
        }
        arrastando = false;
        if (antesDoLaco != null && e.getButton() == MouseButton.PRIMARY) {
            antesDoLaco = null;
            grupo.soltarLaco();
            escolher(grupo.itens());
            return;
        }
        if (fazendo == null || e.getButton() != MouseButton.PRIMARY) return;
        Forma feita = fazendo;
        fazendo = null;
        realcar(null);
        if (feita.tamanho() * zoom.getX() < 5) {
            formas().remove(feita); // foi um clique, não um arrasto
            return;
        }
        if (feita instanceof Seta s && !e.isShortcutDown()) {
            Ancora fim = achar(s, true), inicio = achar(s, false);
            s.grudar(true, fim);
            // As duas pontas no mesmo alvo não ligam nada.
            if (fim == null || inicio == null || fim.alvo() != inicio.alvo()) s.grudar(false, inicio);
            s.seguir();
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
        if (e.getTarget() instanceof TextInputControl) return;
        if (e.getCode() == KeyCode.DIGIT0 || e.getCode() == KeyCode.NUMPAD0) {
            olhar(0, 0, 1);
        } else if (DESFAZER.match(e)) {
            if (fazendo == null && movendo == null && antesDoLaco == null) desfazer(desfazer.peek());
        } else if (e.getCode() == KeyCode.ESCAPE) {
            ferramenta.set(Ferramenta.SELECIONAR);
            grupo.limpar();
            requestFocus();
            aoSelecionar.run();
        } else if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
            if (!grupo.vazia() && movendo == null && antesDoLaco == null) apagarGrupo();
        } else if (!e.isShortcutDown() && !e.isAltDown()) {
            for (Ferramenta f : Ferramenta.values()) if (f.tecla == e.getCode()) ferramenta.set(f);
        }
    }
}
