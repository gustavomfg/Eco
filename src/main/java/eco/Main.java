package eco;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.PixelFormat;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

public class Main extends Application {

    /** O nome do link do Discord no cofre. */
    private static final String COFRE_DISCORD = "discord";

    private final Preferencias preferencias = new Preferencias();
    private final Atalhos atalhos = new Atalhos(preferencias);
    /** Os itens do menu que têm atalho. */
    private final Map<Atalhos.Acao, MenuItem> comAtalho = new EnumMap<>(Atalhos.Acao.class);
    private final StackPane raiz = new StackPane();
    private final Label dica = new Label("Dois cliques para criar um cartão");
    private final Label mensagem = new Label();
    private final Button desfazer = new Button("Desfazer");
    private final HBox aviso = new HBox(mensagem, desfazer);
    private final ToggleGroup ferramentas = new ToggleGroup();
    private final BarraPincel barraPincel = new BarraPincel(preferencias);
    private final PauseTransition sumir = new PauseTransition(Duration.seconds(6));

    private Stage janela;
    private Pasta pasta;
    private final Estante estante = new Estante();
    /** Os menus da barra lateral. O primeiro é o dos quadros. */
    private final MenuButton menu = menuLateral("Quadros", "M2 2 H7 V7 H2 Z M9 2 H14 V7 H9 Z M2 9 H7 V14 H2 Z M9 9 H14 V14 H9 Z");
    private final MenuButton menuExportar = menuLateral("Exportar",
            "M8 1.5 V10 M4.5 6.5 L8 10 L11.5 6.5 M2 11.5 V14 H14 V11.5");
    private final MenuButton menuCompartilhar = menuLateral("GitHub e Discord",
            "M6 8 A2 2 0 1 1 2 8 A2 2 0 1 1 6 8 Z M14 3.5 A2 2 0 1 1 10 3.5 A2 2 0 1 1 14 3.5 Z "
            + "M14 12.5 A2 2 0 1 1 10 12.5 A2 2 0 1 1 14 12.5 Z M5.8 7.1 L10.2 4.4 M5.8 8.9 L10.2 11.6");
    private final MenuButton menuAjustes = menuLateral("Ajustes",
            "M2 5 H8 M12 5 H14 M12 5 A2 2 0 1 1 8 5 A2 2 0 1 1 12 5 Z "
            + "M2 11 H4 M8 11 H14 M8 11 A2 2 0 1 1 4 11 A2 2 0 1 1 8 11 Z");
    private final List<MenuButton> menus = List.of(menu, menuExportar, menuCompartilhar, menuAjustes);
    /** Os quadros que estão no começo do menu, e qual deles está marcado. */
    private List<Path> listados = List.of();
    private Path marcado;
    private MenuItem renomear;
    private Pergunta pergunta;
    private PainelPerguntas perguntas;
    /** A última resposta guardada e o cartão dela, para não guardar duas vezes. */
    private Consulta.Resposta guardada;
    private Cartao cartaoGuardado;
    /** O que foi mandado para cada quadro e ainda não foi visto lá. */
    private final Map<Path, List<String>> chegaram = new HashMap<>();
    private final Menu apagados = new Menu("Quadros apagados");
    private MenuItem apagarQuadro;
    private final Menu mandar = new Menu("Mandar seleção para");
    /** A prévia do Discord, se está aberta. */
    private PainelDiscord previa;
    private final ToggleButton abrirPerguntas = new ToggleButton(null, icone(
            "M8 1.5 C8.6 5.4 10.6 7.4 14.5 8 C10.6 8.6 8.6 10.6 8 14.5 C7.4 10.6 5.4 8.6 1.5 8 C5.4 7.4 7.4 5.4 8 1.5 Z"));
    /** A tecla que abre as perguntas, que não têm item de menu. */
    private KeyCombination teclaPerguntar;
    /** Cobre a janela enquanto o git trabalha: nada pode mudar o quadro no meio. */
    private StackPane espera;
    private Runnable aoDesfazer;
    Quadro quadro;

    @Override
    public void start(Stage janela) throws IOException {
        this.janela = janela;
        dica.getStyleClass().add("dica");
        dica.setMouseTransparent(true);

        aviso.getStyleClass().add("aviso");
        aviso.setVisible(false);
        aviso.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(aviso, Pos.BOTTOM_CENTER);
        desfazer.managedProperty().bind(desfazer.visibleProperty());
        desfazer.setFocusTraversable(false);
        desfazer.setOnAction(e -> {
            aviso.setVisible(false);
            aoDesfazer.run();
        });
        sumir.setOnFinished(e -> aviso.setVisible(false));

        montarMenu();

        StackPane.setAlignment(barraPincel, Pos.TOP_CENTER);
        StackPane.setMargin(barraPincel, new Insets(62, 14, 14, 14));

        abrirPerguntas.setFocusTraversable(false);
        abrirPerguntas.setOnAction(e -> {
            if (perguntas.isVisible()) fecharPerguntas();
            else abrirPerguntas();
        });
        perguntas = new PainelPerguntas(provedor(), this::mostrarFonte, this::pedirChave,
                this::guardarResposta, this::fecharPerguntas,
                () -> quadro.requestFocus());
        perguntas.setVisible(false);
        StackPane.setAlignment(perguntas, Pos.TOP_RIGHT);
        StackPane.setMargin(perguntas, new Insets(14));

        raiz.getChildren().addAll(dica, lateral(), ferramentas(), barraPincel, perguntas, aviso);
        janela.setScene(new Scene(raiz, 1200, 800));
        aplicarAtalhos();
        barraPincel.acompanhar(janela.getScene());
        // Durante a espera, nem os atalhos do menu valem.
        janela.getScene().addEventFilter(KeyEvent.ANY, e -> {
            if (espera != null) e.consume();
        });
        aplicarTema(preferencias.ler("tema", "claro").equals("escuro"));
        abrirPrimeiro();

        // Se não deu para salvar, a janela fica aberta para o texto não se perder.
        janela.setOnCloseRequest(e -> {
            if (!quadro.salvar()) e.consume();
        });
        janela.show();
        quadro.requestFocus();
    }

