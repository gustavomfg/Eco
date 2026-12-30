package eco;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.Collator;
import java.util.List;
import java.util.Locale;

/** A pasta ~/Eco, onde cada pasta dentro dela é um quadro. */
final class Estante {

    final Path raiz = Path.of(System.getProperty("user.home"), "Eco").toAbsolutePath().normalize();

    /** Os quadros em ordem alfabética. Se a pasta não puder ser lida, nenhum. */
    List<Path> quadros() {
        if (!Files.isDirectory(raiz)) return List.of();
        var ordem = Collator.getInstance(Locale.of("pt", "BR"));
        try (var pastas = Files.list(raiz)) {
            return pastas.filter(p -> Files.isDirectory(p) && !p.getFileName().toString().startsWith("."))
                    .sorted((a, b) -> ordem.compare(a.getFileName().toString(), b.getFileName().toString()))
                    .toList();
        } catch (IOException | java.io.UncheckedIOException e) {
            return List.of();
        }
    }

    boolean tem(Path quadro) {
        return raiz.equals(quadro.getParent());
    }

    /** Uma pasta que ainda não existe, com este nome ou com um número depois. */
    Path livre(String nome) {
        Path p = raiz.resolve(nome);
        for (int n = 2; Files.exists(p, LinkOption.NOFOLLOW_LINKS); n++) p = raiz.resolve(nome + " " + n);
        return p;
    }

    /** O que impede este nome de ser usado em um quadro novo, ou null se ele serve. */
    String problema(String nome) {
        if (nome.isEmpty()) return "Escreva um nome";
        if (nome.startsWith(".")) return "O nome não pode começar com ponto";
        if (nome.contains("/") || nome.chars().anyMatch(Character::isISOControl)) return "O nome não pode ter /";
        if (nome.getBytes(StandardCharsets.UTF_8).length > 200) return "O nome é longo demais";
        if (Files.exists(raiz.resolve(nome), LinkOption.NOFOLLOW_LINKS)) return "Já existe um quadro com esse nome";
        return null;
    }
}
