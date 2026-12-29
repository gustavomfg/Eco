package eco;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import javax.imageio.ImageIO;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.PixelFormat;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

public class Main extends Application {

    private final Preferencias preferencias = new Preferencias();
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
    private final MenuButton menu = new MenuButton("☰");
    /** Os quadros que estão no começo do menu, e qual deles está marcado. */
    private List<Path> listados = List.of();
    private Path marcado;
    private MenuItem renomear;
    private PedirNome pergunta;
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
        StackPane.setAlignment(menu, Pos.TOP_LEFT);
        StackPane.setMargin(menu, new Insets(14));

        StackPane.setAlignment(barraPincel, Pos.TOP_CENTER);
        StackPane.setMargin(barraPincel, new Insets(62, 14, 14, 14));

        raiz.getChildren().addAll(dica, menu, ferramentas(), barraPincel, aviso);
        janela.setScene(new Scene(raiz, 1200, 800));
        barraPincel.acompanhar(janela.getScene());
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

        renomear = item("Renomear quadro…", "F2", this::perguntarRenomear);
        menu.getItems().setAll(
                new SeparatorMenuItem(),
                item("Novo quadro…", "Shortcut+N", this::perguntarNovo), renomear,
                new SeparatorMenuItem(),
                item("Abrir outra pasta…", "Shortcut+O", this::escolherQuadro),
                item("Salvar", "Shortcut+S", this::salvar),
                item("Exportar imagem…", "Shortcut+Shift+E", this::escolherImagem),
                item("Exportar README", "Shortcut+Shift+R", this::exportarLeiame),
                new SeparatorMenuItem(), tema, fundo);
        menu.getStyleClass().add("botao-menu");
        menu.setFocusTraversable(false);
        menu.setOnShowing(e -> listarQuadros()); // as pastas podem ter mudado por fora
    }

    /** Refaz a lista de quadros no começo do menu, com o aberto marcado. */
    private void listarQuadros() {
        Path aberto = pasta.raiz();
        var quadros = new ArrayList<>(estante.quadros());
        if (!quadros.contains(aberto)) quadros.addFirst(aberto); // aberto de outro lugar
        if (quadros.equals(listados) && aberto.equals(marcado)) return;
        var grupo = new ToggleGroup();
        var itens = new ArrayList<MenuItem>();
        for (Path q : quadros) {
            var i = opcao(nome(q), grupo, q.equals(aberto), () -> {
                if (!q.equals(pasta.raiz())) abrir(q);
            });
            i.setMnemonicParsing(false); // um _ no nome não é atalho
            itens.add(i);
        }
        menu.getItems().remove(0, listados.size());
        menu.getItems().addAll(0, itens);
        listados = quadros;
        marcado = aberto;
        renomear.setDisable(!estante.tem(aberto)); // fora de ~/Eco a pasta pode ser de outra coisa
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
        fecharPergunta();
        quadro.requestFocus(); // termina um texto em edição
        pergunta = new PedirNome(titulo, acao, nome, confirmar, this::fecharPergunta);
        raiz.getChildren().add(pergunta);
        pergunta.focar();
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

    private HBox ferramentas() {
        var barra = new HBox();
        barra.getStyleClass().add("ferramentas");
        barra.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(barra, Pos.TOP_CENTER);
        StackPane.setMargin(barra, new Insets(14));
        for (Ferramenta f : Ferramenta.values()) {
            var icone = new SVGPath();
            icone.setContent(f.icone);
            var botao = new ToggleButton(null, icone);
            botao.setTooltip(new Tooltip(f.nome + " (" + f.tecla.getName() + ")"));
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

    private static MenuItem item(String texto, String atalho, Runnable acao) {
        var i = new MenuItem(texto);
        i.setAccelerator(KeyCombination.valueOf(atalho));
        i.setOnAction(e -> acao.run());
        return i;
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
        novo.carregar();
        novo.setFundo(tipoDoFundo());
        raiz.getChildren().remove(quadro);
        raiz.getChildren().addFirst(novo);
        dica.visibleProperty().bind(novo.vazio);
        novo.ferramenta.addListener((o, antes, agora) -> marcar(agora));
        marcar(novo.ferramenta.get());
        quadro = novo;
        barraPincel.usar(novo);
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

    private byte[] png() throws IOException {
        var foto = quadro.imagem();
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
