package eco;

import javafx.beans.value.ObservableValue;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TextArea;
import javafx.scene.control.skin.TextAreaSkin;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Um cartão do quadro: a barra (arrastar, apagar) e o texto. */
final class Cartao extends VBox implements Alvo {

    /** O tamanho com que um cartão nasce, e até onde ele encolhe. */
    static final double LARGURA = 260, ALTURA = 170;
    private static final double MENOR_LARGURA = 120, MENOR_ALTURA = 70, MAIOR = 5000;

    /** O arquivo. Só muda se o cartão volta da lixeira e o nome antigo já foi reusado. */
    String nome;
    final TextArea texto = new TextArea();
    boolean alterado;
    /** Por cima do campo, quando ele não está em edição e tem algo para formatar. */
    private final Formatado formatado = new Formatado();
    private final ObservableValue<Boolean> editando = sceneProperty().flatMap(Scene::focusOwnerProperty)
            .map(n -> n == texto).orElse(false);

    private double largura, altura;
    private double pegaX, pegaY, antesX, antesY;
    private boolean arrastou;

    /** Recebe onde o cartão estava antes. */
    interface AoMover {
        void moveu(double antesX, double antesY);
    }

    Cartao(String nome, String conteudo, double x, double y, AoMover aoMover, Runnable aoApagar) {
        this.nome = nome;
        getStyleClass().add("cartao");
        setMinSize(MENOR_LARGURA, MENOR_ALTURA);
        tamanho(LARGURA, ALTURA);
        relocate(x, y);
        setFocusTraversable(true);

        var fechar = new Button("×");
        fechar.getStyleClass().add("fechar");
        fechar.setFocusTraversable(false);
        fechar.setOnAction(e -> aoApagar.run());
        fechar.visibleProperty().bind(hoverProperty().or(focusWithinProperty()));

        var espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);
        var barra = new HBox(espaco, fechar);
        barra.getStyleClass().add("barra");
        barra.setOnMousePressed(this::pegar);
        barra.setOnMouseDragged(this::arrastar);
        barra.setOnMouseReleased(e -> {
            if (arrastou) aoMover.moveu(antesX, antesY);
            arrastou = false;
            e.consume();
        });