    /** A pasta do argumento, ou o último quadro aberto, ou ~/Eco/meu-quadro. */
    private void abrirPrimeiro() throws IOException {
        var argumentos = getParameters().getRaw();
        if (!argumentos.isEmpty()) {
            mostrar(Path.of(argumentos.getFirst()));
            return;
        }
        String ultimo = preferencias.ler("quadro", "");
        if (!ultimo.isEmpty()) {
            try {
                if (!Files.isDirectory(Path.of(ultimo))) throw new IOException("a pasta não existe");
                mostrar(Path.of(ultimo));
                return;
            } catch (IOException | IllegalArgumentException e) {
                avisar("Não encontrei o último quadro: " + ultimo, false);
            }
        }
        mostrar(estante.raiz.resolve("meu-quadro"));
    }

    private void montarMenu() {
        var tema = new Menu("Tema", null);
        var temas = new ToggleGroup();
        boolean escuro = preferencias.ler("tema", "claro").equals("escuro");
        tema.getItems().addAll(
                opcao("Claro", temas, !escuro, () -> setEscuro(false)),
                opcao("Escuro", temas, escuro, () -> setEscuro(true)));

        var fundo = new Menu("Fundo", null);
        var fundos = new ToggleGroup();
        for (Fundo.Tipo t : Fundo.Tipo.values()) {
            fundo.getItems().add(opcao(t.rotulo, fundos, t == tipoDoFundo(), () -> setFundo(t)));
        }

        renomear = item("Renomear quadro…", Atalhos.Acao.RENOMEAR, this::perguntarRenomear);
        apagarQuadro = item("Apagar quadro…", this::perguntarApagar);
        menu.getItems().setAll(
                new SeparatorMenuItem(),
                item("Novo quadro…", Atalhos.Acao.NOVO, this::perguntarNovo), renomear, mandar, apagarQuadro, apagados,
                new SeparatorMenuItem(),
                item("Abrir outra pasta…", Atalhos.Acao.ABRIR, this::escolherQuadro),
                item("Salvar", Atalhos.Acao.SALVAR, this::salvar));
        menuExportar.getItems().setAll(
                item("Exportar imagem…", Atalhos.Acao.IMAGEM, this::escolherImagem),
                item("Exportar README", Atalhos.Acao.LEIAME, this::exportarLeiame));
        menuCompartilhar.getItems().setAll(
                item("Enviar para o GitHub…", Atalhos.Acao.ENVIAR, this::enviar),
                item("Puxar do GitHub", Atalhos.Acao.PUXAR, this::puxar),
                item("Compartilhar no Discord…", Atalhos.Acao.DISCORD, this::compartilhar));
        menuAjustes.getItems().setAll(tema, fundo, new SeparatorMenuItem(), item("Atalhos…", this::abrirAtalhos));
        menu.setOnShowing(e -> { // as pastas podem ter mudado por fora
            listarQuadros();
            listarApagados();
        });
    }

    /** Refaz a lista de quadros no começo do menu, com o aberto marcado. */
    private void listarQuadros() {
        Path aberto = pasta.raiz();
        var daEstante = estante.quadros();
        var quadros = new ArrayList<>(daEstante);
        if (!quadros.contains(aberto)) quadros.addFirst(aberto); // aberto de outro lugar
        if (quadros.equals(listados) && aberto.equals(marcado)) return;
        var grupo = new ToggleGroup();
        var itens = new ArrayList<MenuItem>();
        var destinos = new ArrayList<MenuItem>();
        for (Path q : quadros) {
            var i = opcao(nome(q), grupo, q.equals(aberto), () -> irPara(q));
            int n = daEstante.indexOf(q) + 1; // o de outro lugar fica sem número, para não mudar o dos outros
            if (n >= 1 && n <= 9) i.setAccelerator(KeyCombination.valueOf("Shortcut+" + n));
            i.setMnemonicParsing(false); // um _ no nome não é atalho
            itens.add(i);
            if (q.equals(aberto)) continue;
            var m = item(nome(q), () -> mandar(q));
            if (n >= 1 && n <= 9) m.setAccelerator(KeyCombination.valueOf("Shortcut+Shift+" + n));
            m.setMnemonicParsing(false);
            destinos.add(m);
        }
        menu.getItems().remove(0, listados.size());
        menu.getItems().addAll(0, itens);
        mandar.getItems().setAll(destinos);
        mandar.setDisable(destinos.isEmpty());
        listados = quadros;
        marcado = aberto;
        renomear.setDisable(!estante.tem(aberto)); // fora de ~/Eco a pasta pode ser de outra coisa
        apagarQuadro.setDisable(!estante.tem(aberto));
    }

