package eco;

import java.util.EnumMap;
import java.util.Map;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;

/** As teclas de cada ação, que a pessoa pode trocar. Só o que ela trocou fica nas preferências. */
final class Atalhos {

    enum Acao {
        SELECIONAR(Ferramenta.SELECIONAR, "V"),
        LAPIS(Ferramenta.LAPIS, "P"),
        RETANGULO(Ferramenta.RETANGULO, "R"),
        SETA(Ferramenta.SETA, "A"),
        TEXTO(Ferramenta.TEXTO, "T"),
        INICIO("Voltar ao início do quadro", true, "0"),
        NOVO("Novo quadro", false, "Shortcut+N"),
        RENOMEAR("Renomear quadro", false, "F2"),
        ABRIR("Abrir outra pasta", false, "Shortcut+O"),
        SALVAR("Salvar", false, "Shortcut+S"),
        IMAGEM("Exportar imagem", false, "Shortcut+Shift+E"),
        LEIAME("Exportar README", false, "Shortcut+Shift+R"),
        PERGUNTAR("Perguntar à IA", false, "Shortcut+K"),
        ENVIAR("Enviar para o GitHub", false, ""),
        PUXAR("Puxar do GitHub", false, ""),
        DISCORD("Compartilhar no Discord", false, "");

        final String nome;
        /** Null se não é uma ferramenta. */
        final Ferramenta ferramenta;
        /** É uma tecla sozinha, que só vale fora dos textos. As outras valem sempre, por isso precisam de Ctrl ou Alt. */
        final boolean sozinha;
        private final String padrao;

        Acao(Ferramenta f, String padrao) {
            this.nome = f.nome;
            this.ferramenta = f;
            this.sozinha = true;
            this.padrao = padrao;
        }

        Acao(String nome, boolean sozinha, String padrao) {
            this.nome = nome;
            this.ferramenta = null;
            this.sozinha = sozinha;
            this.padrao = padrao;
        }

        private String chave() {
            return "atalho." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final String NAO_SERVE = "Use uma letra, um número ou de F1 a F12";

    private final Preferencias preferencias;
    private final Map<Acao, KeyCodeCombination> teclas = new EnumMap<>(Acao.class);

    Atalhos(Preferencias preferencias) {
        this.preferencias = preferencias;
        // Primeiro os escolhidos: um padrão que alguém tomou fica sem tecla. O arquivo pode ter sido mexido à mão.
        for (Acao a : Acao.values()) {
            String s = preferencias.ler(a.chave(), null);
            KeyCodeCombination c = s == null ? null : ler(s);
            if (c != null && problema(a, c) == null) teclas.put(a, c);
        }
        for (Acao a : Acao.values()) {
            String s = preferencias.ler(a.chave(), null);
            KeyCodeCombination c = teclas.containsKey(a) || "".equals(s) ? null : ler(a.padrao);
            if (c != null && dono(c) == null) teclas.put(a, c);
        }
    }

    private static KeyCodeCombination ler(String s) {
        try {
            return !s.isEmpty() && KeyCombination.valueOf(s.replace("Ctrl+", "Shortcut+"))
                    instanceof KeyCodeCombination c ? c : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Null se a ação está sem atalho. */
    KeyCombination de(Acao a) {
        return teclas.get(a);
    }

    /** Como mostrar, por exemplo "Ctrl+N", ou "" se não há. */
    String escrito(Acao a) {
        return teclas.containsKey(a) ? escrever(teclas.get(a)) : "";
    }

    private static String escrever(KeyCodeCombination c) {
        return c.getName().replace("Shift+Shortcut+", "Shortcut+Shift+").replace("Shortcut", "Ctrl");
    }

    /** A ação de tecla sozinha que esta tecla aciona, ou null. */
    Acao sozinha(KeyEvent e) {
        if (e.isShortcutDown() || e.isAltDown() || e.isMetaDown()) return null;
        for (Acao a : Acao.values()) {
            if (!a.sozinha || !teclas.containsKey(a)) continue;
            KeyCode c = teclas.get(a).getCode();
            if (c == e.getCode() || c.isDigitKey() && e.getCode().isKeypadKey()
                    && e.getCode().name().equals(c.name().replace("DIGIT", "NUMPAD"))) return a;
        }
        return null;
    }

    /** Troca as teclas da ação pelas deste evento. Devolve o que impede, ou null se trocou. */
    String trocar(Acao a, KeyEvent e) {
        if (e.isMetaDown()) return "A tecla Super é do sistema. Use Ctrl, Alt ou Shift";
        if (e.getCode() == KeyCode.UNDEFINED) return NAO_SERVE; // acentos e outras que o JavaFX não conhece
        var c = new KeyCodeCombination(e.getCode(), estado(e.isShiftDown()), KeyCombination.ModifierValue.UP,
                estado(e.isAltDown()), KeyCombination.ModifierValue.UP, estado(e.isShortcutDown()));
        String problema = problema(a, c);
        if (problema != null) return problema;
        teclas.put(a, c);
        guardar(a);
        return null;
    }

    private static KeyCombination.ModifierValue estado(boolean apertada) {
        return apertada ? KeyCombination.ModifierValue.DOWN : KeyCombination.ModifierValue.UP;
    }

    void tirar(Acao a) {
        teclas.remove(a);
        guardar(a);
    }

    void restaurar() {
        teclas.clear();
        for (Acao a : Acao.values()) {
            var c = ler(a.padrao);
            if (c != null) teclas.put(a, c);
            preferencias.esquecer(a.chave());
        }
    }

    private void guardar(Acao a) {
        String nome = teclas.containsKey(a) ? teclas.get(a).getName() : "";
        if (nome.equals(ler(a.padrao) == null ? "" : ler(a.padrao).getName())) preferencias.esquecer(a.chave());
        else preferencias.guardar(a.chave(), nome);
    }

    private Acao dono(KeyCodeCombination c) {
        for (var t : teclas.entrySet()) if (t.getValue().equals(c)) return t.getKey();
        return null;
    }

    /** O que impede esta ação de usar estas teclas, ou null. */
    private String problema(Acao a, KeyCodeCombination c) {
        KeyCode k = c.getCode();
        boolean funcao = k.isFunctionKey() && k.compareTo(KeyCode.F12) <= 0;
        boolean digito = k.isDigitKey() && !k.isKeypadKey();
        if (!k.isLetterKey() && !digito && !funcao) return NAO_SERVE;
        boolean ctrl = c.getShortcut() == KeyCombination.ModifierValue.DOWN;
        boolean alt = c.getAlt() == KeyCombination.ModifierValue.DOWN;
        boolean shift = c.getShift() == KeyCombination.ModifierValue.DOWN;
        if (a.sozinha && (ctrl || alt || shift)) return "Aqui vale uma tecla só, sem Ctrl, Alt ou Shift";
        if (!a.sozinha && !ctrl && !alt && !funcao) return "Junte Ctrl ou Alt: sozinha, a tecla atrapalharia a escrita";
        if (ctrl && !alt && digito && k != KeyCode.DIGIT0) return escrever(c) + " é dos quadros";
        if (ctrl && !alt && "ACVXYZ".contains(k.getName())) return escrever(c) + " é de copiar, colar e desfazer";
        Acao dono = dono(c);
        return dono == null || dono == a ? null : escrever(c) + " já é de “" + dono.nome + "”";
    }
}
