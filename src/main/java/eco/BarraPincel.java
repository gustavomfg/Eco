package eco;

import java.util.ArrayList;
import java.util.List;

import javafx.beans.InvalidationListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.shape.Line;
import javafx.scene.shape.SVGPath;

/**
 * Espessura e ponta. Aparece ao desenhar, valendo para o próximo risco, e com um desenho
 * selecionado, valendo também para ele.
 */
final class BarraPincel extends HBox {

    private record Espessura(String nome, double valor) {}

    private static final List<Espessura> ESPESSURAS = List.of(new Espessura("Fina", 1.5),
            new Espessura("Média", 2.5), new Espessura("Grossa", 5), new Espessura("Muito grossa", 10));

    private final Preferencias preferencias;
    private final List<ToggleButton> espessuras = new ArrayList<>();
    private final List<ToggleButton> pontas = new ArrayList<>();
    private final Separator divisa = new Separator(javafx.geometry.Orientation.VERTICAL);
    private final InvalidationListener mudou = o -> atualizar();

    private Quadro quadro;
    private Forma escolhida;
    private Pincel pincel;

    BarraPincel(Preferencias preferencias) {
        this.preferencias = preferencias;
        double grossura;
        try {
            grossura = Double.parseDouble(preferencias.ler("espessura", ""));
        } catch (NumberFormatException e) {
            grossura = Pincel.PADRAO.grossura();
        }
        pincel = new Pincel(grossura, Pincel.Ponta.de(preferencias.ler("ponta", "")));

        getStyleClass().addAll("ferramentas", "barra-pincel");
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        for (Espessura e : ESPESSURAS) {
            var linha = new Line(0, 0, 14, 0);
            linha.setStrokeWidth(e.valor);
            espessuras.add(botao(e.nome, linha, e.valor, () -> escolher(new Pincel(e.valor, mostrado().ponta()))));
        }
        for (Pincel.Ponta p : Pincel.Ponta.values()) {
            var icone = new SVGPath();
            icone.setContent(switch (p) {
                case REDONDA -> "M2 11 C5 1 8 16 14 4";
                case CALIGRAFICA -> "M1 12 C5 2 8 13 12 2 L15 4 C10 17 7 6 3 14 Z";
                case MARCA_TEXTO -> "M3 8 H13";
            });
            icone.getStyleClass().add("ponta-" + p.name().toLowerCase().replace('_', '-'));
            pontas.add(botao(p.nome, icone, p, () -> escolher(new Pincel(mostrado().grossura(), p))));
        }
        getChildren().addAll(espessuras);
        getChildren().add(divisa);
        getChildren().addAll(pontas);
        for (Node n : getChildren()) n.managedProperty().bind(n.visibleProperty());
    }

    private static ToggleButton botao(String nome, Node icone, Object valor, Runnable acao) {
        var b = new ToggleButton(null, icone);
        b.setTooltip(new Tooltip(nome));
        b.setFocusTraversable(false); // o clique não pode tirar a seleção do desenho
        b.setUserData(valor);
        b.setOnAction(e -> acao.run());
        return b;
    }

    /** Passa a valer para este quadro. */
    void usar(Quadro novo) {
        if (quadro != null) quadro.ferramenta.removeListener(mudou);
        quadro = novo;
        quadro.pincel = pincel;
        quadro.ferramenta.addListener(mudou);
        atualizar();
    }

    /** O desenho selecionado é o que tem o foco. */
    void acompanhar(Scene cena) {
        cena.focusOwnerProperty().addListener((o, antes, agora) -> {
            if (escolhida != null) escolhida.pincel.removeListener(mudou);
            escolhida = agora instanceof Forma f && !(f instanceof Texto) ? f : null;
            if (escolhida != null) escolhida.pincel.addListener(mudou);
            atualizar();
        });
    }

    private Pincel mostrado() {
        return escolhida != null ? escolhida.pincel.get() : pincel;
    }

    private void escolher(Pincel novo) {
        // A ponta de um retângulo não quer dizer nada: a do lápis fica como estava.
        boolean temPonta = escolhida == null || escolhida instanceof Traco;
        pincel = new Pincel(novo.grossura(), temPonta ? novo.ponta() : pincel.ponta());
        quadro.pincel = pincel;
        preferencias.guardar("espessura", String.valueOf(pincel.grossura()));
        preferencias.guardar("ponta", pincel.ponta().name());
        if (escolhida != null) quadro.pintar(escolhida, novo);
        atualizar();
    }

    private void atualizar() {
        Ferramenta f = quadro.ferramenta.get();
        boolean desenhando = f == Ferramenta.LAPIS || f == Ferramenta.RETANGULO || f == Ferramenta.SETA;
        setVisible(desenhando || escolhida != null);
        boolean comPonta = escolhida != null ? escolhida instanceof Traco : f == Ferramenta.LAPIS;
        divisa.setVisible(comPonta);
        for (var b : pontas) {
            b.setVisible(comPonta);
            b.setSelected(b.getUserData() == mostrado().ponta());
        }
        for (var b : espessuras) b.setSelected(b.getUserData().equals(mostrado().grossura()));
    }
}
