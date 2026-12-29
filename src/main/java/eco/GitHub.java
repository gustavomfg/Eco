package eco;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Um quadro no GitHub, usando os programas git e gh. O login é do gh: quem entrega a senha ao git é ele, e o
 * Eco não a pede, não a lê e não a guarda. Tudo aqui pode demorar, então roda fora da tela.
 */
final class GitHub {

    /** Um problema já explicado para quem usa. */
    static final class Falha extends Exception {
        Falha(String mensagem) {
            super(mensagem);
        }
    }

    /** Quem está logado no gh. */
    record Conta(String id, String login) {}

    private record Saida(int codigo, String texto, String erro) {
        boolean certo() {
            return codigo == 0;
        }
    }

    private static final String IGNORAR = ".gitignore", NOVO = "refs/remotes/origin/main";
    private static final String MARCA = "# Feito pelo Eco";

    /** Só entra o que é do quadro. Um arquivo que apareça na pasta por outro motivo não sobe. */
    private static final String REGRAS = MARCA + """
            : só o que é do quadro vai para o GitHub.
            /*
            !/.gitignore
            !/*.md
            /*.md/
            !/posicoes.properties
            !/desenho.svg
            !/quadro.png
            /lixeira/
            """;

    private final Path pasta;

    GitHub(Path pasta) {
        this.pasta = pasta;
    }

    static boolean vai(String nome) {
        return nome.endsWith(".md")
                || Set.of(IGNORAR, "posicoes.properties", "desenho.svg", Leiame.IMAGEM).contains(nome);
    }

    /** Confere se há git, gh e login, e diz de quem é a conta. */
    static Conta conta() throws Falha {
        try {
            rodar(null, List.of("git", "--version"));
        } catch (IOException e) {
            throw new Falha("Falta o programa git. Instale o git e tente de novo.");
        }
        Saida s;
        try {
            s = rodar(null, List.of("gh", "api", "user", "--jq", "\"\\(.id) \\(.login)\""));
        } catch (IOException e) {
            throw new Falha("Falta o programa gh, o oficial do GitHub.\n\n"
                    + "Instale por cli.github.com, depois rode no terminal:\ngh auth login");
        }
        String[] partes = s.texto.strip().split(" ");
        if (s.certo() && partes.length == 2) return new Conta(partes[0], partes[1]);
        // O gh sai com 4 quando não há login, e responde 401 quando ele venceu.
        if (s.codigo == 4) {
            throw new Falha("O gh está instalado, mas sem login.\n\nRode no terminal e tente de novo:\ngh auth login");
        }
        if (s.erro.contains("401")) {
            throw new Falha("O login do gh venceu.\n\nRode no terminal e tente de novo:\ngh auth login");
        }
        throw new Falha("Não consegui falar com o GitHub. Confira a internet e tente de novo.");
    }

    /** Uma pasta que já é repositório de outra coisa não é tocada. */
    void conferirPasta() throws Falha {
        try {
            Path regras = pasta.resolve(IGNORAR);
            boolean nossa = Files.isRegularFile(regras) && Files.readString(regras).startsWith(MARCA);
            if (nossa) return;
            if (Files.exists(pasta.resolve(".git")) || Files.exists(regras)) {
                throw new Falha("Esta pasta já tem um repositório git que não foi feito pelo Eco. Não mexi nela.");
            }
        } catch (IOException e) {
            throw new Falha("Não consegui ler a pasta do quadro.");
        }
    }

    /** Já houve um envio que chegou. */
    boolean enviado() throws Falha {
        return Files.exists(pasta.resolve(".git")) && git("rev-parse", "-q", "--verify", NOVO).certo();
    }

    /** O endereço do repositório, ou null se ainda não foi criado. */
    String endereco() throws Falha {
        if (!Files.exists(pasta.resolve(".git"))) return null;
        String url = git("config", "--get", "remote.origin.url").texto.strip();
        return url.isEmpty() ? null : url.replaceFirst("\\.git$", "");
    }

