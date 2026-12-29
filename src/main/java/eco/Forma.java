package eco;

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
abstract class Forma extends Group {

    static final double GROSSURA = 2.5;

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

    void relocar(double x, double y) {
        setLayoutX(x);
        setLayoutY(y);
    }

    /**
     * Prepara o contorno visível e um igual, invisível e mais largo, para acertar o clique
     * sem mirar em 2 pixels. O miolo fica vazado: o clique passa para o que está embaixo.
     */
    final void contorno(Shape alvo, Shape linha) {
        for (Shape s : new Shape[] {alvo, linha}) {
            s.setFill(null);
            s.setStrokeLineCap(StrokeLineCap.ROUND);
            s.setStrokeLineJoin(StrokeLineJoin.ROUND);
        }
        alvo.setStroke(Color.TRANSPARENT);
        alvo.setStrokeWidth(12);
        linha.setStrokeWidth(GROSSURA);
        linha.getStyleClass().add("contorno");
        getChildren().addAll(alvo, linha);
    }

    private Point2D noQuadro(MouseEvent e) {
        return getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
    }
}
