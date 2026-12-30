package eco;

/** Como riscar: a espessura vale para lápis, retângulo e seta; a ponta, só para o lápis. */
record Pincel(double grossura, Ponta ponta) {

    enum Ponta {
        REDONDA("Redonda"), CALIGRAFICA("Caligráfica"), MARCA_TEXTO("Marca-texto");

        final String nome;

        Ponta(String nome) {
            this.nome = nome;
        }

        /** O nome vem de arquivo, então pode ser qualquer coisa. */
        static Ponta de(String nome) {
            for (Ponta p : values()) if (p.name().equals(nome)) return p;
            return REDONDA;
        }
    }

    static final Pincel PADRAO = new Pincel(2.5, Ponta.REDONDA);

    Pincel {
        grossura = Double.isFinite(grossura) ? Math.clamp(grossura, 0.5, 60) : 2.5;
    }

    /** Quanto a linha ocupa de verdade: o marca-texto é bem mais largo. */
    double largura() {
        return ponta == Ponta.MARCA_TEXTO ? 6 + 4 * grossura : grossura;
    }
}