    private void listarApagados() {
        var itens = new ArrayList<MenuItem>();
        for (var a : estante.apagados()) {
            var i = item(a.nome() + "  (" + a.quando() + ")", () -> restaurar(a));
            i.setMnemonicParsing(false);
            itens.add(i);
        }
        apagados.getItems().setAll(itens);
        apagados.setDisable(itens.isEmpty());
    }

    private void perguntarApagar() {
        if (!estante.tem(pasta.raiz())) return;
        int cartoes = quadro.cartoes().size(), desenhos = quadro.formas().size();
        perguntar(new Pergunta("Apagar “" + nome(pasta.raiz()) + "”?", paragrafo("O quadro tem "
                + (cartoes == 1 ? "1 cartão" : cartoes + " cartões") + " e "
                + (desenhos == 1 ? "1 desenho" : desenhos + " desenhos") + """
                .

                Ele vai inteiro para a lixeira, e dá para trazer de volta no menu dos quadros, em “Quadros apagados”. Se ele foi \
                enviado ao GitHub, o que está lá não muda."""), null, "", "Apagar", x -> apagarQuadro(),
                this::fecharPergunta));
    }

    /** Manda o quadro aberto para a lixeira e abre o vizinho dele. Devolve o problema, ou null. */
    String apagarQuadro() {
        Path este = pasta.raiz();
        quadro.requestFocus(); // termina um texto em edição
        if (!quadro.salvar()) return "Não consegui salvar o quadro, então não o apaguei";
        var quadros = estante.quadros();
        int lugar = quadros.indexOf(este);
        Path outro = quadros.size() < 2 || lugar < 0 ? null : quadros.get(lugar > 0 ? lugar - 1 : 1);
        Estante.Apagado foi;
        try {
            foi = estante.apagar(este);
        } catch (IOException e) {
            return "Não consegui mandar o quadro para a lixeira";
        }
        try {
            mostrar(outro != null ? outro : estante.raiz.resolve("meu-quadro"));
        } catch (IOException | IllegalArgumentException e) {
            try {
                Files.move(foi.pasta(), este);
                return "Não consegui abrir outro quadro, então não apaguei este";
            } catch (IOException pior) {
                return "Não consegui abrir outro quadro. Este está em " + foi.pasta();
            }
        }
        chegaram.remove(este);
        preferencias.guardar("quadro", pasta.raiz().toString());
        aoDesfazer = () -> restaurar(foi);
        avisar("Quadro “" + foi.nome() + "” apagado", true);
        return null;
    }

    /** Traz um quadro da lixeira e o abre. */
    private void restaurar(Estante.Apagado a) {
        Path volta;
        try {
            volta = estante.restaurar(a);
        } catch (IOException e) {
            avisar("Não consegui trazer “" + a.nome() + "” da lixeira", false);
            return;
        }
        abrir(volta);
        listarQuadros(); // se não abriu, ao menos aparece no menu
        if (pasta.raiz().equals(volta)) avisar("“" + nome(volta) + "” voltou", false);
    }

    private void irPara(Path q) {
        if (!q.equals(pasta.raiz())) {
            if (existe(q)) {
                abrir(q);
                if (q.equals(pasta.raiz())) avisar(nome(q), false); // nem toda janela mostra o título
            }
        }
        // O atalho desmarca o item se ele já estava marcado, e abrir pode ter falhado.
        for (int i = 0; i < listados.size(); i++) {
            ((RadioMenuItem) menu.getItems().get(i)).setSelected(listados.get(i).equals(pasta.raiz()));
        }
    }

    /** Um quadro apagado ou renomeado por fora depois que a lista foi feita: usá-lo criaria um vazio no lugar. */
    private boolean existe(Path q) {
        if (Files.isDirectory(q)) return true;
        listarQuadros();
        avisar("O quadro “" + nome(q) + "” não está mais em " + estante.raiz, false);
        return false;
    }

    private void mandar(Path q) {
        if (!existe(q)) return;
        if (quadro.selecionados().isEmpty()) {
            avisar("Selecione antes o que quer mandar para “" + nome(q) + "”", false);
            return;
        }
        List<String> foram = quadro.mandar(q);
        if (foram == null) return;
        var todos = new ArrayList<>(chegaram.getOrDefault(q, List.of()));
        todos.addAll(foram);
        chegaram.put(q, todos);
    }

    private static String nome(Path quadro) {
        return quadro.getFileName() == null ? quadro.toString() : quadro.getFileName().toString();
    }

    private void perguntarNovo() {
        perguntar("Novo quadro", "Criar", "", this::criar);
    }

    private void perguntarRenomear() {
        if (estante.tem(pasta.raiz())) perguntar("Renomear quadro", "Renomear", nome(pasta.raiz()), this::renomear);
    }

    private void perguntar(String titulo, String acao, String nome, UnaryOperator<String> confirmar) {
        perguntar(new Pergunta(titulo, null, "Nome do quadro", nome, acao, confirmar, this::fecharPergunta));
    }

    private void perguntar(Pergunta nova) {
        fecharPergunta();
        quadro.requestFocus(); // termina um texto em edição
        pergunta = nova;
        raiz.getChildren().add(pergunta);
        pergunta.focar();
    }

    private void recado(String titulo, String texto) {
        perguntar(new Pergunta(titulo, paragrafo(texto), null, "", "Entendi", null, this::fecharPergunta));
    }

    private static Label paragrafo(String texto) {
        var p = new Label(texto);
        p.setWrapText(true);
        p.setMaxWidth(460);
        p.setMinHeight(Region.USE_PREF_SIZE);
        return p;
    }

