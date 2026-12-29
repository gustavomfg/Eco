package eco;

import java.util.UUID;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Shape;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Algo desenhado no quadro. Com a ferramenta de seleção, dá para clicar, mover e apagar. */
abstract class Forma extends Group implements Alvo {

    /** O que o quadro faz quando a forma muda. */
    interface Ouvinte {
        void moveu(Forma f, double antesX, double antesY);

        void apagar(Forma f);

        /** O texto está mudando agora. */
        void digitou(Texto t);

        /** A edição do texto acabou. */
        void editou(Texto t, String antes);
    }

    Ouvinte ouvinte;

    private final ReadOnlyObjectWrapper<Pincel> atual = new ReadOnlyObjectWrapper<>(Pincel.PADRAO);
    final ReadOnlyObjectProperty<Pincel> pincel = atual.getReadOnlyProperty();
    private Shape alvo, linha;

    private double pegaX, pegaY, antesX, antesY;
    private boolean pegou;

    Forma() {
        getStyleClass().add("forma");
        setOnMousePressed(e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            requestFocus();
            var p = noQuadro(e);
            antesX = getLayoutX();
            antesY = getLayoutY();
            pegaX = p.getX() - antesX;
            pegaY = p.getY() - antesY;
            pegou = true;
            e.consume();
        });
        setOnMouseDragged(e -> {
            if (!pegou) return;
            var p = noQuadro(e);
            relocar(p.getX() - pegaX, p.getY() - pegaY);
            e.consume();
        });
        setOnMouseReleased(e -> {
            if (!pegou || e.getButton() != MouseButton.PRIMARY) return;
            pegou = false;
            if (getLayoutX() != antesX || getLayoutY() != antesY) ouvinte.moveu(this, antesX, antesY);
            e.consume();
        });
        setOnKeyPressed(e -> {
            if (isFocused() && (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE)) {
                ouvinte.apagar(this);
                e.consume();
            }
        });
    }

    /** Leva a ponta que está sendo desenhada até ali. */
    abstract void puxar(double x, double y);

    /** O tamanho, para descartar um clique sem querer. */
    abstract double tamanho();

    /** O elemento SVG da forma, na posição atual. */
    abstract String svg();

    /** Como dizer que foi apagada. */
    abstract String apagada();

    final void pintar(Pincel p) {
        atual.set(p);
        estilizar();
    }

    /** Refaz a aparência conforme o pincel. */
    void estilizar() {
        if (linha == null) return;
        linha.setStrokeWidth(pincel.get().largura());
        alvo.setStrokeWidth(Math.max(12, pincel.get().largura() + 6));
    }

    /** A forma ganha um nome no arquivo quando a primeira seta gruda nela. */
    @Override
    public String chave() {
        if (getId() == null) setId("f" + UUID.randomUUID().toString().substring(0, 8));
        return "#" + getId();
    }

    /** Começa a redimensionar, ou devolve null se a forma não se redimensiona. */
    Ajuste ajuste() {
        return null;
    }

    @Override
    public double folga() {
        return pincel.get().largura() / 2;
    }

    void relocar(double x, double y) {
        setLayoutX(x);
        setLayoutY(y);
    }

    /**
     * Prepara o contorno visível e um igual, invisível e mais largo, para acertar o clique
     * sem mirar em 2 pixels. O miolo fica vazado: o clique passa para o que está embaixo.
     */
    final void contorno(Shape alvo, Shape linha) {
        this.alvo = alvo;
        this.linha = linha;
        for (Shape s : new Shape[] {alvo, linha}) {
            s.setFill(null);
            s.setStrokeLineCap(StrokeLineCap.ROUND);
            s.setStrokeLineJoin(StrokeLineJoin.ROUND);
        }
        alvo.setStroke(Color.TRANSPARENT);
        linha.getStyleClass().add("contorno");
        getChildren().addAll(alvo, linha);
        estilizar();
    }

    private Point2D noQuadro(MouseEvent e) {
        return getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
    }
}
