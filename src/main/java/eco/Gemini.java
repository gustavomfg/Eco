package eco;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** O Gemini, do Google, pela Interactions API. */
final class Gemini implements Provedor {

    static final String MODELO = "gemini-3.5-flash-lite";
    static final URI ENDERECO = URI.create("https://generativelanguage.googleapis.com/v1beta/interactions");

    private final URI endereco;
    private final String modelo;

    Gemini(URI endereco, String modelo) {
        this.endereco = endereco;
        this.modelo = modelo;
    }

    @Override
    public String id() {
        return "gemini";
    }

    @Override
    public String nome() {
        return "Gemini";
    }

    @Override
    public String modelo() {
        return modelo;
    }

    @Override
    public String variavel() {
        return "GEMINI_API_KEY";
    }

    @Override
    public String sobreAChave() {
        return """
                Crie uma chave gratuita em aistudio.google.com/apikey e cole abaixo. Ela fica no cofre de senhas do \
                sistema, e não na pasta do quadro.

                No uso gratuito, o Google pode usar o que você envia para melhorar os produtos dele, e pessoas podem \
                ler. Não envie nada pessoal ou de trabalho. É preciso ter 18 anos ou mais.""";
    }

    @Override
    public String aviso() {
        return modelo + ". No uso gratuito, o Google pode usar estes textos, e pessoas podem ler.";
    }

    @Override
    public String responder(String chave, String instrucoes, String entrada, JsonObject formato)
            throws Falha, InterruptedException {
        var geracao = new JsonObject();
        geracao.addProperty("thinking_level", "low");
        geracao.addProperty("max_output_tokens", 8192);
        var saida = new JsonObject();
        saida.addProperty("type", "text");
        saida.addProperty("mime_type", "application/json");
        saida.add("schema", formato);
        var corpo = new JsonObject();
        corpo.addProperty("model", modelo);
        corpo.addProperty("system_instruction", instrucoes);
        corpo.addProperty("input", entrada);
        corpo.addProperty("store", false); // sem isto, o Google guarda a conversa
        corpo.add("generation_config", geracao);
        corpo.add("response_format", saida);

        HttpResponse<String> r;
        // Sem seguir redirecionamentos, a chave só vai para este endereço.
        try (var cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build()) {
            var pedido = HttpRequest.newBuilder(endereco).timeout(Duration.ofMinutes(2))
                    .header("Content-Type", "application/json").header("Api-Revision", "2026-05-20")
                    .header("x-goog-api-key", chave)
                    .POST(HttpRequest.BodyPublishers.ofString(corpo.toString())).build();
            try {
                r = cliente.send(pedido, HttpResponse.BodyHandlers.ofString());
            } catch (InterruptedException e) {
                cliente.shutdownNow();
                throw e;
            }
        } catch (java.net.http.HttpTimeoutException e) {
            throw new Falha("O Gemini demorou demais para responder. Tente de novo.");
        } catch (IOException e) {
            throw new Falha("Não consegui falar com o Gemini. Confira a internet e tente de novo.");
        }
        JsonObject lido;
        try {
            lido = JsonParser.parseString(r.body()).getAsJsonObject();
        } catch (RuntimeException e) {
            lido = new JsonObject();
        }
        if (r.statusCode() != 200) throw problema(r.statusCode(), lido);
        return texto(lido);
    }

    private static String texto(JsonObject r) throws Falha {
        String estado = campo(r, "status");
        if (estado.equals("incomplete")) {
            throw new Falha("A resposta ficou longa demais e veio cortada. Pergunte algo mais específico.");
        }
        var s = new StringBuilder();
        try {
            if (r.has("steps")) {
                for (JsonElement passo : r.getAsJsonArray("steps")) {
                    var p = passo.getAsJsonObject();
                    if (!campo(p, "type").equals("model_output") || !p.has("content")) continue;
                    for (JsonElement c : p.getAsJsonArray("content")) s.append(campo(c.getAsJsonObject(), "text"));
                }
            }
        } catch (RuntimeException e) {
            throw new Falha("A resposta do Gemini veio em um formato que o Eco não conhece.");
        }
        if (!estado.equals("completed") || s.isEmpty()) {
            throw new Falha("O Gemini não respondeu a isso. Tente perguntar de outro jeito.");
        }
        return s.toString();
    }

    private Falha problema(int http, JsonObject r) {
        JsonObject erro = r.has("error") && r.get("error").isJsonObject() ? r.getAsJsonObject("error") : new JsonObject();
        String codigo = campo(erro, "code"), mensagem = campo(erro, "message");
        System.err.println("Gemini: HTTP " + http + " " + codigo);
        if (http == 401 || http == 400 && mensagem.contains("API key")) {
            return new ChaveRecusada("O Gemini não aceitou a chave. Uma chave recém-criada pode levar um minuto para valer.");
        }
        return switch (http) {
            case 403 -> new ChaveRecusada("O Google bloqueou esta chave ou este projeto. Confira no AI Studio.");
            case 402 -> new Falha("O Google pede pagamento para este projeto. Confira no AI Studio.");
            case 404 -> new Falha("O modelo " + modelo + " não existe mais. Troque gemini.modelo em ~/.config/eco/eco.properties.");
            case 429 -> new Falha(codigo.equals("quota_exceeded") ? "O limite gratuito de hoje acabou. Tente amanhã."
                    : "Muitas perguntas seguidas. Espere um minuto e tente de novo.");
            case 503 -> new Sobrecarregado("O " + modelo + " está sobrecarregado agora (erro 503).");
            case 500, 504 -> new Sobrecarregado("O Gemini teve um problema passageiro (erro " + http + ").");
            default -> new Falha("O Gemini recusou a pergunta (erro " + http + " " + codigo + ").");
        };
    }

    private static String campo(JsonObject o, String nome) {
        return o.has(nome) && o.get(nome).isJsonPrimitive() ? o.get(nome).getAsString() : "";
    }
}
