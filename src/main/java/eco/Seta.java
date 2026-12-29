package eco;

import java.util.Locale;

import javafx.beans.binding.Bindings;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;

final class Seta extends Forma {

    private static final double PONTA = 16, ABERTURA = Math.toRadians(27);

    private final double x0, y0;
    private double x1, y1;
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
        double angulo = Math.atan2(y1 - y0, x1 - x0);
        double ponta = Math.min(PONTA, tamanho() / 2);
        linha.getElements().setAll(new MoveTo(x0, y0), new LineTo(x1, y1),
                new MoveTo(x1 - ponta * Math.cos(angulo - ABERTURA), y1 - ponta * Math.sin(angulo - ABERTURA)),
                new LineTo(x1, y1),
                new LineTo(x1 - ponta * Math.cos(angulo + ABERTURA), y1 - ponta * Math.sin(angulo + ABERTURA)));
    }

    @Override
    double tamanho() {
        return Math.hypot(x1 - x0, y1 - y0);
    }

    /** A ponta vem do marcador que o {@link Desenho} põe no começo do arquivo. */
    @Override
    String svg() {
        double x = getLayoutX(), y = getLayoutY();
        return String.format(Locale.ROOT,
                "<line x1=\"%.2f\" y1=\"%.2f\" x2=\"%.2f\" y2=\"%.2f\" marker-end=\"url(#ponta)\"/>",
                x0 + x, y0 + y, x1 + x, y1 + y);
    }

    @Override
    String apagada() {
        return "Seta apagada";
    }
}
