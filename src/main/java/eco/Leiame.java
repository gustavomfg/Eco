package eco;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

import javafx.geometry.Bounds;

/** O quadro como um README: o nome, a imagem e os textos na ordem em que se lê. */
final class Leiame {

    static final String ARQUIVO = "README.md", IMAGEM = "quadro.png";

    /** O começo de todo README feito aqui. É como o Eco sabe que pode substituí-lo e que ele não é um cartão. */
    static final String MARCA = "<!-- Feito pelo Eco";

    private static final Pattern CERCA = Pattern.compile(" {0,3}(`{3,}|~{3,})(.*)");
    private static final Pattern TITULO = Pattern.compile(" {0,3}#{1,5}([ \\t].*)?");

    /** Um texto e onde ele está no quadro. */
    record Trecho(Bounds onde, String texto, boolean cartao) {}

    private Leiame() {}

    static String montar(String nome, List<Trecho> trechos) {
        var s = new StringBuilder(MARCA + ". Exportar de novo substitui este arquivo. -->\n\n");
        String titulo = nome.replaceAll("([\\\\`*_\\[\\]<>#])", "\\\\$1");
        s.append("# ").append(titulo).append("\n\n![Imagem do quadro ").append(titulo).append("](")
                .append(IMAGEM).append(")\n");
        boolean depoisDeCartao = false;
        for (Trecho t : emOrdem(trechos, Trecho::onde)) {
            if (t.texto.isBlank()) continue;
            if (depoisDeCartao) s.append("\n---\n");
            s.append('\n').append(ajustar(t.texto)).append('\n');
            depoisDeCartao = t.cartao;
        }
        return s.toString();
    }

    /** De cima para baixo; o que está lado a lado, da esquerda para a direita. */
    static <T> List<T> emOrdem(List<T> itens, Function<T, Bounds> onde) {
        var porAltura = new ArrayList<>(itens);
        porAltura.sort(Comparator.comparingDouble(t -> onde.apply(t).getMinY()));
        Comparator<T> porLado = Comparator.comparingDouble(t -> onde.apply(t).getMinX());
        var ordem = new ArrayList<T>();
        var fila = new ArrayList<T>();
        for (T t : porAltura) {
            if (!fila.isEmpty() && onde.apply(t).getMinY() >= onde.apply(fila.getFirst()).getCenterY()) {
                fila.sort(porLado);
                ordem.addAll(fila);
                fila.clear();
            }
            fila.add(t);
        }
        fila.sort(porLado);
        ordem.addAll(fila);
        return ordem;
    }

    /**
     * Encaixa um texto no README: os títulos descem um nível, porque o maior é o nome do quadro, e as
     * quebras de linha continuam onde estavam. Dentro de um bloco de código nada muda.
     */
    private static String ajustar(String texto) {
        String[] linhas = texto.replace("\r\n", "\n").replaceFirst("^(\\s*\\n)+", "").stripTrailing().split("\n", -1);
        var s = new StringBuilder();
        String cerca = null;
        for (int i = 0; i < linhas.length; i++) {
            String linha = linhas[i];
            var c = CERCA.matcher(linha);
            boolean deCodigo = cerca != null;
            if (c.matches()) {
                String marca = c.group(1);
                if (cerca == null) {
                    // Crases com outra crase depois são código no meio da linha, e não o começo de um bloco.
                    if (marca.charAt(0) == '~' || c.group(2).indexOf('`') < 0) {
                        cerca = marca;
                        deCodigo = true;
                    }
                } else if (marca.startsWith(cerca) && c.group(2).isBlank()) {
                    cerca = null;
                }
            }
            if (!deCodigo && TITULO.matcher(linha).matches()) linha = linha.replaceFirst("#", "##");
            s.append(linha);
            if (i == linhas.length - 1) break;
            if (!deCodigo && !linha.isBlank() && !linhas[i + 1].isBlank()) s.append(linha.endsWith("  ") ? "" : "  ");
            s.append('\n');
        }
        // Um bloco esquecido aberto engoliria os próximos cartões.
        if (cerca != null) s.append('\n').append(cerca);
        return s.toString();
    }
}
