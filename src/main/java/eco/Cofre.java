package eco;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * As chaves de IA e o link do Discord, no cofre de senhas do sistema (o do GNOME, do KDE…), pelo programa secret-tool.
 * O Eco nunca grava um segredo em arquivo.
 */
final class Cofre {

    private Cofre() {}

    /** A chave deste provedor: a do cofre, ou a da variável de ambiente, ou null se não há. */
    static String ler(Provedor p) {
        try {
            String s = ler(p.id());
            if (s != null) return s;
        } catch (Falha e) {
            // Sem cofre, ainda pode haver a variável.
        }
        String v = System.getenv(p.variavel());
        return v == null || v.isBlank() ? null : v.strip();
    }

    static void guardar(Provedor p, String chave) throws Falha {
        try {
            guardar(p.id(), "Eco: chave do " + p.nome(), chave);
        } catch (Falha e) {
            throw new Falha(e.getMessage() + "\n\nSe preferir, defina a variável de ambiente " + p.variavel()
                    + " antes de abrir o Eco.");
        }
    }

    /** O que está guardado com este nome, ou null se não há nada. */
    static String ler(String id) throws Falha {
        try {
            var s = Programa.rodar(null, List.of("secret-tool", "lookup", "programa", "eco", "chave", id), Map.of(), "");
            return s.certo() && !s.texto().isBlank() ? s.texto().strip() : null;
        } catch (IOException e) {
            throw semPrograma();
        }
    }

    static void guardar(String id, String rotulo, String segredo) throws Falha {
        try {
            // O segredo vai pela entrada do programa: na linha de comando, outros programas o veriam.
            var s = Programa.rodar(null, List.of("secret-tool", "store", "--label=" + rotulo,
                    "programa", "eco", "chave", id), Map.of(), segredo);
            if (!s.certo()) throw new Falha("O cofre de senhas do sistema não guardou. Ele está aberto?");
        } catch (IOException e) {
            throw semPrograma();
        }
    }

    static void apagar(String id) throws Falha {
        try {
            Programa.rodar(null, List.of("secret-tool", "clear", "programa", "eco", "chave", id), Map.of(), "");
        } catch (IOException e) {
            throw semPrograma();
        }
        if (ler(id) != null) throw new Falha("O cofre de senhas do sistema não apagou. Ele está aberto?");
    }

    private static Falha semPrograma() {
        return new Falha("Falta o programa secret-tool, que fala com o cofre de senhas do sistema. "
                + "Ele costuma vir no pacote libsecret.");
    }
}