        texto.setText(conteudo);
        texto.setWrapText(true);
        texto.setPromptText("Escreva aqui…");
        var pilha = new StackPane(texto, formatado);
        pilha.setMinHeight(0);
        VBox.setVgrow(pilha, Priority.ALWAYS);
        editando.addListener((o, antes, agora) -> formatar());
        texto.textProperty().addListener((o, antes, agora) -> formatar());
        texto.selectionProperty().addListener((o, antes, agora) -> {
            if (formatado.isVisible()) formatado.marcar(agora);
        });
        formatado.getContent().setOnMousePressed(this::comecarEdicao);
        formatado.getContent().setOnMouseDragged(this::estenderSelecao);
        formatar();
        // Esc sai do texto e deixa o cartão selecionado.
        texto.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                requestFocus();
                e.consume();
            }
        });

        setOnKeyPressed(e -> {
            if (isFocused() && (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE)) {
                aoApagar.run();
                e.consume();
            }
        });
        addEventFilter(MouseEvent.MOUSE_PRESSED, e -> toFront());

        getChildren().addAll(barra, pilha);
    }

    /** Mostra o Markdown formatado ou, em edição, o texto cru, que é o que vai para o arquivo. */
    private void formatar() {
        boolean mostrar = !editando.getValue() && Formatado.tem(texto.getText());
        boolean surgiu = mostrar && !formatado.isVisible();
        formatado.setVisible(mostrar);
        // Transparente, e não invisível: um campo invisível não poderia receber o foco.
        texto.setOpacity(mostrar ? 0 : 1);
        if (!mostrar) return;
        formatado.mostrar(texto.getText());
        formatado.marcar(texto.getSelection());
        if (surgiu && getScene() != null) formatado.rolarAte(parteRolada());
    }

    /** Quanto do texto cru está rolado, de 0 a 1. */
    private double parteRolada() {
        ScrollBar b = barraDeRolagem();
        return b == null || b.getMax() <= b.getMin() ? 0 : (b.getValue() - b.getMin()) / (b.getMax() - b.getMin());
    }

    /** Marca um trecho do texto cru e o deixa à vista, sem começar a editar. */
    void grifar(int de, int ate) {
        texto.selectRange(de, ate);
        if (formatado.isVisible()) formatado.rolarAte(0);
    }

    private void comecarEdicao(MouseEvent e) {
        int onde = formatado.posicao(e.getSceneX(), e.getSceneY());
        texto.requestFocus();
        if (e.getButton() == MouseButton.PRIMARY) texto.positionCaret(onde);
        e.consume();
    }

    /** O clique que abriu a edição continua como arrasto: seleciona, já no texto cru. */
    private void estenderSelecao(MouseEvent e) {
        if (e.isPrimaryButtonDown() && !e.isStillSincePress() && texto.getSkin() instanceof TextAreaSkin s) {
            var p = texto.sceneToLocal(e.getSceneX(), e.getSceneY());
            texto.selectRange(texto.getAnchor(), s.getIndex(p.getX(), p.getY()).getInsertionIndex());
        }
        e.consume();
    }

    /** Sempre num ponto inteiro: entre dois pixels, o JavaFX borra as letras. */
    @Override
    public void relocate(double x, double y) {
        super.relocate(Math.round(x), Math.round(y));
    }

    @Override
    public Bounds caixa() {
        return new BoundingBox(getLayoutX(), getLayoutY(), largura, altura);
    }

    void tamanho(double novaLargura, double novaAltura) {
        largura = Math.clamp(novaLargura, MENOR_LARGURA, MAIOR);
        altura = Math.clamp(novaAltura, MENOR_ALTURA, MAIOR);
        setPrefSize(largura, altura);
        resize(largura, altura); // já, sem esperar o próximo quadro: as setas grudadas vão junto
    }

    @Override
    public Ajuste ajuste() {
        return new Ajuste() {
            @Override
            public void caber(Bounds c) {
                relocate(c.getMinX(), c.getMinY());
                tamanho(c.getWidth(), c.getHeight());
            }

            @Override
            public double larguraMinima() {
                return MENOR_LARGURA;
            }

            @Override
            public double alturaMinima() {
                return MENOR_ALTURA;
            }
        };
    }

    @Override
    public String chave() {
        return "cartao:" + nome;
    }

    /** Na imagem exportada, uma borda desta espessura, por fora, para o cartão não sumir no fundo. Com 0, volta ao normal. */
    void paraFoto(double borda) {
        getStyleClass().remove("foto");
        setStyle(null);
        if (borda == 0) return;
        getStyleClass().add("foto");
        setStyle("-fx-background-insets: " + -borda + ", 0; -fx-background-radius: " + (10 + borda) + ", 10;");
    }

    /** O texto tem mais linhas do que cabem, então o scroll é dele quando está em edição. */
    boolean querScroll() {
        if (!texto.isFocused()) return false;
        return barraDeRolagem() != null;
    }

    private ScrollBar barraDeRolagem() {
        for (Node n : texto.lookupAll(".scroll-bar")) {
            if (n instanceof ScrollBar b && b.isVisible()
                    && b.getOrientation() == javafx.geometry.Orientation.VERTICAL) return b;
        }
        return null;
    }

    private void pegar(MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY) return;
        requestFocus();
        var p = getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
        pegaX = p.getX() - getLayoutX();
        pegaY = p.getY() - getLayoutY();
        antesX = getLayoutX();
        antesY = getLayoutY();
        e.consume();
    }

    private void arrastar(MouseEvent e) {
        if (!e.isPrimaryButtonDown()) return;
        var p = getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
        relocate(p.getX() - pegaX, p.getY() - pegaY);
        arrastou = true;
        e.consume();
    }
}
