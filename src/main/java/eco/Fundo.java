package eco;

import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;

/** O desenho atrás dos cartões. Acompanha a câmera, então dá noção de movimento e zoom. */
final class Fundo extends Canvas {

    enum Tipo {
        LISO("Liso"), PONTOS("Pontos"), GRADE("Grade");

        final String rotulo;

        Tipo(String rotulo) {
            this.rotulo = rotulo;
        }

        static Tipo de(String nome) {
            for (Tipo t : values()) if (t.name().equals(nome)) return t;
            return PONTOS;
        }
    }

    private static final double PASSO = 24;

    Tipo tipo = Tipo.PONTOS;

    Fundo() {
        setManaged(false);
        setMouseTransparent(true);
    }

    void desenhar(double camX, double camY, double zoom, Color cor) {
        var g = getGraphicsContext2D();
        double w = getWidth(), h = getHeight();
        g.clearRect(0, 0, w, h);
        if (tipo == Tipo.LISO) return;

        double passo = PASSO * zoom;
        while (passo < 14) passo *= 4; // de longe, menos marcas em vez de um borrão
        double x0 = camX - Math.floor(camX / passo) * passo;
        double y0 = camY - Math.floor(camY / passo) * passo;
        boolean claro = cor.getBrightness() > 0.5;

        if (tipo == Tipo.PONTOS) {
            g.setFill(claro ? Color.gray(0, 0.17) : Color.gray(1, 0.17));
            double r = Math.clamp(zoom, 0.8, 2);
            for (double x = x0; x < w; x += passo) {
                for (double y = y0; y < h; y += passo) g.fillOval(x - r, y - r, 2 * r, 2 * r);
            }
        } else {
            g.setStroke(claro ? Color.gray(0, 0.07) : Color.gray(1, 0.07));
            g.setLineWidth(1);
            for (double x = x0; x < w; x += passo) g.strokeLine(Math.floor(x) + 0.5, 0, Math.floor(x) + 0.5, h);
            for (double y = y0; y < h; y += passo) g.strokeLine(0, Math.floor(y) + 0.5, w, Math.floor(y) + 0.5);
        }
    }
}
