package eco;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Properties;

/** A pasta de um quadro no disco: um .md por cartão, posicoes.properties, desenho.svg e a lixeira. */
final class Pasta {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss");

    private static final String DESENHO = "desenho.svg";

    private final Path raiz;
    private final Path lixeira;
    private final Path arquivoPosicoes;
    private final Properties posicoes = new Properties();

    Pasta(Path raiz) throws IOException {
        this.raiz = raiz;
        this.lixeira = raiz.resolve("lixeira");
        this.arquivoPosicoes = raiz.resolve("posicoes.properties");
        Files.createDirectories(raiz);
        if (Files.exists(arquivoPosicoes)) {
            try (var leitor = Files.newBufferedReader(arquivoPosicoes)) {
                posicoes.load(leitor);
            }
        }
    }

    List<String> cartoes() throws IOException {
        try (var arquivos = Files.list(raiz)) {
            return arquivos.filter(Files::isRegularFile)
                    .map(a -> a.getFileName().toString())
                    .filter(n -> n.endsWith(".md"))
                    .sorted()
                    .toList();
        }
    }

    String ler(String nome) throws IOException {
        return Files.readString(raiz.resolve(nome));
    }

    /** Os traços do lápis, ou "" se ainda não há desenho. */
    String lerDesenho() throws IOException {
        Path arquivo = raiz.resolve(DESENHO);
        return Files.exists(arquivo) ? Files.readString(arquivo) : "";
    }

    void escreverDesenho(String svg) throws IOException {
        escrever(DESENHO, svg);
    }

    /** Tira um desenho ilegível do caminho, para o próximo salvamento não passar por cima dele. */
    void separarDesenho() throws IOException {
        Files.move(raiz.resolve(DESENHO),
                raiz.resolve("desenho ilegível " + LocalDateTime.now().format(HORA) + ".svg"));
    }

    void escrever(String nome, String texto) throws IOException {
        // Escreve ao lado e troca: uma queda no meio não deixa o cartão pela metade.
        Path temporario = raiz.resolve("." + nome + ".tmp");
        Files.writeString(temporario, texto);
        Files.move(temporario, raiz.resolve(nome), StandardCopyOption.REPLACE_EXISTING);
    }

    /** Posição salva como {x, y}, ou {x, y, largura, altura} se o tamanho também foi, ou null se não houver. */
    double[] posicao(String nome) {
        String[] partes = posicoes.getProperty(nome, "").split(",");
        try {
            double[] n = new double[partes.length >= 4 ? 4 : 2];
            for (int i = 0; i < n.length; i++) {
                n[i] = Double.parseDouble(partes[i]);
                if (!Double.isFinite(n[i])) return null;
            }
            return n;
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            return null;
        }
    }

    void guardarPosicao(String nome, double x, double y, double largura, double altura) throws IOException {
        posicoes.setProperty(nome, x + "," + y + "," + largura + "," + altura);
        gravarPosicoes();
    }

    String nomeLivre() {
        int n = 1;
        while (Files.exists(raiz.resolve("cartao-" + n + ".md"))) n++;
        return "cartao-" + n + ".md";
    }

    /** Move o cartão para a lixeira e devolve onde ele ficou. */
    Path apagar(String nome) throws IOException {
        Files.createDirectories(lixeira);
        String base = nome.substring(0, nome.length() - ".md".length()) + " " + LocalDateTime.now().format(HORA);
        Path destino = lixeira.resolve(base + ".md");
        for (int n = 2; Files.exists(destino); n++) destino = lixeira.resolve(base + " " + n + ".md");
        Files.move(raiz.resolve(nome), destino);
        posicoes.remove(nome);
        gravarPosicoes();
        return destino;
    }

    /** Traz um cartão de volta da lixeira. Devolve o nome, que muda se o antigo já foi reusado. */
    String restaurar(Path naLixeira, String nome) throws IOException {
        String livre = Files.exists(raiz.resolve(nome)) ? nomeLivre() : nome;
        Files.move(naLixeira, raiz.resolve(livre));
        return livre;
    }

    private void gravarPosicoes() throws IOException {
        Path temporario = raiz.resolve(".posicoes.tmp");
        try (var escritor = Files.newBufferedWriter(temporario)) {
            posicoes.store(escritor, "Posição e tamanho dos cartões: x,y,largura,altura");
        }
        Files.move(temporario, arquivoPosicoes, StandardCopyOption.REPLACE_EXISTING);
    }
}