    private void fecharPergunta() {
        if (pergunta == null) return;
        raiz.getChildren().remove(pergunta);
        pergunta = null;
        quadro.requestFocus();
    }

    /** Cria o quadro e já o abre. Devolve o problema, ou null. */
    String criar(String nome) {
        String problema = estante.problema(nome);
        if (problema != null) return problema;
        if (!quadro.salvar()) return "Não consegui salvar o quadro atual";
        try {
            Files.createDirectories(estante.raiz);
            Files.createDirectory(estante.raiz.resolve(nome));
        } catch (IOException | IllegalArgumentException e) {
            return "Não consegui criar o quadro";
        }
        abrir(estante.raiz.resolve(nome));
        return null;
    }

    /** Muda o nome do quadro aberto. Devolve o problema, ou null. */
    String renomear(String nome) {
        if (nome.equals(nome(pasta.raiz()))) return null;
        String problema = estante.problema(nome);
        if (problema != null) return problema;
        try {
            pasta.renomear(nome);
        } catch (IOException | IllegalArgumentException e) {
            return "Não consegui renomear o quadro";
        }
        preferencias.guardar("quadro", pasta.raiz().toString());
        intitular();
        return null;
    }

    private void intitular() {
        janela.setTitle("Eco — " + nome(pasta.raiz()));
        listarQuadros();
    }

    /** Os menus e a IA, em ícones, no lado esquerdo. */
    private VBox lateral() {
        var barra = new VBox(menu, abrirPerguntas, new Separator(), menuExportar, menuCompartilhar, new Separator(),
                menuAjustes);
        barra.getStyleClass().addAll("ferramentas", "lateral");
        barra.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(barra, Pos.CENTER_LEFT);
        StackPane.setMargin(barra, new Insets(14));
        return barra;
    }

    private static MenuButton menuLateral(String nome, String icone) {
        var m = new MenuButton(null, icone(icone));
        m.setPopupSide(Side.RIGHT);
        m.setFocusTraversable(false);
        m.setTooltip(new Tooltip(nome));
        return m;
    }

    private static SVGPath icone(String desenho) {
        var i = new SVGPath();
        i.setContent(desenho);
        return i;
    }

    private HBox ferramentas() {
        var barra = new HBox();
        barra.getStyleClass().add("ferramentas");
        barra.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(barra, Pos.TOP_CENTER);
        StackPane.setMargin(barra, new Insets(14));
        for (Ferramenta f : Ferramenta.values()) {
            var botao = new ToggleButton(null, icone(f.icone));
            botao.setFocusTraversable(false);
            botao.setToggleGroup(ferramentas);
            botao.setUserData(f);
            botao.setOnAction(e -> {
                botao.setSelected(true); // clicar de novo não desliga
                quadro.ferramenta.set(f);
            });
            barra.getChildren().add(botao);
        }
        return barra;
    }

    private void marcar(Ferramenta f) {
        for (var b : ferramentas.getToggles()) if (b.getUserData() == f) b.setSelected(true);
    }

    private static MenuItem item(String texto, Runnable acao) {
        var i = new MenuItem(texto);
        i.setOnAction(e -> acao.run());
        return i;
    }

    private MenuItem item(String texto, Atalhos.Acao qual, Runnable acao) {
        var i = item(texto, acao);
        comAtalho.put(qual, i);
        return i;
    }

    /** Leva as teclas de agora para o menu e as dicas das ferramentas. */
    private void aplicarAtalhos() {
        // Fora do menu enquanto mudam: o JavaFX esquece a ação de um item que ganha tecla depois de estar sem.
        var itens = menus.stream().map(m -> List.copyOf(m.getItems())).toList();
        for (var m : menus) m.getItems().clear();
        comAtalho.forEach((a, i) -> i.setAccelerator(atalhos.de(a)));
        for (int i = 0; i < menus.size(); i++) menus.get(i).getItems().setAll(itens.get(i));

        var teclas = janela.getScene().getAccelerators();
        if (teclaPerguntar != null) teclas.remove(teclaPerguntar);
        teclaPerguntar = atalhos.de(Atalhos.Acao.PERGUNTAR);
        if (teclaPerguntar != null) teclas.put(teclaPerguntar, this::abrirPerguntas);
        abrirPerguntas.setTooltip(dica(Atalhos.Acao.PERGUNTAR));
        for (var a : Atalhos.Acao.values()) {
            for (var b : ferramentas.getToggles()) {
                if (a.ferramenta == null || b.getUserData() != a.ferramenta) continue;
                ((ToggleButton) b).setTooltip(dica(a));
            }
        }
    }

    private Tooltip dica(Atalhos.Acao a) {
        String t = atalhos.escrito(a);
        return new Tooltip(a.nome + (t.isEmpty() ? "" : " (" + t + ")"));
    }

    private void abrirAtalhos() {
        fecharPergunta();
        quadro.requestFocus(); // termina um texto em edição
        var painel = new PainelAtalhos[1];
        painel[0] = new PainelAtalhos(atalhos, this::aplicarAtalhos, () -> {
            raiz.getChildren().remove(painel[0]);
            quadro.requestFocus();
        });
        raiz.getChildren().add(painel[0]);
        painel[0].requestFocus();
    }

    private static RadioMenuItem opcao(String texto, ToggleGroup grupo, boolean marcada, Runnable acao) {
        var i = new RadioMenuItem(texto);
        i.setToggleGroup(grupo);
        i.setSelected(marcada);
        i.setOnAction(e -> acao.run());
        return i;
    }