    /** Cria o repositório, sempre privado. Um que já exista na conta não é usado. */
    void criar(Conta conta, String nome) throws Falha {
        if (!nome.matches("[A-Za-z0-9._-]{1,100}") || nome.matches("\\.+")) {
            throw new Falha("Use só letras sem acento, números, ponto, - e _");
        }
        if (!Files.exists(pasta.resolve(".git"))) {
            exigir(rodarOuFalhar(pasta, List.of("git", "init", "-q", "-b", "main", pasta.toString())),
                    "Não consegui preparar a pasta do quadro.");
        }
        escreverRegras();
        String inteiro = conta.login + "/" + nome;
        Saida s = rodarOuFalhar(pasta, List.of("gh", "repo", "create", inteiro, "--private",
                "--source", pasta.toString(), "--remote", "origin"));
        if (!s.certo()) {
            if (s.erro.toLowerCase().contains("already exists")) {
                throw new Falha("Já existe um repositório " + nome + " na sua conta. Escolha outro nome");
            }
            throw new Falha("Não consegui criar o repositório. Confira a internet e tente de novo.");
        }
        // Sempre https, que é por onde o gh entrega o login ao git.
        exigir(git("config", "remote.origin.url", "https://github.com/" + inteiro + ".git"),
                "Não consegui ligar o quadro ao repositório.");
    }

    /** Antes do primeiro envio, confere no próprio GitHub que o repositório é privado. */
    void exigirPrivado() throws Falha {
        String url = endereco();
        Saida s = rodarOuFalhar(pasta, List.of("gh", "repo", "view", url.replaceFirst("^https://github\\.com/", ""),
                "--json", "visibility", "--jq", ".visibility"));
        exigir(s, "Não consegui conferir se o repositório é privado, então não enviei nada.");
        if (!s.texto.strip().equals("PRIVATE")) {
            throw new Falha("O repositório não está privado, então não enviei nada:\n" + url);
        }
    }

    /**
     * Envia o quadro como está no disco. Com a lista aprovada (no primeiro envio), só segue se o que vai subir
     * for exatamente ela. Devolve false se não havia nada novo.
     */
    boolean enviar(Conta conta, Set<String> aprovados) throws Falha {
        escreverRegras();
        gravar(conta);
        if (aprovados != null) {
            var vao = new TreeSet<>(List.of(git("ls-tree", "-r", "-z", "--name-only", "HEAD").texto.split("\0")));
            if (!vao.equals(new TreeSet<>(aprovados))) {
                throw new Falha("Os arquivos da pasta mudaram depois da lista que você viu, então não enviei nada. "
                        + "Tente de novo.");
            }
        }
        if (enviado() && git("rev-parse", "HEAD").texto.equals(git("rev-parse", NOVO).texto)) return false;
        if (!git("push", "-q", "-u", "origin", "main").certo()) {
            if (git("fetch", "-q", "origin").certo() && enviado()
                    && !git("merge-base", "--is-ancestor", NOVO, "HEAD").certo()) {
                throw new Falha("O GitHub tem mudanças que não estão aqui. Use “Puxar do GitHub” antes de enviar.");
            }
            throw new Falha("Não consegui enviar. Confira a internet e se o repositório ainda existe:\n" + endereco());
        }
        return true;
    }

    enum Puxado { NADA, ATUALIZADO, SEPARADO }

    /**
     * Traz o que há de novo. Se o quadro também mudou aqui, ele fica como está, e a versão do GitHub vai
     * inteira para a pasta separada, que ainda não existe.
     */
    Puxado puxar(Conta conta, Path separada) throws Falha {
        exigir(git("fetch", "-q", "origin"),
                "Não consegui puxar. Confira a internet e se o repositório ainda existe:\n" + endereco());
        if (!enviado()) throw new Falha("O repositório deste quadro ainda está vazio. Envie o quadro primeiro.");
        if (git("merge-base", "--is-ancestor", NOVO, "HEAD").certo()) return Puxado.NADA;

        boolean mudouAqui = !git("status", "--porcelain").texto.isBlank();
        if (!mudouAqui && git("merge-base", "--is-ancestor", "HEAD", NOVO).certo()) {
            exigir(git("merge", "-q", "--ff-only", NOVO), "Não consegui atualizar a pasta do quadro.");
            return Puxado.ATUALIZADO;
        }
        gravar(conta);
        copiar(separada);
        // Com a cópia feita, o git considera a versão do GitHub já vista, e o próximo envio vale o daqui.
        exigir(git(comAutor(conta, "merge", "-q", "-s", "ours", "-m", "Quadro mudou nos dois lados", NOVO)),
                "Não consegui juntar as versões. A do GitHub está no quadro “" + separada.getFileName() + "”.");
        return Puxado.SEPARADO;
    }

