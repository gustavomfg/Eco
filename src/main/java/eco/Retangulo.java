package eco;

import java.util.Locale;

import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.scene.shape.Rectangle;

final class Retangulo extends Forma {

    private static final double CANTO = 8;

    private final double inicioX, inicioY;
    private final Rectangle linha = new Rectangle();

    Retangulo(double x, double y) {
        inicioX = x;
        inicioY = y;
        var alvo = new Rectangle();
        alvo.xProperty().bind(linha.xProperty());
        alvo.yProperty().bind(linha.yProperty());
        alvo.widthProperty().bind(linha.widthProperty());
        alvo.heightProperty().bind(linha.heightProperty());
        linha.setArcWidth(2 * CANTO);
        linha.setArcHeight(2 * CANTO);
        contorno(alvo, linha);
        puxar(x, y);
    }

    /** Vale para qualquer lado: o canto oposto fica onde o arrasto começou. */
    @Override
    void puxar(double x, double y) {
        linha.setX(Math.min(x, inicioX));
        linha.setY(Math.min(y, inicioY));
        linha.setWidth(Math.abs(x - inicioX));
        linha.setHeight(Math.abs(y - inicioY));
    }

    @Override
    public Bounds caixa() {
        return new BoundingBox(linha.getX() + getLayoutX(), linha.getY() + getLayoutY(),
                linha.getWidth(), linha.getHeight());
    }

    @Override
    public Ajuste ajuste() {
        return c -> {
            linha.setX(c.getMinX() - getLayoutX());
            linha.setY(c.getMinY() - getLayoutY());
            linha.setWidth(c.getWidth());
            linha.setHeight(c.getHeight());
        };
    }

    @Override
    double tamanho() {
        return Math.hypot(linha.getWidth(), linha.getHeight());
    }

    @Override
    String svg() {
        return String.format(Locale.ROOT, "<rect x=\"%.2f\" y=\"%.2f\" width=\"%.2f\" height=\"%.2f\" rx=\"%.0f\" stroke-width=\"%s\"/>",
                linha.getX() + getLayoutX(), linha.getY() + getLayoutY(), linha.getWidth(), linha.getHeight(), CANTO,
                pincel.get().grossura());
    }

    @Override
    String apagada() {
        return "Retângulo apagado";
    }
}
