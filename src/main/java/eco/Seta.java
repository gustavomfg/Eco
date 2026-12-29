package eco;

import java.util.Locale;
import java.util.Map;

import javafx.beans.binding.Bindings;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;

/** Uma seta. Cada ponta pode estar solta ou grudada em um {@link Alvo}, que ela acompanha. */
final class Seta extends Forma {

    /** Tudo o que define a seta, no espaço do quadro. Serve para desfazer. */
    record Estado(Point2D inicio, Point2D fim, Ancora noInicio, Ancora noFim) {}

    private static final double ABERTURA = Math.toRadians(27);

    private double x0, y0, x1, y1;
    private Ancora noInicio, noFim;
    /** As ligações lidas do arquivo, até todos os alvos estarem no quadro. */
    private String ligaInicio = "", ligaFim = "";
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

    Ancora ancora(boolean fim) {
        return fim ? noFim : noInicio;
    }

    /** Põe a ponta num lugar, solta. A outra, se estiver grudada, se ajeita. */
    void levar(boolean fim, Point2D p) {
        grudar(fim, null);
        pontas(fim ? ponta(false) : p, fim ? p : ponta(true));
        seguir();
    }

    /** Gruda a ponta (ou solta, com null). Depois das duas prontas, {@link #seguir} acerta a linha. */
    void grudar(boolean fim, Ancora a) {
        if (fim) noFim = a;
        else noInicio = a;
    }

    /** Refaz a linha conforme os alvos. Devolve se algo mudou de lugar. */
    boolean seguir() {
        boolean i = noInicio != null && noInicio.vale(), f = noFim != null && noFim.vale();
        if (!i && !f) return false;
        Point2D a = i ? noInicio.ponto() : ponta(false), b = f ? noFim.ponto() : ponta(true);
        Point2D de = i ? noInicio.alvo().encostar(a, b) : a, ate = f ? noFim.alvo().encostar(b, a) : b;
        // A tolerância é o arredondamento do arquivo: abrir um quadro não pode marcá-lo como alterado.
        if (de.distance(ponta(false)) < 0.02 && ate.distance(ponta(true)) < 0.02) return false;
        pontas(de, ate);
        return true;
    }

    private void pontas(Point2D de, Point2D ate) {
        x0 = de.getX() - getLayoutX();
        y0 = de.getY() - getLayoutY();
        x1 = ate.getX() - getLayoutX();
        y1 = ate.getY() - getLayoutY();
        estilizar();
    }

    Estado estado() {
        return new Estado(ponta(false), ponta(true), noInicio, noFim);
    }

    void voltar(Estado e) {
        noInicio = e.noInicio;
        noFim = e.noFim;
        pontas(e.inicio, e.fim);
        seguir();
    }

    /** Refaz as ligações lidas do arquivo. Se o alvo não existe mais, a ponta fica solta onde estava. */
    void ligar(Map<String, Alvo> alvos) {
        noInicio = ligacao(ligaInicio, alvos);
        noFim = ligacao(ligaFim, alvos);
        ligaInicio = ligaFim = "";
    }

    void lerLigacoes(String inicio, String fim) {
        ligaInicio = inicio;
        ligaFim = fim;
    }

    private static Ancora ligacao(String s, Map<String, Alvo> alvos) {
        String[] p = s.split(" ", 3);
        Alvo alvo = p.length == 3 ? alvos.get(p[2]) : null;
        if (alvo == null) return null;
        try {
            double u = Double.parseDouble(p[0]), v = Double.parseDouble(p[1]);
            if (!Double.isFinite(u) || !Double.isFinite(v)) return null;
            return new Ancora(alvo, Math.clamp(u, 0, 1), Math.clamp(v, 0, 1));
        } catch (NumberFormatException e) {
            return null;
        }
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
    public Bounds caixa() {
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
                "<path data-seta=\"%.2f,%.2f %.2f,%.2f\"%s%s stroke-width=\"%s\" d=\"%s\"/>",
                x0 + dx, y0 + dy, x1 + dx, y1 + dy, atributo("inicio", noInicio), atributo("fim", noFim),
                pincel.get().grossura(), d);
    }

    private static String atributo(String nome, Ancora a) {
        if (a == null || !a.vale()) return "";
        return String.format(Locale.ROOT, " data-%s=\"%.4f %.4f %s\"", nome, a.u(), a.v(),
                Desenho.escapar(a.alvo().chave()));
    }

    @Override
    String apagada() {
        return "Seta apagada";
    }
}