    void setEscuro(boolean escuro) {
        aplicarTema(escuro);
        preferencias.guardar("tema", escuro ? "escuro" : "claro");
    }

    /** As cores vão na cena, e não na raiz, para os menus (que são janelas à parte) também recebê-las. */
    private void aplicarTema(boolean escuro) {
        var folhas = new ArrayList<String>();
        folhas.add(Main.class.getResource("eco.css").toExternalForm());
        if (escuro) folhas.add(Main.class.getResource("escuro.css").toExternalForm());
        janela.getScene().getStylesheets().setAll(folhas);
    }

    void setFundo(Fundo.Tipo tipo) {
        quadro.setFundo(tipo);
        preferencias.guardar("fundo", tipo.name());
    }

    private Fundo.Tipo tipoDoFundo() {
        return Fundo.Tipo.de(preferencias.ler("fundo", ""));
    }

    private void salvar() {
        if (quadro.salvar()) avisar("Salvo", false);
    }

    private void escolherQuadro() {
        var escolha = new DirectoryChooser();
        escolha.setTitle("Abrir a pasta de um quadro");
        Path acima = pasta.raiz().getParent();
        if (acima != null && Files.isDirectory(acima)) escolha.setInitialDirectory(acima.toFile());
        File escolhida = escolha.showDialog(janela);
        if (escolhida != null) abrir(escolhida.toPath());
    }

    void abrir(Path outra) {
        quadro.requestFocus(); // termina um texto em edição
        if (!quadro.salvar()) return; // o aviso de falha já apareceu
        try {
            mostrar(outra);
            preferencias.guardar("quadro", pasta.raiz().toString());
            quadro.requestFocus();
            List<String> novos = chegaram.remove(pasta.raiz());
            if (novos != null) {
                raiz.applyCss();
                raiz.layout(); // sem o tamanho da janela, a câmera não saberia onde é o meio
                quadro.mostrarItens(novos, perguntas.isVisible() ? PainelPerguntas.LARGURA : 0);
            }
        } catch (IOException | IllegalArgumentException e) {
            avisar("Não consegui abrir " + outra, false);
        }
    }

    /** Troca o quadro na tela. Se a pasta não abrir, o atual continua. */
    private void mostrar(Path caminho) throws IOException {
        var nova = new Pasta(caminho.toAbsolutePath().normalize());
        var novo = new Quadro(nova, t -> avisar(t, false), (texto, voltar) -> {
            aoDesfazer = voltar;
            avisar(texto, true);
        });
        if (quadro != null) aviso.setVisible(false); // o "Desfazer" era do quadro anterior
        novo.atalhos = atalhos;
        novo.carregar();
        novo.setFundo(tipoDoFundo());
        raiz.getChildren().remove(quadro);
        raiz.getChildren().addFirst(novo);
        dica.visibleProperty().bind(novo.vazio);
        novo.ferramenta.addListener((o, antes, agora) -> marcar(agora));
        marcar(novo.ferramenta.get());
        quadro = novo;
        barraPincel.usar(novo);
        perguntas.esquecer();
        novo.aoSelecionar = this::listarSelecionados;
        pasta = nova;
        intitular();
    }

    private void escolherImagem() {
        quadro.requestFocus(); // um texto em edição e vazio sai do quadro aqui
        if (quadro.vazio.get()) {
            avisar("O quadro está vazio", false);
            return;
        }
        var escolha = new FileChooser();
        escolha.setTitle("Exportar imagem");
        escolha.setInitialFileName(nome(pasta.raiz()) + ".png");
        escolha.getExtensionFilters().add(new FileChooser.ExtensionFilter("Imagem PNG", "*.png"));
        File arquivo = escolha.showSaveDialog(janela);
        if (arquivo == null) return;
        if (!arquivo.getName().toLowerCase().endsWith(".png")) {
            arquivo = new File(arquivo.getPath() + ".png");
            // Com o nome completado aqui, o diálogo não perguntou se podia substituir.
            if (arquivo.exists()) {
                avisar("Já existe " + arquivo.getName() + ", escolha outro nome", false);
                return;
            }
        }
        exportar(arquivo);
    }

    void exportar(File arquivo) {
        try {
            Files.write(arquivo.toPath(), png());
            avisar("Imagem salva em " + arquivo.getName(), false);
        } catch (IOException e) {
            avisar("Não consegui salvar a imagem", false);
        }
    }

    /** Grava README.md e quadro.png na pasta do quadro. Um arquivo que não foi feito pelo Eco não é tocado. */
    void exportarLeiame() {
        quadro.requestFocus(); // um texto em edição e vazio sai do quadro aqui
        if (quadro.vazio.get()) {
            avisar("O quadro está vazio", false);
            return;
        }
        if (!quadro.salvar()) return;
        try {
            String impede = pasta.impedeLeiame();
            if (impede != null) {
                avisar("Já existe um " + impede + " nesta pasta que não foi feito pelo Eco; não mexi nele", false);
                return;
            }
            pasta.escreverLeiame(Leiame.montar(nome(pasta.raiz()), quadro.trechos()), png());
            avisar("README.md e quadro.png salvos na pasta do quadro", false);
        } catch (IOException e) {
            avisar("Não consegui exportar o README", false);
        }
    }

    /** O serviço de IA escolhido nas preferências. Por enquanto há um só. */
    Provedor provedor() {
        return new Gemini(Gemini.ENDERECO, preferencias.ler("gemini.modelo", Gemini.MODELO));
    }

