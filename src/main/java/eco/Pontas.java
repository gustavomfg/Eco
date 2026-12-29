package eco;

import java.util.function.BiConsumer;

import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableDoubleValue;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Circle;

/** As duas bolinhas da seta selecionada: arrastar uma muda aquela ponta, e a outra fica parada. */
final class Pontas extends Group {

    /** Medidas em pixels da tela, iguais em qualquer zoom. */
    private static final double RAIO = 5.5, MINIMO = 5;
    /** Com Shift, a seta trava de 15 em 15 graus. */
    private static final double PASSO = Math.toRadians(15);

    private final class Bolinha extends Circle {
        final boolean fim;

        Bolinha(boolean fim) {
            this.fim = fim;
            getStyleClass().add("alca");
            setCursor(Cursor.HAND);
            setOnMousePressed(this::pegar);
            setOnMouseDragged(this::puxar);
            setOnMouseReleased(this::soltar);
        }

        private void pegar(MouseEvent e) {
            e.consume();
            if (e.getButton() != MouseButton.PRIMARY) return;
            antes = seta.ponta(fim);
            // A bolinha não pula para o cursor quando é pega pela beirada.
            pega = getParent().sceneToLocal(e.getSceneX(), e.getSceneY()).subtract(antes);
        }

        private void puxar(MouseEvent e) {
            e.consume();
            if (antes == null) return;
            Point2D ate = getParent().sceneToLocal(e.getSceneX(), e.getSceneY()).subtract(pega);
            seta.levar(fim, e.isShiftDown() ? travar(seta.ponta(!fim), ate) : ate);
        }

        private void soltar(MouseEvent e) {
            e.consume();
            if (antes == null || e.getButton() != MouseButton.PRIMARY) return;
            Seta mexida = seta;
            Point2D volta = antes;
            antes = null;
            if (mexida.ponta(fim).equals(volta)) return;
            if (mexida.tamanho() * zoom.get() < MINIMO) {
                mexida.levar(fim, volta); // uma ponta em cima da outra faria a seta sumir
                return;
            }
            aoMudar.accept(mexida, () -> mexida.levar(fim, volta));
        }
    }

    private final ObservableDoubleValue zoom;
    private final BiConsumer<Forma, Runnable> aoMudar;
    private final Bolinha inicio = new Bolinha(false), fim = new Bolinha(true);
    private final ChangeListener<Bounds> mudou = (o, a, b) -> posicionar();

    private Seta seta;
    private Point2D antes, pega;

    /** aoMudar recebe a seta e como desfazer. */
    Pontas(ObservableDoubleValue zoom, BiConsumer<Forma, Runnable> aoMudar) {
        this.zoom = zoom;
        this.aoMudar = aoMudar;
        getChildren().addAll(inicio, fim);
        setVisible(false);
        zoom.addListener(o -> posicionar());
    }

    /** Mostra as pontas desta seta. Some com null. */
    void mostrar(Seta nova) {
        if (seta != null) seta.boundsInParentProperty().removeListener(mudou);
        antes = null;
        seta = nova;
        setVisible(seta != null);
        if (seta == null) return;
        seta.boundsInParentProperty().addListener(mudou);
        posicionar();
    }

    private void posicionar() {
        if (seta == null) return;
        for (Bolinha b : new Bolinha[] {inicio, fim}) {
            Point2D p = seta.ponta(b.fim);
            b.setCenterX(p.getX());
            b.setCenterY(p.getY());
            b.setRadius(RAIO / zoom.get());
            b.setStrokeWidth(1.2 / zoom.get());
        }
    }

    private static Point2D travar(Point2D fixa, Point2D ate) {
        Point2D d = ate.subtract(fixa);
        double angulo = Math.round(Math.atan2(d.getY(), d.getX()) / PASSO) * PASSO;
        return fixa.add(d.magnitude() * Math.cos(angulo), d.magnitude() * Math.sin(angulo));
    }
}
