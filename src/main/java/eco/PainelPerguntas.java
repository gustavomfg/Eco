package eco;

import java.util.List;
import java.util.function.Consumer;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** O painel à direita: os textos selecionados, que são o que vai para a IA, a resposta e a pergunta. */
final class PainelPerguntas extends VBox {

    static final double LARGURA = 380;

    interface AoGuardar {
        void guardar(String pergunta, Consulta.Resposta resposta, List<Consulta.Fonte> enviadas);
    }

    private final Provedor provedor;
    private final Consumer<Consulta.Citacao> aoClicarNaFonte;
    private final Consumer<String> pedirChave;
    private final AoGuardar aoGuardar;

    private final Label quantos = new Label();
    private final VBox lista = new VBox(8);
    private final ScrollPane rolagemLista = rolagem(lista);
    private final VBox resposta = new VBox(10);
    private final ScrollPane rolagemResposta = rolagem(resposta);
    private final TextArea campo = new TextArea();
    private final Button enviar = new Button("Enviar");

    private List<Consulta.Fonte> fontes = List.of();
    private Thread trabalho;

    /** pedirChave recebe por que ela é necessária. */
    PainelPerguntas(Provedor provedor, Consumer<Consulta.Citacao> aoClicarNaFonte, Consumer<String> pedirChave,
            AoGuardar aoGuardar, Runnable aoFechar, Runnable aoSair) {
        this.provedor = provedor;
        this.aoClicarNaFonte = aoClicarNaFonte;
        this.pedirChave = pedirChave;
        this.aoGuardar = aoGuardar;
        getStyleClass().addAll("painel", "perguntas");
        setPrefWidth(LARGURA);
        setMaxWidth(LARGURA);

        var titulo = new Label("Perguntar ao " + provedor.nome());
        titulo.getStyleClass().add("titulo");
        var espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        var fechar = new Button("×");
        fechar.getStyleClass().add("fechar");
        fechar.setFocusTraversable(false);
        fechar.setOnAction(e -> aoFechar.run());

        rolagemLista.setMinHeight(70);
        rolagemLista.setMaxHeight(210);
        VBox.setVgrow(rolagemResposta, Priority.ALWAYS);
        rolagemResposta.setMinHeight(60);
        rolagemResposta.getStyleClass().add("resposta");

        campo.setPromptText("Pergunte sobre o que está selecionado…");
        campo.setWrapText(true);
        campo.setPrefRowCount(3);
        campo.setMinHeight(74);
        campo.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER && !e.isShiftDown()) perguntar();
            else if (e.getCode() == KeyCode.ESCAPE) aoSair.run();
            else return;
            e.consume();
        });

        var aviso = new Label(provedor.aviso());
        aviso.getStyleClass().add("miudo");
        aviso.setWrapText(true);
        aviso.setMinHeight(Region.USE_PREF_SIZE);
        var trocar = new Hyperlink("Trocar chave");
        trocar.setFocusTraversable(false);
        trocar.setOnAction(e -> pedirChave.accept(null));
        enviar.getStyleClass().add("principal");
        enviar.setFocusTraversable(false);
        enviar.setOnAction(e -> {
            if (trabalho == null) perguntar();
            else cancelar();
        });
        var meio = new Region();
        HBox.setHgrow(meio, Priority.ALWAYS);
        var pe = new HBox(trocar, meio, enviar);
        pe.getStyleClass().add("botoes");

        getChildren().addAll(new HBox(titulo, espaco, fechar), quantos, rolagemLista, rolagemResposta, campo, aviso, pe);
        mostrar(List.of(), 0);
    }

    private static ScrollPane rolagem(VBox conteudo) {
        var r = new ScrollPane(conteudo);
        r.getStyleClass().add("lista");
        r.setFitToWidth(true);
        r.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        r.setFocusTraversable(false);
        return r;
    }

    void focar() {
        campo.requestFocus();
    }

    /** O que está selecionado agora. O que aparece aqui, inteiro, é o que será enviado. */
    void mostrar(List<Consulta.Fonte> novas, int semTexto) {
        String fora = semTexto == 0 ? "" : semTexto == 1 ? " (1 sem texto não vai)" : " (" + semTexto + " sem texto não vão)";
        quantos.setText(novas.isEmpty() ? "Nada selecionado" + fora
                : (novas.size() == 1 ? "Vai ser enviado 1 texto" : "Vão ser enviados " + novas.size() + " textos") + fora);
        if (novas.equals(fontes) && !lista.getChildren().isEmpty()) return;
        fontes = List.copyOf(novas);
        rolagemLista.setPrefHeight(fontes.isEmpty() ? 70 : 210);
        lista.getChildren().clear();
        if (fontes.isEmpty()) {
            lista.getChildren().add(texto("Selecione os cartões e textos que a IA pode ler: Shift + clique em cada um, "
                    + "ou Shift + arrastar no vazio.", "miudo"));
        }
        for (int i = 0; i < fontes.size(); i++) {
            lista.getChildren().add(texto((i + 1) + ".  " + fontes.get(i).texto().strip(), null));
        }
    }

    /** Outro quadro: nada daqui vale mais. */
    void esquecer() {
        cancelar();
        resposta.getChildren().clear();
        mostrar(List.of(), 0);
    }

    void cancelar() {
        if (trabalho == null) return;
        trabalho.interrupt();
        trabalho = null;
        enviar.setText("Enviar");
        dizer("Pergunta cancelada.");
    }

    private void perguntar() {
        String pergunta = campo.getText().strip();
        if (trabalho != null) return;
        if (fontes.isEmpty()) {
            dizer("Selecione pelo menos um cartão ou texto.");
            return;
        }
        if (pergunta.isEmpty()) {
            dizer("Escreva a pergunta.");
            return;
        }
        var enviadas = fontes;
        dizer("Perguntando…");
        enviar.setText("Cancelar");
        trabalho = Thread.ofVirtual().unstarted(() -> {
            Thread eu = Thread.currentThread();
            Runnable fim;
            try {
                String chave = Cofre.ler(provedor);
                if (chave == null) throw new Provedor.ChaveRecusada("");
                var r = Consulta.perguntar(provedor, chave, pergunta, enviadas);
                fim = () -> responder(pergunta, r, enviadas);
            } catch (Provedor.ChaveRecusada e) {
                fim = () -> {
                    dizer(e.getMessage().isEmpty() ? "Falta a chave do " + provedor.nome() + "." : e.getMessage());
                    pedirChave.accept(e.getMessage());
                };
            } catch (Provedor.Sobrecarregado e) {
                fim = () -> oferecerDeNovo(e.getMessage());
            } catch (Falha e) {
                fim = () -> dizer(e.getMessage());
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException e) {
                System.err.println("A pergunta falhou: " + e.getClass().getName());
                fim = () -> dizer("Algo deu errado. Tente de novo.");
            }
            Runnable seguir = fim;
            Platform.runLater(() -> {
                if (trabalho != eu) return; // cancelada, ou de outro quadro
                trabalho = null;
                enviar.setText("Enviar");
                seguir.run();
            });
        });
        trabalho.start();
    }

    void dizer(String recado) {
        resposta.getChildren().setAll(texto(recado, "miudo"));
    }

    /** Só tenta de novo se a pessoa pedir, com o mesmo modelo. A pergunta continua escrita no campo. */
    private void oferecerDeNovo(String recado) {
        dizer(recado);
        var deNovo = new Button("Tentar de novo");
        deNovo.getStyleClass().add("principal");
        deNovo.setFocusTraversable(false);
        deNovo.setOnAction(e -> perguntar());
        resposta.getChildren().add(deNovo);
    }

    private void responder(String pergunta, Consulta.Resposta r, List<Consulta.Fonte> enviadas) {
        resposta.getChildren().setAll(texto(pergunta, "pergunta"));
        if (!r.encontrou()) {
            resposta.getChildren().add(texto("A resposta não está nos textos enviados.", "miudo"));
        }
        for (var parte : r.partes()) {
            var bloco = new VBox(2, texto(parte.texto(), null));
            for (var c : parte.citacoes()) {
                String t = c.trecho().replaceAll("\\s+", " ");
                var link = new Hyperlink(c.numero() + "  “" + (t.length() > 90 ? t.substring(0, 90) + "…" : t) + "”");
                link.setWrapText(true);
                link.setFocusTraversable(false);
                link.setMinHeight(Region.USE_PREF_SIZE);
                link.setOnAction(e -> {
                    link.setVisited(false);
                    aoClicarNaFonte.accept(c);
                });
                bloco.getChildren().add(link);
            }
            if (parte.citacoes().isEmpty() && r.encontrou()) bloco.getChildren().add(texto("sem fonte", "sem-fonte"));
            resposta.getChildren().add(bloco);
        }
        if (r.encontrou()) {
            var guardar = new Button("Guardar como cartão");
            guardar.getStyleClass().add("guardar");
            guardar.setFocusTraversable(false);
            guardar.setOnAction(e -> aoGuardar.guardar(pergunta, r, enviadas));
            resposta.getChildren().add(guardar);
        }
        rolagemResposta.setVvalue(0);
        campo.clear();
    }

    private static Label texto(String t, String estilo) {
        var l = new Label(t);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        if (estilo != null) l.getStyleClass().add(estilo);
        return l;
    }
}
