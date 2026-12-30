package eco;

import java.io.ByteArrayInputStream;
import java.util.Locale;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * A prévia do que vai para o Discord. Cobre a janela: enquanto ela está aberta o quadro não muda, e o que aparece aqui
 * é exatamente o que vai. Só o clique em Enviar envia.
 */
final class PainelDiscord extends StackPane {

    /** O que se quer compartilhar: o PNG, os textos e quantos itens são. Com 0, é o quadro inteiro. */
    record Pacote(byte[] png, String textos, int itens) {}

    private interface Trabalho {
        Runnable fazer() throws Falha, InterruptedException;
    }

    private static final double LARGURA = 520;

    private final Discord discord;
    private final Pacote pacote;
    private final Runnable aoFechar;
    private Discord.Destino destino;

    private final Label para = new Label();
    private final Hyperlink trocar = new Hyperlink("Trocar link");
    private final Hyperlink esquecer = new Hyperlink("Esquecer link");
    private final TextArea campo = new TextArea();
    private final CheckBox comTextos = new CheckBox("Mandar também os textos (dos cartões e soltos)");
    private final Label escrito = texto("", null);
    private final VBox quadroEscrito = new VBox(escrito);
    private final Label conta = texto("", "miudo");
    private final Label recado = texto("", null);
    private final Button fechar = botao("Fechar");
    private final Button enviar = botao("Enviar");
    private final Button cancelar = botao("Cancelar");
    private final Button apagar = botao("Apagar do Discord");

    private StackPane grande;
    private Thread trabalho;
    private boolean enviado;

