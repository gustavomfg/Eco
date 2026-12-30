package eco;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Pattern;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Posta em um canal do Discord por um webhook, um link que o Discord cria para isso. O link é um segredo: quem o tem
 * pode postar no canal. Ele nunca entra em uma mensagem de erro. Nada aqui tenta de novo sozinho.
 */
final class Discord {

    static final URI ENDERECO = URI.create("https://discord.com/api/v10/");
    /** O mesmo do pom.xml. O Discord exige que o programa diga quem é, com um endereço e a versão. */
    static final String VERSAO = "0.1.0";
    private static final String QUEM = "DiscordBot (https://github.com/gustavomfg/Eco, " + VERSAO + ")";

    /** Em caracteres. O Eco conta como o Java, que nunca conta menos do que o Discord. */
    static final int MAIOR_TEXTO = 2000;
    /** Em bytes: o limite de quem não paga. */
    static final int MAIOR_ARQUIVO = 20 * 1024 * 1024;

    private static final String PODE_TER_CHEGADO = "A mensagem pode ter chegado: olhe o canal antes de enviar outra vez.";

    /** O canal: o apelido que a pessoa deu e o que o link tem de secreto. */
    record Destino(String apelido, String id, String segredo) {

        private static final Pattern LINK = Pattern.compile("https://(?:(?:ptb|canary)\\.)?discord(?:app)?\\.com"
                + "/api(?:/v[0-9]{1,2})?/webhooks/([0-9]{15,20})/([A-Za-z0-9_-]{50,100})/?");

        /** Null se o link não é um webhook do Discord. */
        static Destino de(String apelido, String link) {
            var m = LINK.matcher(link);
            return m.matches() ? new Destino(apelido, m.group(1), m.group(2)) : null;
        }

        /** Como fica no cofre: o link em uma linha e o apelido na outra. */
        String paraCofre() {
            return "https://discord.com/api/webhooks/" + id + "/" + segredo + "\n" + apelido;
        }

        static Destino doCofre(String guardado) {
            String[] linhas = guardado.split("\n", 2);
            return linhas.length < 2 ? null : de(linhas[1].strip(), linhas[0].strip());
        }

        @Override
        public String toString() {
            return "Destino[" + apelido + "]";
        }
    }

    /** O Discord não aceita mais este link. */
    static final class LinkRecusado extends Falha {
        LinkRecusado(String mensagem) {
            super(mensagem);
        }
    }

    private final URI endereco;
    private final Duration limite;

    Discord(URI endereco, Duration limite) {
        this.endereco = endereco;
        this.limite = limite;
    }

