package eco;

import javafx.scene.input.KeyCode;

enum Ferramenta {
    SELECIONAR("Selecionar", KeyCode.V, "M2 1 L2 14 L5.5 10.8 L8 16 L10.2 15 L7.8 9.9 L12.5 9.6 Z"),
    LAPIS("Lápis", KeyCode.P, "M1 15 L2 11 L11.5 1.5 L14.5 4.5 L5 14 Z M9.5 3.5 L12.5 6.5");

    final String nome;
    final KeyCode tecla;
    final String icone;

    Ferramenta(String nome, KeyCode tecla, String icone) {
        this.nome = nome;
        this.tecla = tecla;
        this.icone = icone;
    }
}
