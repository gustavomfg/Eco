package eco;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableDoubleValue;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

/** A moldura do cartão ou desenho selecionado: puxar um canto ou um lado redimensiona. */
final class Moldura extends Group {

    /** Medidas em pixels da tela, iguais em qualquer zoom. */
    private static final double ALCA = 9, FAIXA = 8, FOLGA = 6, MINIMO = 6;

    /** Um canto (dx e dy) ou um lado (só um deles): -1 é esquerda ou cima, 1 é direita ou baixo. */
    private final class Alca extends Rectangle {
        final int dx, dy;

        Alca(int dx, int dy, Cursor cursor) {
            this.dx = dx;
            this.dy = dy;
            setCursor(cursor);
            if (canto()) getStyleClass().add("alca");
            else setFill(Color.TRANSPARENT);
            setOnMousePressed(this::pegar);
            setOnMouseDragged(this::puxar);
            setOnMouseReleased(this::soltar);
        }

        boolean canto() {
            return dx != 0 && dy != 0;
        }

        private void pegar(MouseEvent e) {
            e.consume();
            if (e.getButton() != MouseButton.PRIMARY) return;
            ajuste = forma.ajuste();
            original = forma.caixa();
            pega = getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
        }

        private void puxar(MouseEvent e) {
            e.consume();
            if (ajuste == null) return;
            var ate = getParent().sceneToLocal(e.getSceneX(), e.getSceneY());
            boolean igual = ajuste.proporcional() || canto() && e.isShiftDown();
            ajuste.caber(nova(ate.subtract(pega), igual));
        }

        private void soltar(MouseEvent e) {
            e.consume();
            if (ajuste == null || e.getButton() != MouseButton.PRIMARY) return;
            Ajuste feito = ajuste;
            Bounds antes = original;
            ajuste = null;
            if (!forma.caixa().equals(antes)) aoRedimensionar.accept(forma, () -> feito.caber(antes));
        }

        /** A caixa com este canto ou lado deslocado; o oposto fica parado. */
        private Bounds nova(Point2D d, boolean igual) {
            double w0 = original.getWidth(), h0 = original.getHeight();
            double minimoW = Math.max(MINIMO / zoom.get(), ajuste.larguraMinima());
            double minimoH = Math.max(MINIMO / zoom.get(), ajuste.alturaMinima());
            // Um traço reto não tem o que esticar na direção em que é fino.
            double w = dx == 0 || w0 < 1 ? w0 : Math.max(Math.min(w0, minimoW), w0 + dx * d.getX());
            double h = dy == 0 || h0 < 1 ? h0 : Math.max(Math.min(h0, minimoH), h0 + dy * d.getY());
            if (igual) {
                double escala = Math.max(w0 < 1 ? 0 : w / w0, h0 < 1 ? 0 : h / h0);
                escala = ajuste.limitar(escala);
                w = w0 * escala;
                h = h0 * escala;
            }
            return new BoundingBox(dx < 0 ? original.getMaxX() - w : original.getMinX(),
                    dy < 0 ? original.getMaxY() - h : original.getMinY(), w, h);
        }
    }

    private final ObservableDoubleValue zoom;
    private final BiConsumer<Alvo, Runnable> aoRedimensionar;
    private final Rectangle borda = new Rectangle();
    private final List<Alca> alcas = new ArrayList<>();
    private final ChangeListener<Bounds> mudou = (o, antes, agora) -> posicionar();

    private Alvo forma;
    private Ajuste ajuste;
    private Bounds original;
    private Point2D pega;

    /** aoRedimensionar recebe a forma e como desfazer. */
    Moldura(ObservableDoubleValue zoom, BiConsumer<Alvo, Runnable> aoRedimensionar) {
        this.zoom = zoom;
        this.aoRedimensionar = aoRedimensionar;
        borda.getStyleClass().add("moldura");
        borda.setFill(null);
        borda.setMouseTransparent(true);
        // Os lados primeiro: onde se cruzam, o canto fica por cima.
        alcas.add(new Alca(0, -1, Cursor.N_RESIZE));
        alcas.add(new Alca(0, 1, Cursor.S_RESIZE));
        alcas.add(new Alca(-1, 0, Cursor.W_RESIZE));
        alcas.add(new Alca(1, 0, Cursor.E_RESIZE));
        alcas.add(new Alca(-1, -1, Cursor.NW_RESIZE));
        alcas.add(new Alca(1, -1, Cursor.NE_RESIZE));
        alcas.add(new Alca(-1, 1, Cursor.SW_RESIZE));
        alcas.add(new Alca(1, 1, Cursor.SE_RESIZE));
        getChildren().add(borda);
        getChildren().addAll(alcas);
        setVisible(false);
        zoom.addListener(o -> posicionar());
    }

    /** Envolve esta forma. Some com null ou com uma forma que não se redimensiona. */
    void envolver(Alvo nova) {
        if (forma != null) forma.boundsInParentProperty().removeListener(mudou);
        ajuste = null;
        Ajuste possivel = nova == null ? null : nova.ajuste();
        forma = possivel == null ? null : nova;
        setVisible(forma != null);
        if (forma == null) return;
        for (Alca a : alcas) a.setVisible(a.canto() || !possivel.proporcional());
        forma.boundsInParentProperty().addListener(mudou);
        posicionar();
    }

    private void posicionar() {
        if (forma == null) return;
        double px = 1 / zoom.get(), folga = forma.folga() + FOLGA * px;
        Bounds c = forma.caixa();
        double x0 = c.getMinX() - folga, y0 = c.getMinY() - folga;
        double x1 = c.getMaxX() + folga, y1 = c.getMaxY() + folga;
        borda.setX(x0);
        borda.setY(y0);
        borda.setWidth(x1 - x0);
        borda.setHeight(y1 - y0);
        borda.setStrokeWidth(px);
        for (Alca a : alcas) {
            double w = a.dx == 0 ? x1 - x0 : (a.canto() ? ALCA : FAIXA) * px;
            double h = a.dy == 0 ? y1 - y0 : (a.canto() ? ALCA : FAIXA) * px;
            a.setWidth(w);
            a.setHeight(h);
            a.setX((a.dx < 0 ? x0 : a.dx > 0 ? x1 : (x0 + x1) / 2) - w / 2);
            a.setY((a.dy < 0 ? y0 : a.dy > 0 ? y1 : (y0 + y1) / 2) - h / 2);
            a.setStrokeWidth(a.canto() ? 1.2 * px : 0);
            a.setArcWidth(4 * px);
            a.setArcHeight(4 * px);
        }
    }
}
