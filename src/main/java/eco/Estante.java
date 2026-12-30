package eco;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.Collator;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** A pasta ~/Eco, onde cada pasta dentro dela é um quadro. */
final class Estante {

    final Path raiz = Path.of(System.getProperty("user.home"), "Eco").toAbsolutePath().normalize();

    /** Com ponto no nome, ela não aparece como um quadro. */
    final Path lixeira = raiz.resolve(".lixeira");

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss");
    private static final Pattern APAGADO = Pattern.compile("(.+) (\\d{4})-(\\d\\d)-(\\d\\d) (\\d\\d)-(\\d\\d)-\\d\\d(?: \\d+)?");

    /** Um quadro na lixeira: a pasta, o nome que ele tinha e quando foi apagado. */
    record Apagado(Path pasta, String nome, String quando) {}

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

    /** O que está na lixeira, do mais novo para o mais antigo. */
    List<Apagado> apagados() {
        if (!Files.isDirectory(lixeira)) return List.of();
        record Achado(String ordem, Apagado apagado) {}
        try (var pastas = Files.list(lixeira)) {
            return pastas.filter(Files::isDirectory).map(p -> {
                var m = APAGADO.matcher(p.getFileName().toString());
                if (!m.matches()) return null; // não foi o Eco que pôs aqui
                String quando = m.group(4) + "/" + m.group(3) + "/" + m.group(2) + " " + m.group(5) + ":" + m.group(6);
                return new Achado(m.group(0).substring(m.end(1)), new Apagado(p, m.group(1), quando));
            }).filter(a -> a != null).sorted(Comparator.comparing(Achado::ordem).reversed()).map(Achado::apagado).toList();
        } catch (IOException | java.io.UncheckedIOException e) {
            return List.of();
        }
    }

    /** Muda a pasta inteira para a lixeira. Nada é apagado de vez. */
    Apagado apagar(Path quadro) throws IOException {
        Files.createDirectories(lixeira);
        String nome = quadro.getFileName() + " " + LocalDateTime.now().format(HORA);
        Path destino = lixeira.resolve(nome);
        for (int n = 2; Files.exists(destino, LinkOption.NOFOLLOW_LINKS); n++) destino = lixeira.resolve(nome + " " + n);
        Files.move(quadro, destino);
        return new Apagado(destino, quadro.getFileName().toString(), "");
    }

    /** Traz de volta e devolve onde ficou: com um número no nome, se ele já foi reusado. */
    Path restaurar(Apagado a) throws IOException {
        Path volta = livre(a.nome);
        Files.move(a.pasta, volta);
        return volta;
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