    private void abrirPerguntas() {
        abrirPerguntas.setSelected(perguntas.isVisible() || pergunta == null);
        if (pergunta != null) return;
        perguntas.setVisible(true);
        perguntas.focar(); // o que estava selecionado continua
        listarSelecionados();
    }

    private void fecharPerguntas() {
        perguntas.cancelar();
        perguntas.setVisible(false);
        abrirPerguntas.setSelected(false);
        quadro.requestFocus();
    }

    private void listarSelecionados() {
        if (!perguntas.isVisible()) return;
        var textos = quadro.textosSelecionados();
        perguntas.mostrar(textos, quadro.selecionados().size() - textos.size());
    }

    private void mostrarFonte(Consulta.Citacao c) {
        if (!quadro.mostrarFonte(c, PainelPerguntas.LARGURA)) avisar("Esta fonte foi apagada do quadro", false);
    }

    private void guardarResposta(String texto, Consulta.Resposta r, List<Consulta.Fonte> enviadas) {
        if (r == guardada && cartaoGuardado.getParent() != null) {
            quadro.enquadrar(List.of(cartaoGuardado), PainelPerguntas.LARGURA);
            avisar("Esta resposta já está no quadro", false);
            return;
        }
        Cartao c = quadro.guardarResposta(r.comoCartao(texto, provedor().modelo()), r.citados(),
                enviadas.stream().map(Consulta.Fonte::alvo).toList(), PainelPerguntas.LARGURA);
        if (c == null) return; // o aviso de falha já apareceu
        guardada = r;
        cartaoGuardado = c;
    }

    /** O motivo é null quando a pessoa pediu para trocar, e vazio quando ainda não há chave. */
    private void pedirChave(String motivo) {
        Provedor p = provedor();
        String texto = (motivo == null || motivo.isEmpty() ? "" : motivo + "\n\n") + p.sobreAChave();
        fecharPergunta();
        pergunta = new Pergunta("Chave do " + p.nome(), paragrafo(texto), "Cole a chave", "", "Guardar", chave -> {
            if (chave.isEmpty()) return "Cole a chave";
            if (!chave.matches("[!-~]{20,500}")) return "Isso não parece uma chave: confira se copiou inteira";
            fecharPergunta();
            esperar("Guardando a chave…", () -> {
                Cofre.guardar(p, chave);
                return p;
            }, feito -> {
                perguntas.dizer("Chave guardada. Agora é só enviar a pergunta.");
                perguntas.focar();
            }, erro -> recado("Não guardei a chave", erro));
            return null;
        }, this::fecharPergunta, new PasswordField());
        raiz.getChildren().add(pergunta);
        pergunta.focar();
    }

    private interface Demorado<T> {
        T fazer() throws Falha;
    }

    /** Faz algo demorado fora da tela, com a janela coberta, e depois segue na tela. */
    private <T> void esperar(String texto, Demorado<T> trabalho, Consumer<T> depois, Consumer<String> seFalhar) {
        var recado = new Label(texto);
        recado.getStyleClass().add("titulo");
        var painel = new StackPane(recado);
        painel.getStyleClass().add("painel");
        painel.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        espera = new StackPane(painel);
        espera.getStyleClass().add("veu");
        aviso.setVisible(false);
        raiz.getChildren().add(espera);
        espera.requestFocus();
        Thread.startVirtualThread(() -> {
            Runnable fim;
            try {
                T feito = trabalho.fazer();
                fim = () -> depois.accept(feito);
            } catch (Falha e) {
                fim = () -> seFalhar.accept(e.getMessage());
            } catch (RuntimeException e) {
                e.printStackTrace();
                fim = () -> seFalhar.accept("Algo deu errado: " + e);
            }
            Runnable seguir = fim;
            Platform.runLater(() -> {
                raiz.getChildren().remove(espera);
                espera = null;
                quadro.requestFocus();
                seguir.run();
            });
        });
    }

    /** O que se sabe antes de enviar: a conta, se já houve envio e o endereço, se já existe. */
    private record Situacao(GitHub.Conta conta, boolean enviado, String endereco) {}

    private void enviar() {
        quadro.requestFocus(); // um texto em edição e vazio sai do quadro aqui
        if (quadro.vazio.get()) {
            avisar("O quadro está vazio", false);
            return;
        }
        if (!quadro.salvar()) return;
        var github = new GitHub(pasta.raiz());
        esperar("Falando com o GitHub…", () -> {
            github.conferirPasta();
            var conta = GitHub.conta();
            return new Situacao(conta, github.enviado(), github.endereco());
        }, s -> {
            if (s.enviado) subir(github, s.conta, null);
            else confirmarEnvio(github, s, null, null);
        }, this::naoEnviou);
    }

    private void naoEnviou(String motivo) {
        recado("Não enviei para o GitHub", motivo);
    }

