package eco;

import javafx.geometry.Bounds;
import javafx.geometry.Point2D;

/** Onde uma ponta de seta está grudada: u e v vão de 0 a 1 na largura e na altura do alvo. */
record Ancora(Alvo alvo, double u, double v) {

    static Ancora em(Alvo alvo, Point2D p) {
        alvo.chave(); // dá nome à forma já: ao salvar, ela pode ser escrita antes da seta
        Bounds c = alvo.caixa();
        return new Ancora(alvo, fracao(p.getX() - c.getMinX(), c.getWidth()),
                fracao(p.getY() - c.getMinY(), c.getHeight()));
    }

    private static double fracao(double parte, double todo) {
        return todo < 1e-6 ? 0.5 : Math.clamp(parte / todo, 0, 1);
    }

    Point2D ponto() {
        Bounds c = alvo.caixa();
        return new Point2D(c.getMinX() + u * c.getWidth(), c.getMinY() + v * c.getHeight());
    }

    /** Um alvo apagado não puxa a seta, mas a âncora fica: se ele voltar, ela volta a valer. */
    boolean vale() {
        return alvo.getParent() != null;
    }
}
