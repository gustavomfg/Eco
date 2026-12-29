package eco;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Roda outro programa e espera ele terminar. */
final class Programa {

    record Saida(int codigo, String texto, String erro) {
        boolean certo() {
            return codigo == 0;
        }

        /** O texto pode ser um segredo, e não pode ir parar em uma mensagem de erro. */
        @Override
        public String toString() {
            return "Saida[" + codigo + "]";
        }
    }

    private Programa() {}

    /** A entrada é o que o programa lê; vazia, ele não espera nada. IOException se o programa não existe. */
    static Saida rodar(Path onde, List<String> comando, Map<String, String> extra, String entrada) throws IOException {
        var preparo = new ProcessBuilder(comando);
        if (onde != null) preparo.directory(onde.toFile());
        var ambiente = preparo.environment();
        ambiente.keySet().removeAll(List.of("GIT_DIR", "GIT_WORK_TREE", "GIT_INDEX_FILE"));
        ambiente.put("LC_ALL", "C.UTF-8");
        ambiente.putAll(extra);

        Process p = preparo.start();
        try (var s = p.getOutputStream()) {
            s.write(entrada.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // O programa terminou sem ler; o código de saída dele diz o que houve.
        }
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
