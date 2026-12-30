package eco;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** A pasta de um quadro no disco: um .md por cartão, posicoes.properties, desenho.svg e a lixeira. */
final class Pasta {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss");

    private static final String DESENHO = "desenho.svg";

    private Path raiz, lixeira, arquivoPosicoes;
    private final Properties posicoes = new Properties();

    Pasta(Path raiz) throws IOException {
        apontar(raiz);
        Files.createDirectories(raiz);
        if (Files.exists(arquivoPosicoes)) {
            try (var leitor = Files.newBufferedReader(arquivoPosicoes)) {
                posicoes.load(leitor);
            }
        }
    }

    private void apontar(Path nova) {
        raiz = nova;
        lixeira = nova.resolve("lixeira");
        arquivoPosicoes = nova.resolve("posicoes.properties");
    }

    Path raiz() {
        return raiz;
    }

    /** Muda o nome da pasta no disco. O quadro aberto continua o mesmo, com o que há para desfazer. */
    void renomear(String nome) throws IOException {
        Path nova = raiz.resolveSibling(nome);
        Files.move(raiz, nova);
        apontar(nova);
    }

    List<String> cartoes() throws IOException {
        boolean temLeiame = leiameFeitoAqui();
        try (var arquivos = Files.list(raiz)) {
            return arquivos.filter(Files::isRegularFile)
                    .map(a -> a.getFileName().toString())
                    .filter(n -> n.endsWith(".md") && !(temLeiame && n.equals(Leiame.ARQUIVO)))
                    .sorted()
                    .toList();
        }
    }

    /** Um README.md que já era da pessoa é um cartão como os outros. */
    private boolean leiameFeitoAqui() throws IOException {
        Path arquivo = raiz.resolve(Leiame.ARQUIVO);
        if (!Files.isRegularFile(arquivo)) return false;
        try (var bytes = Files.newInputStream(arquivo)) {
            byte[] marca = Leiame.MARCA.getBytes(StandardCharsets.UTF_8);
            return Arrays.equals(bytes.readNBytes(marca.length), marca);
        }
    }

    /** O arquivo que impede de exportar o README aqui, por não ter sido feito pelo Eco, ou null. */
    String impedeLeiame() throws IOException {
        if (leiameFeitoAqui()) return null;
        for (String nome : List.of(Leiame.ARQUIVO, Leiame.IMAGEM)) {
            if (Files.exists(raiz.resolve(nome), LinkOption.NOFOLLOW_LINKS)) return nome;
        }
        return null;
    }

    /** Grava o README e a imagem dele. */
    void escreverLeiame(String texto, byte[] png) throws IOException {
        // O README antes: é a marca dele que diz que a imagem também é do Eco.
        escrever(Leiame.ARQUIVO, texto);
        Path temporario = raiz.resolve("." + Leiame.IMAGEM + ".tmp");
        Files.write(temporario, png);
        Files.move(temporario, raiz.resolve(Leiame.IMAGEM), StandardCopyOption.REPLACE_EXISTING);
    }

    /** O que vai para o GitHub, contando o que o Eco ainda vai criar ao enviar. */
    TreeSet<String> paraEnviar() throws IOException {
        var nomes = new TreeSet<String>(List.of(".gitignore"));
        if (impedeLeiame() == null) nomes.addAll(List.of(Leiame.ARQUIVO, Leiame.IMAGEM));
        try (var arquivos = Files.list(raiz)) {
            arquivos.filter(Files::isRegularFile).map(a -> a.getFileName().toString()).filter(GitHub::vai)
                    .forEach(nomes::add);
        }
        return nomes;
    }

    /** O que está na pasta e não vai para o GitHub. */
    TreeSet<String> soAqui() throws IOException {
        var vao = paraEnviar();
        try (var arquivos = Files.list(raiz)) {
            return arquivos.map(a -> a.getFileName().toString()).filter(n -> !vao.contains(n) && !n.equals(".git"))
                    .collect(Collectors.toCollection(TreeSet::new));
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

    /** Volta o desenho ao que era. Com "", ele não existia. */
    void voltarDesenho(String antes) throws IOException {
        if (antes.isEmpty()) Files.deleteIfExists(raiz.resolve(DESENHO));
        else escreverDesenho(antes);
    }

    /** Apaga de vez, sem lixeira. Só para um cartão que ainda existe em outro quadro. */
    void descartar(String nome) throws IOException {
        Files.deleteIfExists(raiz.resolve(nome));
        posicoes.remove(nome);
        gravarPosicoes();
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

    /** Move o cartão para a lixeira e devolve o nome que ele ganhou lá. */
    String apagar(String nome) throws IOException {
        Files.createDirectories(lixeira);
        String base = nome.substring(0, nome.length() - ".md".length()) + " " + LocalDateTime.now().format(HORA);
        Path destino = lixeira.resolve(base + ".md");
        for (int n = 2; Files.exists(destino); n++) destino = lixeira.resolve(base + " " + n + ".md");
        Files.move(raiz.resolve(nome), destino);
        posicoes.remove(nome);
        gravarPosicoes();
        return destino.getFileName().toString();
    }

    /** Traz um cartão de volta da lixeira. Devolve o nome, que muda se o antigo já foi reusado. */
    String restaurar(String naLixeira, String nome) throws IOException {
        String livre = Files.exists(raiz.resolve(nome)) ? nomeLivre() : nome;
        Files.move(lixeira.resolve(naLixeira), raiz.resolve(livre));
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