    PainelDiscord(Discord discord, Pacote pacote, Discord.Destino destino, Runnable aoTrocar, Runnable aoEsquecer,
            Runnable aoFechar) {
        this.discord = discord;
        this.pacote = pacote;
        this.aoFechar = aoFechar;
        getStyleClass().add("veu");

        var titulo = new Label("Compartilhar no Discord");
        titulo.getStyleClass().add("titulo");
        para.setMinWidth(0);
        var espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        for (var h : new Hyperlink[] {trocar, esquecer}) {
            h.setFocusTraversable(false);
            h.setMinWidth(Region.USE_PREF_SIZE);
            h.managedProperty().bind(h.visibleProperty());
        }
        trocar.setOnAction(e -> aoTrocar.run());
        esquecer.setOnAction(e -> aoEsquecer.run());
        var linhaDestino = new HBox(10, para, espaco, trocar, esquecer);

        var oque = texto(pacote.itens == 0 ? "Nada selecionado: vai a imagem do quadro inteiro."
                : "Vai a imagem só do que está selecionado (" + (pacote.itens == 1 ? "1 item" : pacote.itens + " itens")
                        + ").", null);
        // Lida de volta dos bytes que vão, e não do quadro.
        var foto = new ImageView(new Image(new ByteArrayInputStream(pacote.png), 2 * LARGURA, 440, true, true));
        foto.setPreserveRatio(true);
        foto.setFitWidth(LARGURA - 60);
        foto.setFitHeight(220);
        var moldura = new StackPane(foto);
        moldura.getStyleClass().add("foto-discord");
        moldura.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY) ampliar();
        });
        var dica = texto("Clique na imagem para ver em tamanho grande. " + tamanho(pacote.png.length) + ".", "miudo");

        campo.setPromptText("Mensagem (opcional)");
        campo.setWrapText(true);
        campo.setPrefRowCount(3);
        campo.setMinHeight(74);
        campo.textProperty().addListener(o -> conferir());
        comTextos.setFocusTraversable(false);
        comTextos.setDisable(pacote.textos.isEmpty());
        comTextos.selectedProperty().addListener(o -> conferir());
        quadroEscrito.getStyleClass().add("lista");

        var meio = new VBox(10, oque, moldura, dica, campo, comTextos, texto("Texto que vai junto:", null),
                quadroEscrito, conta);
        var rolagem = new ScrollPane(meio);
        rolagem.getStyleClass().add("rolagem");
        rolagem.setFitToWidth(true);
        rolagem.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rolagem.setFocusTraversable(false);
        rolagem.setMinHeight(60);
        VBox.setVgrow(rolagem, Priority.ALWAYS);

        recado.managedProperty().bind(recado.visibleProperty());
        for (var b : new Button[] {fechar, cancelar, apagar}) b.managedProperty().bind(b.visibleProperty());
        enviar.getStyleClass().add("principal");
        fechar.setOnAction(e -> fechar());
        enviar.setOnAction(e -> enviar());
        cancelar.setOnAction(e -> cancelar());
        cancelar.setVisible(false);
        apagar.setOnAction(e -> apagar());
        apagar.setVisible(false);
        var botoes = new HBox(apagar, cancelar, fechar, enviar); // Enviar não sai do lugar: um clique duplo só acerta ele
        botoes.getStyleClass().add("botoes");

        var painel = new VBox(titulo, linhaDestino, rolagem, recado, botoes);
        painel.getStyleClass().addAll("painel", "discord");
        painel.setPrefWidth(LARGURA);
        painel.setMaxSize(LARGURA, Region.USE_PREF_SIZE);
        setMargin(painel, new javafx.geometry.Insets(14));
        getChildren().add(painel);

        addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                if (grande != null) reduzir();
                else fechar();
                e.consume();
            } else if (e.getCode() == KeyCode.TAB) {
                e.consume(); // levaria o cursor para os cartões atrás
            }
        });
        // O que o campo não usou não chega aos atalhos do menu: o quadro não pode mudar agora.
        addEventHandler(KeyEvent.ANY, e -> e.consume());
        destino(destino);
        dizer(null, false);
        conferir();
    }

    void focar() {
        // Recém-aberto, o que está na rolagem ainda não entrou na janela e não aceitaria o foco.
        applyCss();
        layout();
        if (enviado) requestFocus();
        else campo.requestFocus();
    }

    void destino(Discord.Destino novo) {
        destino = novo;
        para.setText("Para: " + novo.apelido());
    }

    /** Null apaga o recado. */
    void dizer(String t, boolean erro) {
        recado.setText(t);
        recado.setVisible(t != null);
        recado.getStyleClass().remove("erro");
        if (erro) recado.getStyleClass().add("erro");
    }

    /** O texto exato que vai: a mensagem e, se a pessoa marcou, os textos dos cartões. */
    private String conteudo() {
        String mensagem = campo.getText().strip();
        if (!comTextos.isSelected() || pacote.textos.isEmpty()) return mensagem;
        return mensagem.isEmpty() ? pacote.textos : mensagem + "\n\n" + pacote.textos;
    }

    /** Mostra o que vai e só deixa enviar o que cabe. */
    private void conferir() {
        String vai = conteudo();
        escrito.setText(vai.isEmpty() ? "Nenhum: só a imagem." : vai);
        escrito.getStyleClass().remove("miudo");
        if (vai.isEmpty()) escrito.getStyleClass().add("miudo");
        boolean longo = vai.length() > Discord.MAIOR_TEXTO, pesada = pacote.png.length > Discord.MAIOR_ARQUIVO;
        conta.setText(numero(vai.length()) + " de " + numero(Discord.MAIOR_TEXTO) + " caracteres");
        if (trabalho != null || enviado) return;
        enviar.setDisable(longo || pesada);
        if (pesada) {
            dizer("A imagem tem " + tamanho(pacote.png.length) + ", e o Discord aceita até 20 MB. Selecione menos coisas.", true);
        } else if (longo) {
            dizer("O texto tem " + numero(vai.length()) + " caracteres, e o Discord aceita até "
                    + numero(Discord.MAIOR_TEXTO) + ". Encurte a mensagem"
                    + (comTextos.isSelected() ? " ou não mande os textos do quadro." : "."), true);
        } else {
            dizer(null, false);
        }
    }

    private void enviar() {
        String vai = conteudo();
        if (trabalho != null || enviado || enviar.isDisabled()) return;
        var onde = destino;
        dizer("Enviando para " + onde.apelido() + "…", false);
        comecar(() -> {
            String numero = discord.enviar(onde, vai, pacote.png);
            return () -> {
                enviado = true;
                // Daqui em diante, o painel só mostra o que foi.
                campo.setEditable(false);
                comTextos.setDisable(true);
                trocar.setVisible(false);
                esquecer.setVisible(false);
                enviar.setText("Enviado");
                enviar.setDisable(true);
                apagar.setVisible(numero != null);
                apagar.setUserData(numero);
                dizer("Enviado para " + onde.apelido() + "." + (numero == null ? ""
                        : " Dá para apagar de lá por aqui, enquanto este painel estiver aberto."), false);
                requestFocus();
            };
        });
        cancelar.setVisible(true);
    }

    private void apagar() {
        if (trabalho != null) return;
        var onde = destino;
        String numero = (String) apagar.getUserData();
        dizer("Apagando…", false);
        apagar.setDisable(true);
        comecar(() -> {
            discord.apagar(onde, numero);
            return () -> {
                apagar.setVisible(false);
                dizer("Mensagem apagada do Discord.", false);
            };
        });
    }

    private void cancelar() {
        trabalho.interrupt();
        trabalho = null;
        parou();
        dizer("Cancelei, mas a mensagem pode ter chegado: olhe o canal antes de enviar outra vez.", true);
        campo.requestFocus();
    }

    /** Trabalha fora da tela. Enquanto isso, nada do que vai pode mudar. */
    private void comecar(Trabalho oque) {
        trabalho = Thread.ofVirtual().unstarted(() -> {
            Thread eu = Thread.currentThread();
            Runnable fim;
            try {
                fim = oque.fazer();
            } catch (Falha e) {
                fim = () -> dizer(e.getMessage(), true);
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException e) {
                // Sem a mensagem do erro, que poderia ter o link.
                System.err.println("O Discord falhou: " + e.getClass().getName());
                fim = () -> dizer("Algo deu errado. Olhe o canal antes de tentar de novo.", true);
            }
            Runnable seguir = fim;
            Platform.runLater(() -> {
                if (trabalho != eu) return; // cancelado
                trabalho = null;
                parou();
                seguir.run();
            });
        });
        for (var n : new javafx.scene.Node[] {campo, comTextos, fechar, trocar, esquecer, enviar}) n.setDisable(true);
        requestFocus(); // o campo desligado não segura as teclas
        trabalho.start();
    }

    private void parou() {
        cancelar.setVisible(false);
        enviar.setDisable(enviado);
        for (var n : new javafx.scene.Node[] {fechar, trocar, esquecer, apagar}) n.setDisable(false);
        campo.setDisable(false);
        comTextos.setDisable(enviado || pacote.textos.isEmpty());
    }

    private void fechar() {
        if (trabalho == null) aoFechar.run();
    }

    /** A imagem que vai, na janela toda. Outro clique mostra no tamanho real, e arrastar passeia por ela. */
    private void ampliar() {
        var imagem = new Image(new ByteArrayInputStream(pacote.png));
        var vista = new ImageView(imagem);
        vista.setPreserveRatio(true);
        var centro = new StackPane(vista);
        var rolagem = new ScrollPane(centro);
        rolagem.getStyleClass().add("rolagem");
        rolagem.setFitToWidth(true);
        rolagem.setFitToHeight(true);
        rolagem.setPannable(true);
        rolagem.setFocusTraversable(false);
        // Inteira, mas nunca maior do que é.
        vista.setFitWidth(Math.min(imagem.getWidth(), getWidth() - 60));
        vista.setFitHeight(Math.min(imagem.getHeight(), getHeight() - 60));
        centro.setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.PRIMARY || !e.isStillSincePress()) return;
            boolean inteira = vista.getFitWidth() > 0;
            vista.setFitWidth(inteira ? 0 : Math.min(imagem.getWidth(), getWidth() - 60));
            vista.setFitHeight(inteira ? 0 : Math.min(imagem.getHeight(), getHeight() - 60));
        });
        var x = botao("Voltar");
        x.setOnAction(e -> reduzir());
        setAlignment(x, javafx.geometry.Pos.TOP_RIGHT);
        setMargin(x, new javafx.geometry.Insets(14, 28, 14, 14));
        grande = new StackPane(rolagem, x);
        grande.getStyleClass().addAll("painel", "discord", "ampliada");
        getChildren().add(grande);
        requestFocus();
    }

    private void reduzir() {
        getChildren().remove(grande);
        grande = null;
        focar();
    }

    private static String numero(int n) {
        return String.format(Locale.of("pt", "BR"), "%,d", n);
    }

    private static String tamanho(int bytes) {
        double mb = bytes / 1048576.0;
        return mb < 0.1 ? Math.max(1, bytes / 1024) + " KB" : String.format(Locale.of("pt", "BR"), "%.1f MB", mb);
    }

    private static Button botao(String t) {
        var b = new Button(t);
        b.setFocusTraversable(false); // sem foco, o Enter não aperta
        b.setMinWidth(Region.USE_PREF_SIZE);
        return b;
    }

    private static Label texto(String t, String estilo) {
        var l = new Label(t);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        if (estilo != null) l.getStyleClass().add(estilo);
        return l;
    }
}