    /** Antes do primeiro envio: tudo o que vai subir, para onde e o que fica só aqui. */
    private void confirmarEnvio(GitHub github, Situacao s, String nomeTentado, String problema) {
        TreeSet<String> vao, ficam;
        var linhas = new StringBuilder();
        try {
            vao = pasta.paraEnviar();
            ficam = pasta.soAqui();
            for (String nome : vao) {
                linhas.append(linhas.isEmpty() ? "" : "\n").append(nome).append(resumo(nome));
            }
        } catch (IOException e) {
            naoEnviou("Não consegui ler a pasta do quadro.");
            return;
        }
        var lista = new Label(linhas.toString());
        var rolagem = new ScrollPane(lista);
        rolagem.getStyleClass().add("lista");
        rolagem.setFitToWidth(true);
        rolagem.setFocusTraversable(false);
        rolagem.setPrefViewportHeight(Math.min(220, 22 * vao.size() + 8));
        rolagem.setPrefViewportWidth(460);
        String destino = s.endereco == null ? "Vou criar um repositório privado na conta " + s.conta.login() + " e enviar:"
                : "Vou enviar para " + s.endereco + ", que precisa estar privado:";
        var meio = new VBox(10, paragrafo(destino), rolagem);
        if (!ficam.isEmpty()) meio.getChildren().add(paragrafo("Fica só aqui: " + String.join(", ", ficam)));
        if (s.endereco == null) meio.getChildren().add(paragrafo("Nome do repositório:"));

        perguntar(new Pergunta("Primeiro envio para o GitHub", meio, s.endereco == null ? "Nome do repositório" : null,
                nomeTentado != null ? nomeTentado : nomeDeRepositorio(nome(pasta.raiz())), "Enviar", nome -> {
                    fecharPergunta();
                    if (s.endereco != null) {
                        subir(github, s.conta, vao);
                        return null;
                    }
                    esperar("Criando o repositório…", () -> {
                        github.criar(s.conta, nome);
                        return nome;
                    }, criado -> subir(github, s.conta, vao), motivo -> confirmarEnvio(github, s, nome, motivo));
                    return null;
                }, this::fecharPergunta));
        if (problema != null) pergunta.mostrarErro(problema);
    }

    /** O começo do texto de um cartão, para se saber qual é, ou o que é o arquivo. */
    private String resumo(String nome) throws IOException {
        String o = switch (nome) {
            case Leiame.ARQUIVO -> "os textos e a imagem, feito na hora";
            case Leiame.IMAGEM -> "a imagem do quadro";
            case "desenho.svg" -> "os desenhos";
            case "posicoes.properties" -> "o lugar e o tamanho dos cartões";
            case ".gitignore" -> "deixa a lixeira e outros arquivos de fora";
            default -> pasta.ler(nome).strip().lines().findFirst().orElse("(vazio)");
        };
        return " — " + (o.length() > 50 ? o.substring(0, 50) + "…" : o);
    }

    /** O nome do quadro só com o que o GitHub aceita: "Física 2" vira "fisica-2". */
    static String nomeDeRepositorio(String nome) {
        String s = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase()
                .replaceAll("[^a-z0-9._-]+", "-").replaceAll("^[-.]+|[-.]+$", "");
        return s.isEmpty() ? "quadro" : s.substring(0, Math.min(100, s.length()));
    }

    /** Atualiza o README e envia. No primeiro envio, aprovados é a lista que foi confirmada. */
    private void subir(GitHub github, GitHub.Conta conta, TreeSet<String> aprovados) {
        try {
            // Um README que já era da pessoa vai como está.
            if (pasta.impedeLeiame() == null) {
                pasta.escreverLeiame(Leiame.montar(nome(pasta.raiz()), quadro.trechos()), png());
            }
        } catch (IOException e) {
            naoEnviou("Não consegui fazer o README do quadro.");
            return;
        }
        esperar("Enviando para o GitHub…", () -> {
            if (aprovados != null) github.exigirPrivado();
            return github.enviar(conta, aprovados) ? github.endereco() : null;
        }, endereco -> {
            if (endereco == null) avisar("O GitHub já está com tudo", false);
            else if (aprovados != null) recado("Enviado", "O quadro está no GitHub, em um repositório privado:\n" + endereco);
            else avisar("Enviado para " + endereco.replaceFirst("^https://", ""), false);
        }, this::naoEnviou);
    }

    private void puxar() {
        quadro.requestFocus();
        if (!quadro.salvar()) return;
        var github = new GitHub(pasta.raiz());
        Path separada = estante.livre(nome(pasta.raiz()) + " (do GitHub)");
        esperar("Puxando do GitHub…", () -> {
            github.conferirPasta();
            if (github.endereco() == null) throw new Falha("Este quadro ainda não está no GitHub. Envie primeiro.");
            return github.puxar(GitHub.conta(), separada);
        }, feito -> {
            switch (feito) {
                case NADA -> avisar("Nada novo no GitHub", false);
                case ATUALIZADO -> {
                    abrir(pasta.raiz());
                    avisar("Quadro atualizado com o que estava no GitHub", false);
                }
                case SEPARADO -> {
                    listarQuadros();
                    recado("O quadro mudou aqui e no GitHub", "Este continua como está. A versão do GitHub virou o quadro “"
                            + separada.getFileName() + "”, na lista de quadros.\n\nJunte aqui o que quiser dela: "
                            + "o próximo envio leva este quadro.");
                }
            }
        }, motivo -> recado("Não puxei do GitHub", motivo));
    }

    /** O Discord de verdade. */
    Discord discord() {
        return new Discord(Discord.ENDERECO, java.time.Duration.ofMinutes(2));
    }

