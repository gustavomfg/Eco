package eco;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import javafx.beans.binding.Bindings;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.PathElement;
import javafx.scene.shape.QuadCurveTo;

/** Um traço do lápis, com a ponta redonda, caligráfica ou de marca-texto. */
final class Traco extends Forma {

    private static final double CANETA = Math.toRadians(-45);

    private final List<Point2D> pontos = new ArrayList<>();
    /** O caminho por onde o lápis passou. É também o alvo do clique. */
    private final Path curva = new Path();
    private final Path linha = new Path();
    /** Na caligráfica, quantos elementos do fim são provisórios: o pedaço até o último ponto. */
    private int sobra;

    Traco(double x, double y) {
        pontos.add(new Point2D(x, y));
        curva.getElements().setAll(caminho());
        contorno(curva, linha);
    }

    /** As curvas passam pelo meio de cada par de pontos, então a linha sai lisa. */
    private List<PathElement> caminho() {
        var partes = new ArrayList<PathElement>();
        Point2D p = pontos.getFirst();
        partes.add(new MoveTo(p.getX(), p.getY()));
        // A linha curtíssima faz um clique só virar um ponto na tela.
        if (pontos.size() == 1) partes.add(new LineTo(p.getX() + 0.01, p.getY()));
        for (int i = 1; i < pontos.size(); i++) {
            Point2D novo = pontos.get(i), meio = p.midpoint(novo);
            partes.add(new QuadCurveTo(p.getX(), p.getY(), meio.getX(), meio.getY()));
            p = novo;
        }
        if (pontos.size() > 1) partes.add(new LineTo(p.getX(), p.getY()));
        return partes;
    }

    @Override
    public Bounds caixa() {
        double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
        for (Point2D p : pontos) {
            x0 = Math.min(x0, p.getX());
            y0 = Math.min(y0, p.getY());
            x1 = Math.max(x1, p.getX());
            y1 = Math.max(y1, p.getY());
        }
        return new BoundingBox(x0 + getLayoutX(), y0 + getLayoutY(), x1 - x0, y1 - y0);
    }

    /** Num risco, só vale perto da linha: um círculo à mão não é uma caixa cheia. */
    @Override
    public boolean pega(Point2D p, Point2D deFora, double tolerancia) {
        double limite = tolerancia + folga();
        Point2D q = p.subtract(getLayoutX(), getLayoutY()), a = pontos.getFirst();
        for (Point2D b : pontos) {
            Point2D ab = b.subtract(a);
            double t = ab.magnitude() < 1e-9 ? 0
                    : Math.clamp(q.subtract(a).dotProduct(ab) / ab.dotProduct(ab), 0, 1);
            if (q.distance(a.add(ab.multiply(t))) <= limite) return true;
            a = b;
        }
        return false;
    }

    @Override
    public double area() {
        return 0;
    }

    @Override
    public Point2D encostar(Point2D mira, Point2D de) {
        return mira;
    }

    @Override
    public Ajuste ajuste() {
        var antes = List.copyOf(pontos);
        Bounds de = caixa();
        double origemX = de.getMinX() - getLayoutX(), origemY = de.getMinY() - getLayoutY();
        if (de.getWidth() < 1 && de.getHeight() < 1) return null; // um ponto só
        return c -> {
            // Sem largura (ou altura) não há o que esticar: evita dividir por zero.
            double sx = de.getWidth() < 1 ? 1 : c.getWidth() / de.getWidth();
            double sy = de.getHeight() < 1 ? 1 : c.getHeight() / de.getHeight();
            double x = c.getMinX() - getLayoutX(), y = c.getMinY() - getLayoutY();
            pontos.clear();
            for (Point2D p : antes) {
                pontos.add(new Point2D(x + (p.getX() - origemX) * sx, y + (p.getY() - origemY) * sy));
            }
            curva.getElements().setAll(caminho());
            if (caligrafica()) estilizar();
        };
    }

    @Override
    public double folga() {
        return caligrafica() ? pincel.get().grossura() * 1.2 : super.folga();
    }

    Point2D ultimo() {
        return pontos.getLast();
    }

    /** Emenda um ponto, sem refazer o caminho inteiro. */
    @Override
    void puxar(double x, double y) {
        var novo = new Point2D(x, y);
        var antes = pontos.getLast();
        var meio = antes.midpoint(novo);
        var partes = curva.getElements();
        partes.removeLast();
        partes.addAll(new QuadCurveTo(antes.getX(), antes.getY(), meio.getX(), meio.getY()), new LineTo(x, y));
        pontos.add(novo);
        if (caligrafica()) emendarCaneta(pontos.size() - 1);
    }

