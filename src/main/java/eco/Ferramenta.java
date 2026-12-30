package eco;

enum Ferramenta {
    SELECIONAR("Selecionar", "M2 1 L2 14 L5.5 10.8 L8 16 L10.2 15 L7.8 9.9 L12.5 9.6 Z"),
    LAPIS("Lápis", "M1 15 L2 11 L11.5 1.5 L14.5 4.5 L5 14 Z M9.5 3.5 L12.5 6.5"),
    RETANGULO("Retângulo", "M3.5 3 H12.5 Q14.5 3 14.5 5 V11 Q14.5 13 12.5 13 H3.5 Q1.5 13 1.5 11 V5 Q1.5 3 3.5 3 Z"),
    SETA("Seta", "M2 8 H14 M9.5 3.5 L14 8 L9.5 12.5"),
    TEXTO("Texto", "M3 4.5 V2.5 H13 V4.5 M8 2.5 V13.5 M6 13.5 H10");

    final String nome;
    final String icone;

    Ferramenta(String nome, String icone) {
        this.nome = nome;
        this.icone = icone;
    }
}
