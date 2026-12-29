package eco;

import javafx.geometry.Bounds;

/** Um redimensionamento em curso. Parte sempre da forma original, então ir e voltar não a deforma. */
interface Ajuste {

    /** Faz a forma ocupar esta caixa, no espaço do quadro. A caixa de antes devolve a forma exata. */
    void caber(Bounds caixa);

    /** O menor tamanho que ainda serve. */
    default double larguraMinima() {
        return 0;
    }

    default double alturaMinima() {
        return 0;
    }

    /** Só cresce por igual, como um texto. */
    default boolean proporcional() {
        return false;
    }

    /** A escala mais próxima da pedida que a forma aceita. */
    default double limitar(double escala) {
        return escala;
    }
}