    /** Posta e devolve o número da mensagem, que serve para apagá-la, ou null se o Discord não disse qual é. */
    String enviar(Destino para, String texto, byte[] png) throws Falha, InterruptedException {
        var mencoes = new JsonObject();
        mencoes.add("parse", new JsonArray()); // um @everyone no texto não chama ninguém
        var anexo = new JsonObject();
        anexo.addProperty("id", 0);
        anexo.addProperty("filename", "quadro.png");
        var anexos = new JsonArray();
        anexos.add(anexo);
        var corpo = new JsonObject();
        if (!texto.isEmpty()) corpo.addProperty("content", texto);
        corpo.add("allowed_mentions", mencoes);
        corpo.add("attachments", anexos);

        String divisa = "eco-" + UUID.randomUUID();
        var bytes = new ByteArrayOutputStream(png.length + 4096);
        bytes.writeBytes(("--" + divisa + "\r\nContent-Disposition: form-data; name=\"payload_json\"\r\n"
                + "Content-Type: application/json\r\n\r\n" + corpo + "\r\n--" + divisa
                + "\r\nContent-Disposition: form-data; name=\"files[0]\"; filename=\"quadro.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        bytes.writeBytes(png);
        bytes.writeBytes(("\r\n--" + divisa + "--\r\n").getBytes(StandardCharsets.UTF_8));

        var r = pedir(HttpRequest.newBuilder(em(para, "?wait=true"))
                .header("Content-Type", "multipart/form-data; boundary=" + divisa)
                .POST(HttpRequest.BodyPublishers.ofByteArray(bytes.toByteArray())), PODE_TER_CHEGADO);
        if (r.statusCode() / 100 != 2) throw problema(r, PODE_TER_CHEGADO);
        String numero = campo(ler(r.body()), "id");
        return numero.matches("[0-9]{1,20}") ? numero : null;
    }

    void apagar(Destino de, String numero) throws Falha, InterruptedException {
        String duvida = "Olhe o canal para saber se a mensagem ainda está lá.";
        var r = pedir(HttpRequest.newBuilder(em(de, "/messages/" + numero)).DELETE(), duvida);
        if (r.statusCode() / 100 == 2 || campo(ler(r.body()), "code").equals("10008")) return; // 10008: já não existe
        Falha f = problema(r, duvida);
        throw f instanceof LinkRecusado ? new Falha("O Discord não aceita mais este link, e sem ele o Eco não apaga. "
                + "Apague a mensagem no próprio Discord.") : f;
    }

    private URI em(Destino d, String resto) {
        return endereco.resolve("webhooks/" + d.id + "/" + d.segredo + resto);
    }

    /** A dúvida é o que dizer quando não dá para saber se o pedido chegou lá. */
    private HttpResponse<String> pedir(HttpRequest.Builder pedido, String duvida) throws Falha, InterruptedException {
        // Sem seguir redirecionamentos, o link só vai para este endereço.
        try (var cliente = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(15)).build()) {
            try {
                return cliente.send(pedido.timeout(limite).header("User-Agent", QUEM).build(),
                        HttpResponse.BodyHandlers.ofString());
            } catch (InterruptedException e) {
                cliente.shutdownNow();
                throw e;
            }
        } catch (ConnectException | HttpConnectTimeoutException e) {
            throw new Falha("Não consegui falar com o Discord. Confira a internet. Nada foi feito.");
        } catch (HttpTimeoutException e) {
            throw new Falha("O Discord demorou demais para responder. " + duvida);
        } catch (IOException e) {
            throw new Falha("A conexão com o Discord caiu no meio. " + duvida);
        }
    }

    private static Falha problema(HttpResponse<String> r, String duvida) {
        int http = r.statusCode();
        JsonObject corpo = ler(r.body());
        String codigo = campo(corpo, "code");
        if (!codigo.matches("[0-9]{1,9}")) codigo = "";
        System.err.println("Discord: HTTP " + http + " " + codigo);
        String erro = "(erro " + http + (codigo.isEmpty() ? "" : ", " + codigo) + ")";
        if (codigo.equals("40333")) return new Falha("O Discord bloqueou o programa " + erro + ".");
        if (http == 401 || http == 403 || http == 404 || codigo.equals("10015") || codigo.equals("50027")) {
            return new LinkRecusado("O Discord não aceita mais este link: o webhook pode ter sido apagado " + erro
                    + ". Crie outro no canal e clique em “Trocar link”.");
        }
        if (codigo.equals("220001")) {
            return new Falha("Este canal é um fórum, e o Eco ainda não posta em fóruns. Use o webhook de um canal de texto.");
        }
        if (http == 413 || codigo.equals("40005")) return new Falha("O Discord achou a imagem grande demais " + erro + ".");
        if (http == 429) return new Falha("O Discord pediu para esperar " + espera(corpo) + " antes do próximo envio.");
        if (http >= 500) return new Falha("O Discord teve um problema passageiro " + erro + ". " + duvida);
        return new Falha("O Discord recusou o pedido " + erro + ".");
    }

    private static String espera(JsonObject corpo) {
        try {
            long s = (long) Math.ceil(Double.parseDouble(campo(corpo, "retry_after")));
            if (s <= 1) return "1 segundo";
            return s < 120 ? s + " segundos" : (s + 59) / 60 + " minutos";
        } catch (NumberFormatException e) {
            return "um pouco";
        }
    }

    private static JsonObject ler(String corpo) {
        try {
            return JsonParser.parseString(corpo).getAsJsonObject();
        } catch (RuntimeException e) {
            return new JsonObject();
        }
    }

    private static String campo(JsonObject o, String nome) {
        return o.has(nome) && o.get(nome).isJsonPrimitive() ? o.get(nome).getAsString() : "";
    }
}