    private void copiar(Path destino) throws Falha {
        String problema = "Não consegui separar a versão do GitHub. O quadro daqui não mudou.";
        try {
            Path indice = Files.createTempFile(pasta.resolve(".git"), "eco", ".indice");
            Files.delete(indice); // o git quer criá-lo
            try {
                Files.createDirectories(destino);
                var extra = List.of("GIT_INDEX_FILE", indice.toString());
                exigir(rodar(pasta, comando("read-tree", NOVO), extra), problema);
                exigir(rodar(pasta, comando("checkout-index", "-a", "--prefix=" + destino + "/"), extra), problema);
            } finally {
                Files.deleteIfExists(indice);
            }
        } catch (IOException e) {
            throw new Falha(problema);
        }
    }

    private void escreverRegras() throws Falha {
        try {
            Path regras = pasta.resolve(IGNORAR);
            if (!Files.exists(regras) || !Files.readString(regras).equals(REGRAS)) Files.writeString(regras, REGRAS);
        } catch (IOException e) {
            throw new Falha("Não consegui gravar na pasta do quadro.");
        }
    }

    /** Guarda no git o estado atual, se mudou. */
    private void gravar(Conta conta) throws Falha {
        String problema = "Não consegui guardar o quadro no git.";
        exigir(git("add", "-A"), problema);
        if (git("diff", "--cached", "--quiet").certo()) return;
        exigir(git(comAutor(conta, "commit", "-q", "-m", "Quadro atualizado")), problema);
    }

    /** O autor é a conta do GitHub, com o e-mail público dela que não revela o verdadeiro. */
    private static String[] comAutor(Conta conta, String... resto) {
        var c = new ArrayList<>(List.of("-c", "user.name=" + conta.login,
                "-c", "user.email=" + conta.id + "+" + conta.login + "@users.noreply.github.com"));
        c.addAll(List.of(resto));
        return c.toArray(String[]::new);
    }

    private static void exigir(Saida s, String problema) throws Falha {
        if (s.certo()) return;
        System.err.println(problema + " " + s.erro.strip());
        throw new Falha(problema);
    }

    private Saida git(String... argumentos) throws Falha {
        return rodarOuFalhar(pasta, comando(argumentos));
    }

    private List<String> comando(String... argumentos) {
        // O .git é dito às claras: sem ele, o git usaria o repositório de uma pasta acima.
        var c = new ArrayList<>(List.of("git", "--git-dir=" + pasta.resolve(".git"), "--work-tree=" + pasta,
                "-c", "core.hooksPath=/dev/null", "-c", "core.fsmonitor=false", "-c", "core.excludesFile=/dev/null",
                "-c", "commit.gpgSign=false", "-c", "credential.helper=",
                "-c", "credential.https://github.com.helper=",
                "-c", "credential.https://github.com.helper=!gh auth git-credential"));
        c.addAll(List.of(argumentos));
        return c;
    }

    private static Saida rodarOuFalhar(Path onde, List<String> comando) throws Falha {
        try {
            return rodar(onde, comando);
        } catch (IOException e) {
            throw new Falha("Não consegui rodar o " + comando.getFirst() + ".");
        }
    }

    private static Saida rodar(Path onde, List<String> comando) throws IOException {
        return rodar(onde, comando, List.of());
    }

    private static Saida rodar(Path onde, List<String> comando, List<String> extra) throws IOException {
        var preparo = new ProcessBuilder(comando);
        if (onde != null) preparo.directory(onde.toFile());
        var ambiente = preparo.environment();
        ambiente.keySet().removeAll(List.of("GIT_DIR", "GIT_WORK_TREE", "GIT_INDEX_FILE"));
        ambiente.put("LC_ALL", "C.UTF-8");
        ambiente.put("GH_HOST", "github.com");
        // Sem terminal, qualquer pergunta deixaria o Eco esperando para sempre.
        ambiente.put("GIT_TERMINAL_PROMPT", "0");
        ambiente.put("GH_PROMPT_DISABLED", "1");
        for (int i = 0; i < extra.size(); i += 2) ambiente.put(extra.get(i), extra.get(i + 1));

        Process p = preparo.start();
        p.getOutputStream().close();
        var texto = CompletableFuture.supplyAsync(() -> tudo(p.getInputStream()));
        var erro = CompletableFuture.supplyAsync(() -> tudo(p.getErrorStream()));
        try {
            if (!p.waitFor(3, TimeUnit.MINUTES)) {
                p.descendants().forEach(ProcessHandle::destroy);
                p.destroy();
                return new Saida(-1, "", "demorou demais");
            }
            return new Saida(p.exitValue(), texto.join(), erro.join());
        } catch (InterruptedException e) {
            p.destroy();
            throw new IOException(e);
        }
    }

    private static String tudo(InputStream s) {
        try (s) {
            return new String(s.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