    private boolean caligrafica() {
        return pincel.get().ponta() == Pincel.Ponta.CALIGRAFICA;
    }

    @Override
    void estilizar() {
        super.estilizar();
        Bindings.unbindContent(linha.getElements(), curva.getElements());
        linha.getStyleClass().removeAll("caligrafica", "marca-texto");
        switch (pincel.get().ponta()) {
            case REDONDA -> Bindings.bindContent(linha.getElements(), curva.getElements());
            case MARCA_TEXTO -> {
                Bindings.bindContent(linha.getElements(), curva.getElements());
                linha.getStyleClass().add("marca-texto");
            }
            case CALIGRAFICA -> {
                linha.getStyleClass().add("caligrafica");
                linha.setStrokeWidth(1); // nunca some, nem quando o risco segue a inclinação da caneta
                var p = pontos.getFirst();
                sobra = 0;
                linha.getElements().clear();
                carimbar(p, p.add(0.01, 0));
                sobra = linha.getElements().size();
                for (int i = 1; i < pontos.size(); i++) emendarCaneta(i);
            }
        }
    }

    /** Leva a caneta até o ponto i, pela mesma curva da linha comum. */
    private void emendarCaneta(int i) {
        var partes = linha.getElements();
        partes.remove(partes.size() - sobra, partes.size());
        Point2D controle = pontos.get(i - 1), fim = pontos.get(i).midpoint(controle);
        Point2D inicio = i == 1 ? controle : pontos.get(i - 2).midpoint(controle);
        int passos = (int) Math.clamp(inicio.distance(fim) / 4, 1, 8);
        Point2D de = inicio;
        for (int k = 1; k <= passos; k++) {
            double t = (double) k / passos;
            Point2D ate = inicio.interpolate(controle, t).interpolate(controle.interpolate(fim, t), t);
            carimbar(de, ate);
            de = ate;
        }
        int antes = partes.size();
        carimbar(fim, pontos.get(i));
        sobra = partes.size() - antes;
    }

    /** A área que uma caneta chata e inclinada cobre indo de um ponto a outro. */
    private void carimbar(Point2D de, Point2D ate) {
        double meia = pincel.get().grossura() * 1.2;
        double nx = meia * Math.cos(CANETA), ny = meia * Math.sin(CANETA);
        // Todos no mesmo sentido: sentidos opostos se anulariam e abririam buracos no risco.
        if ((ate.getX() - de.getX()) * ny - (ate.getY() - de.getY()) * nx < 0) {
            nx = -nx;
            ny = -ny;
        }
        linha.getElements().addAll(new MoveTo(de.getX() - nx, de.getY() - ny),
                new LineTo(ate.getX() - nx, ate.getY() - ny), new LineTo(ate.getX() + nx, ate.getY() + ny),
                new LineTo(de.getX() + nx, de.getY() + ny), new ClosePath());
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
        String lista = pontos().stream()
                .map(p -> String.format(Locale.ROOT, "%.2f,%.2f", p.getX(), p.getY()))
                .collect(Collectors.joining(" "));
        double g = pincel.get().grossura();
        return switch (pincel.get().ponta()) {
            case REDONDA -> "<polyline stroke-width=\"" + g + "\" points=\"" + lista + "\"/>";
            case MARCA_TEXTO -> "<polyline data-ponta=\"MARCA_TEXTO\" data-grossura=\"" + g + "\" stroke-width=\""
                    + pincel.get().largura() + "\" stroke=\"#ffd43b\" stroke-opacity=\"0.45\" stroke-linecap=\"square\""
                    + " points=\"" + lista + "\"/>";
            // O contorno é para os outros programas; o Eco refaz tudo a partir dos pontos.
            case CALIGRAFICA -> "<path data-ponta=\"CALIGRAFICA\" data-grossura=\"" + g + "\" stroke-width=\"1\""
                    + " fill=\"#1b1b1f\" data-pontos=\"" + lista + "\" d=\"" + contornoSvg() + "\"/>";
        };
    }

    private String contornoSvg() {
        var s = new StringBuilder();
        for (PathElement e : linha.getElements()) {
            switch (e) {
                case MoveTo m -> s.append('M').append(par(m.getX(), m.getY()));
                case LineTo l -> s.append('L').append(par(l.getX(), l.getY()));
                default -> s.append('Z');
            }
        }
        return s.toString();
    }

    private String par(double x, double y) {
        return String.format(Locale.ROOT, "%.1f %.1f", x + getLayoutX(), y + getLayoutY());
    }

    @Override
    String apagada() {
        return "Traço apagado";
    }
}
