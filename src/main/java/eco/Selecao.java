package eco;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableDoubleValue;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.shape.Rectangle;

/** Vários cartões e desenhos selecionados juntos: o contorno de cada um e o laço que os pega. */
final class Selecao extends Group {

    private static final double FOLGA = 4;

    private final class Marca extends Rectangle {
        final Alvo alvo;
        final ChangeListener<Object> mudou = (o, antes, agora) -> posicionar();

        Marca(Alvo alvo) {
            this.alvo = alvo;
            getStyleClass().add("marca");
            setFill(null);
            alvo.boundsInParentProperty().addListener(mudou);
            zoom.addListener(mudou);
            posicionar();
        }

        void posicionar() {
            double px = 1 / zoom.get(), folga = alvo.folga() + FOLGA * px;
            Bounds c = alvo.caixa();
            setX(c.getMinX() - folga);
            setY(c.getMinY() - folga);
            setWidth(c.getWidth() + 2 * folga);
            setHeight(c.getHeight() + 2 * folga);
            setArcWidth(16 * px);
            setArcHeight(16 * px);
            setStrokeWidth(2 * px);
        }

        void soltar() {
            alvo.boundsInParentProperty().removeListener(mudou);
            zoom.removeListener(mudou);
        }
    }

    private final ObservableDoubleValue zoom;
    private final Map<Alvo, Marca> marcas = new LinkedHashMap<>();
    private final Rectangle laco = new Rectangle();
    private Point2D canto;

    Selecao(ObservableDoubleValue zoom) {
        this.zoom = zoom;
        setMouseTransparent(true);
        laco.getStyleClass().add("laco");
        laco.setVisible(false);
        getChildren().add(laco);
    }

    /** Passa a ser exatamente estes. */
    void marcar(Collection<Alvo> novos) {
        var quais = new LinkedHashSet<>(novos);
        for (Alvo a : List.copyOf(marcas.keySet())) if (!quais.contains(a)) tirar(a);
        for (Alvo a : quais) {
            if (marcas.containsKey(a)) continue;
            var m = new Marca(a);
            marcas.put(a, m);
            getChildren().add(m);
        }
    }

    void tirar(Alvo a) {
        Marca m = marcas.remove(a);
        if (m == null) return;
        m.soltar();
        getChildren().remove(m);
    }

    void limpar() {
        marcar(List.of());
    }

    boolean tem(Alvo a) {
        return marcas.containsKey(a);
    }

    boolean vazia() {
        return marcas.isEmpty();
    }

    List<Alvo> itens() {
        return List.copyOf(marcas.keySet());
    }

    void comecarLaco(Point2D p) {
        canto = p;
        puxarLaco(p);
        laco.setVisible(true);
    }

    void puxarLaco(Point2D p) {
        laco.setX(Math.min(canto.getX(), p.getX()));
        laco.setY(Math.min(canto.getY(), p.getY()));
        laco.setWidth(Math.abs(p.getX() - canto.getX()));
        laco.setHeight(Math.abs(p.getY() - canto.getY()));
        laco.setStrokeWidth(1 / zoom.get());
    }

    void soltarLaco() {
        laco.setVisible(false);
    }

    /** O laço pega o que ele toca, menos o que está em volta dele: um retângulo grande é só a moldura do resto. */
    boolean pegou(Alvo a) {
        var l = new BoundingBox(laco.getX(), laco.getY(), laco.getWidth(), laco.getHeight());
        return a.caixa().intersects(l) && !a.caixa().contains(l);
    }
}