    /** Abre a prévia do que está selecionado, ou do quadro inteiro. Nada sai daqui sem o clique em Enviar. */
    private void compartilhar() {
        var itens = quadro.selecionados();
        var deste = quadro;
        quadro.requestFocus(); // um texto em edição e vazio sai do quadro aqui
        if (quadro.vazio.get()) {
            avisar("O quadro está vazio", false);
            return;
        }
        esperar("Abrindo o cofre de senhas…", () -> {
            String guardado = Cofre.ler(COFRE_DISCORD);
            return guardado == null ? "" : guardado;
        }, guardado -> {
            var destino = Discord.Destino.doCofre(guardado);
            if (destino != null) prever(deste, itens, destino);
            else pedirLink(d -> prever(deste, itens, d), this::fecharPergunta);
        }, erro -> recado("Não consegui abrir o cofre", erro));
    }

    /** Fotografa agora, com o quadro já coberto pela prévia: o que ela mostra não fica velho. */
    private void prever(Quadro deste, List<Alvo> itens, Discord.Destino destino) {
        if (deste != quadro || quadro.vazio.get() || itens.stream().anyMatch(a -> a.getParent() == null)) {
            avisar("O quadro mudou. Compartilhe de novo", false);
            return;
        }
        PainelDiscord.Pacote pacote;
        try {
            byte[] png = png(itens);
            quadro.escolher(itens); // a foto tira a seleção
            var textos = itens.isEmpty()
                    ? Leiame.emOrdem(quadro.trechos(), Leiame.Trecho::onde).stream().map(Leiame.Trecho::texto)
                    : quadro.textosSelecionados().stream().map(Consulta.Fonte::texto);
            pacote = new PainelDiscord.Pacote(png, textos.map(String::strip).filter(t -> !t.isEmpty())
                    .collect(Collectors.joining("\n\n")), itens.size());
        } catch (IOException e) {
            recado("Não abri a prévia", "Não consegui fazer a imagem.");
            return;
        }
        aviso.setVisible(false);
        previa = new PainelDiscord(discord(), pacote, destino, this::trocarLink, this::esquecerLink, this::fecharPrevia);
        raiz.getChildren().add(previa);
        previa.focar();
    }

    private void fecharPrevia() {
        raiz.getChildren().remove(previa);
        previa = null;
        quadro.requestFocus();
    }

    private void trocarLink() {
        pedirLink(d -> {
            previa.destino(d);
            previa.dizer("Link trocado. Confira o destino antes de enviar.", false);
            previa.focar();
        }, () -> {
            fecharPergunta();
            previa.focar();
        });
    }

    private void esquecerLink() {
        esperar("Esquecendo o link…", () -> {
            Cofre.apagar(COFRE_DISCORD);
            return true;
        }, feito -> {
            fecharPrevia();
            recado("Link esquecido", "Ele saiu do cofre de senhas. Para o link parar de funcionar de vez, "
                    + "apague também o webhook no Discord.");
        }, erro -> {
            previa.dizer(erro, true);
            previa.focar();
        });
    }

    /** Pede o apelido e o link, e guarda os dois só no cofre. O link não aparece nem enquanto é colado. */
    private void pedirLink(Consumer<Discord.Destino> depois, Runnable desistir) {
        fecharPergunta();
        var apelido = new TextField();
        apelido.setPromptText("Por exemplo: grupo de estudos");
        var meio = new VBox(10, paragrafo("""
                No Discord, abra as configurações do canal, em Integrações, crie um webhook e copie o link dele. É \
                preciso ter a permissão “Gerenciar webhooks”.

                Quem tem o link pode postar no canal. O Eco guarda só no cofre de senhas do sistema, e não na pasta \
                do quadro."""),
                paragrafo("Apelido do canal, para você saber para onde vai:"), apelido, paragrafo("Link do webhook:"));
        pergunta = new Pergunta("Canal do Discord", meio, "Cole o link", "", "Guardar", link -> {
            String nome = apelido.getText().strip();
            if (nome.contains("/") || nome.length() > 40) {
                apelido.clear(); // pode ser o link, no campo errado
                return nome.contains("/") ? "O apelido não pode ter barra. O link vai no outro campo"
                        : "O apelido pode ter até 40 letras";
            }
            if (nome.isEmpty()) return "Dê um apelido para o canal";
            if (link.isEmpty()) return "Cole o link do webhook";
            var destino = Discord.Destino.de(nome, link);
            if (destino == null) return "Isso não é um link de webhook do Discord: confira se copiou inteiro";
            fecharPergunta();
            esperar("Guardando o link…", () -> {
                Cofre.guardar(COFRE_DISCORD, "Eco: link do Discord", destino.paraCofre());
                return destino;
            }, depois, erro -> {
                if (previa == null) {
                    recado("Não guardei o link", erro);
                    return;
                }
                previa.dizer(erro, true);
                previa.focar();
            });
            return null;
        }, desistir, new PasswordField());
        raiz.getChildren().add(pergunta);
        apelido.requestFocus();
    }

    private byte[] png() throws IOException {
        return png(List.of());
    }

    private byte[] png(List<Alvo> so) throws IOException {
        var foto = quadro.imagem(so);
        int w = (int) foto.getWidth(), h = (int) foto.getHeight();
        int[] pontos = new int[w * h];
        foto.getPixelReader().getPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), pontos, 0, w);
        var imagem = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        imagem.setRGB(0, 0, w, h, pontos, 0, w);
        var bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(imagem, "png", bytes)) throw new IOException("sem suporte a PNG");
        return bytes.toByteArray();
    }

    private void avisar(String texto, boolean comDesfazer) {
        mensagem.setText(texto);
        desfazer.setVisible(comDesfazer);
        aviso.setVisible(true);
        sumir.playFromStart();
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true"); // do AWT só se usa a gravação de PNG
        launch(args);
    }
}
