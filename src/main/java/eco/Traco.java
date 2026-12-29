package eco;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import javafx.beans.binding.Bindings;
import javafx.geometry.Point2D;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.QuadCurveTo;

/** Um traço do lápis. */
final class Traco extends Forma {

    private final List<Point2D> pontos = new ArrayList<>();
    private final Path linha = new Path();

    Traco(double x, double y) {
        var alvo = new Path();
        Bindings.bindContent(alvo.getElements(), linha.getElements());
        contorno(alvo, linha);
        // A linha curtíssima faz um clique só virar um ponto na tela.
        linha.getElements().addAll(new MoveTo(x, y), new LineTo(x + 0.01, y));
        pontos.add(new Point2D(x, y));
    }

    Point2D ultimo() {
        return pontos.getLast();
    }

    /** Emenda um ponto. As curvas passam pelo meio de cada par, então a linha sai lisa. */
    @Override
    void puxar(double x, double y) {
        var novo = new Point2D(x, y);
        var antes = pontos.getLast();
        var meio = antes.midpoint(novo);
        var partes = linha.getElements();
        partes.removeLast();
        partes.addAll(new QuadCurveTo(antes.getX(), antes.getY(), meio.getX(), meio.getY()), new LineTo(x, y));
        pontos.add(novo);
    }

    /** Os pontos já na posição atual do traço. */
    List<Point2D> pontos() {
        return pontos.stream().map(p -> p.add(getLayoutX(), getLayoutY())).toList();
    }

    @Override
    double tamanho() {
        return Double.MAX_VALUE; // com o lápis, um clique só é um ponto de verdade
    }

    @Override
    String svg() {
        return pontos().stream()
                .map(p -> String.format(Locale.ROOT, "%.2f,%.2f", p.getX(), p.getY()))
                .collect(Collectors.joining(" ", "<polyline points=\"", "\"/>"));
    }

    @Override
    String apagada() {
        return "Traço apagado";
    }
}
