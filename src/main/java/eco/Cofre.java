package eco;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * As chaves de IA, no cofre de senhas do sistema (o do GNOME, do KDE…), pelo programa secret-tool.
 * O Eco nunca grava uma chave em arquivo.
 */
final class Cofre {

    private Cofre() {}

    /** A chave deste provedor: a do cofre, ou a da variável de ambiente, ou null se não há. */
    static String ler(Provedor p) {
        try {
            var s = Programa.rodar(null, List.of("secret-tool", "lookup", "programa", "eco", "chave", p.id()), Map.of(), "");
            if (s.certo() && !s.texto().isBlank()) return s.texto().strip();
        } catch (IOException e) {
            // Sem cofre, ainda pode haver a variável.
        }
        String v = System.getenv(p.variavel());
        return v == null || v.isBlank() ? null : v.strip();
    }

    static void guardar(Provedor p, String chave) throws Falha {
        String saida = "\n\nSe preferir, defina a variável de ambiente " + p.variavel() + " antes de abrir o Eco.";
        try {
            // A chave vai pela entrada do programa: na linha de comando, outros programas a veriam.
            var s = Programa.rodar(null, List.of("secret-tool", "store", "--label=Eco: chave do " + p.nome(),
                    "programa", "eco", "chave", p.id()), Map.of(), chave);
            if (!s.certo()) throw new Falha("O cofre de senhas do sistema não guardou a chave. Ele está aberto?" + saida);
        } catch (IOException e) {
            throw new Falha("Falta o programa secret-tool, que fala com o cofre de senhas do sistema. "
                    + "Ele costuma vir no pacote libsecret." + saida);
        }
    }
}
