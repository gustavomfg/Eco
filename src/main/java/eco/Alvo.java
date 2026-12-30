package eco;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Parent;

/** Algo que está no quadro, um cartão ou uma forma: a seta gruda nele e a moldura o redimensiona. */
interface Alvo {

    /** Espaço entre a ponta da seta e a borda do alvo. */
    double RESPIRO = 6;

    /** O retângulo que o alvo ocupa no quadro. */
    Bounds caixa();

    /** Como o arquivo do desenho se refere a ele. */
    String chave();

    /** Todo Node já tem: null quer dizer que saiu do quadro. */
    Parent getParent();

    /** Todo Node já tem: avisa quando muda de lugar ou de tamanho. */
    ReadOnlyObjectProperty<Bounds> boundsInParentProperty();

    /** Começa a redimensionar, ou devolve null se o tamanho não muda assim. */
    default Ajuste ajuste() {
        return null;
    }

    /** Quanto a linha do alvo passa da caixa. */
    default double folga() {
        return 0;
    }

    /** Uma seta que venha de fora, solta em p, estaria apontando para ele? */
    default boolean pega(Point2D p, Point2D deFora, double tolerancia) {
        Bounds c = caixa();
        boolean perto = p.getX() >= c.getMinX() - tolerancia && p.getX() <= c.getMaxX() + tolerancia
                && p.getY() >= c.getMinY() - tolerancia && p.getY() <= c.getMaxY() + tolerancia;
        // Com as duas pontas dentro, a seta é parte do conteúdo, e não um apontar para a caixa.
        return perto && !c.contains(deFora);
    }

    /** Entre vários alvos no mesmo lugar, ganha o menor. */
    default double area() {
        return caixa().getWidth() * caixa().getHeight();
    }

    /** Onde a seta para, vindo de um ponto e mirando em outro, dentro do alvo. */
    default Point2D encostar(Point2D mira, Point2D de) {
        Bounds c = caixa();
        double m = folga() + RESPIRO;
        double entra = 0, sai = 1;
        double[] inicio = {de.getX(), de.getY()}, passo = {mira.getX() - de.getX(), mira.getY() - de.getY()};
        double[] menor = {c.getMinX() - m, c.getMinY() - m}, maior = {c.getMaxX() + m, c.getMaxY() + m};
        for (int i = 0; i < 2; i++) {
            if (Math.abs(passo[i]) < 1e-9) {
                if (inicio[i] < menor[i] || inicio[i] > maior[i]) return mira;
                continue;
            }
            double a = (menor[i] - inicio[i]) / passo[i], b = (maior[i] - inicio[i]) / passo[i];
            entra = Math.max(entra, Math.min(a, b));
            sai = Math.min(sai, Math.max(a, b));
        }
        // Se já começa dentro, não há borda a atravessar.
        return entra <= 0 || entra > sai ? mira : de.interpolate(mira, entra);
    }
}
