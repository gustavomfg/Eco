package eco;

import java.util.Locale;

import javafx.beans.binding.Bindings;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;

final class Seta extends Forma {

    private static final double ABERTURA = Math.toRadians(27);

    private double x0, y0, x1, y1;
    private final Path linha = new Path();

    Seta(double x, double y) {
        x0 = x;
        y0 = y;
        var alvo = new Path();
        Bindings.bindContent(alvo.getElements(), linha.getElements());
        contorno(alvo, linha);
        puxar(x, y);
    }

    @Override
    void puxar(double x, double y) {
        x1 = x;
        y1 = y;
        estilizar();
    }

    /** Onde está o fim (a cabeça) ou o começo, no espaço do quadro. */
    Point2D ponta(boolean fim) {
        return new Point2D((fim ? x1 : x0) + getLayoutX(), (fim ? y1 : y0) + getLayoutY());
    }

    void levar(boolean fim, Point2D p) {
        double x = p.getX() - getLayoutX(), y = p.getY() - getLayoutY();
        if (fim) {
            x1 = x;
            y1 = y;
        } else {
            x0 = x;
            y0 = y;
        }
        estilizar();
    }

    /** A ponta cresce com a espessura, mas nunca passa da metade da seta. */
    @Override
    void estilizar() {
        super.estilizar();
        double angulo = Math.atan2(y1 - y0, x1 - x0);
        double ponta = Math.min(10 + 2.4 * pincel.get().grossura(), tamanho() / 2);
        linha.getElements().setAll(new MoveTo(x0, y0), new LineTo(x1, y1),
                new MoveTo(x1 - ponta * Math.cos(angulo - ABERTURA), y1 - ponta * Math.sin(angulo - ABERTURA)),
                new LineTo(x1, y1),
                new LineTo(x1 - ponta * Math.cos(angulo + ABERTURA), y1 - ponta * Math.sin(angulo + ABERTURA)));
    }

    @Override
    Bounds caixa() {
        return new BoundingBox(Math.min(x0, x1) + getLayoutX(), Math.min(y0, y1) + getLayoutY(),
                Math.abs(x1 - x0), Math.abs(y1 - y0));
    }

    @Override
    double tamanho() {
        return Math.hypot(x1 - x0, y1 - y0);
    }

    @Override
    String svg() {
        double dx = getLayoutX(), dy = getLayoutY();
        var d = new StringBuilder();
        for (var e : linha.getElements()) {
            if (e instanceof MoveTo m) d.append(String.format(Locale.ROOT, "M%.2f %.2f", m.getX() + dx, m.getY() + dy));
            if (e instanceof LineTo l) d.append(String.format(Locale.ROOT, "L%.2f %.2f", l.getX() + dx, l.getY() + dy));
        }
        return String.format(Locale.ROOT,
                "<path data-seta=\"%.2f,%.2f %.2f,%.2f\" stroke-width=\"%s\" d=\"%s\"/>",
                x0 + dx, y0 + dy, x1 + dx, y1 + dy, pincel.get().grossura(), d);
    }

    @Override
    String apagada() {
        return "Seta apagada";
    }
}
