package eco;

import java.util.ArrayList;
import java.util.List;

import javafx.beans.binding.Bindings;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/** Um traço do lápis. Com a ferramenta de seleção, dá para clicar nele, mover e apagar. */
final class Traco extends Group {

    static final double GROSSURA = 2.5;

    private final List<Point2D> pontos = new ArrayList<>();
    private final Path linha = new Path();
    private double pegaX, pegaY, antesX, antesY;

    /** O aviso de mover recebe onde o traço estava antes. */
    interface AoMover {
        void moveu(double antesX, double antesY);
    }

    Traco(AoMover aoMover, Runnable aoApagar) {
        linha.getStyleClass().add("traco");
        linha.setStrokeWidth(GROSSURA);
        // Uma faixa invisível mais larga, para acertar o clique sem mirar em 2 pixels.
        var alvo = new Path();
        alvo.setStroke(Color.TRANSPARENT);
        alvo.setStrokeWidth(12);
        for (Path p : List.of(alvo, linha)) {
            p.setFill(null);
            p.setStrokeLineCap(StrokeLineCap.ROUND);
            p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        }
        Bindings.bindContent(alvo.getElements(), linha.getElements());
        getStyleClass().add("desenho");
        getChildren().addAll(alvo, linha);

        setOnMousePressed(e -> {
            if (e.getButton() != MouseButton.PRIMARY) return;
            requestFocus();
            var p = noQuadro(e);
            antesX = getLayoutX();
            antesY = getLayoutY();
            pegaX = p.getX() - antesX;
            pegaY = p.getY() - antesY;
            e.consume();
        });
        setOnMouseDragged(e -> {
            if (!e.isPrimaryButtonDown()) return;
            var p = noQuadro(e);
            relocar(p.getX() - pegaX, p.getY() - pegaY);
            e.consume();
        });
        setOnMouseReleased(e -> {
            if (getLayoutX() != antesX || getLayoutY() != antesY) aoMover.moveu(antesX, antesY);
            antesX = getLayoutX();
            antesY = getLayoutY();
            e.consume();
        });
        setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                aoApagar.run();
                e.consume();
            }
        });
    }

    private Point2D noQuadro(MouseEvent e) {
        return getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
    }

    void relocar(double x, double y) {
        setLayoutX(x);
        setLayoutY(y);
    }

    Point2D ultimo() {
        return pontos.getLast();
    }

    /** Emenda um ponto. As curvas passam pelo meio de cada par, então a linha sai lisa. */
    void adicionar(double x, double y) {
        var novo = new Point2D(x, y);
        var partes = linha.getElements();
        if (pontos.isEmpty()) {
            // A linha curtíssima faz um clique só virar um ponto na tela.
            partes.addAll(new MoveTo(x, y), new LineTo(x + 0.01, y));
        } else {
            var antes = pontos.getLast();
            var meio = antes.midpoint(novo);
            partes.removeLast();
            partes.addAll(new QuadCurveTo(antes.getX(), antes.getY(), meio.getX(), meio.getY()), new LineTo(x, y));
        }
        pontos.add(novo);
    }

    /** Os pontos já na posição atual do traço. */
    List<Point2D> pontos() {
        return pontos.stream().map(p -> p.add(getLayoutX(), getLayoutY())).toList();
    }
}
