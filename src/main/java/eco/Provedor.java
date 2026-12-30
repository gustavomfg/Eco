package eco;

import com.google.gson.JsonObject;

/** Um serviço de IA. Para trocar de serviço, basta outra classe destas; o resto do Eco não muda. */
interface Provedor {

    /** A chave não existe, venceu ou foi recusada. */
    final class ChaveRecusada extends Falha {
        ChaveRecusada(String mensagem) {
            super(mensagem);
        }
    }

    /** O serviço não deu conta agora, mas a mesma pergunta pode dar certo daqui a pouco. */
    final class Sobrecarregado extends Falha {
        Sobrecarregado(String mensagem) {
            super(mensagem);
        }
    }

    /** O nome no cofre e nas preferências. */
    String id();

    String nome();

    String modelo();

    /** A variável de ambiente que serve no lugar do cofre. */
    String variavel();

    /** O que avisar antes de alguém cadastrar a chave: onde consegui-la e o que acontece com os textos. */
    String sobreAChave();

    /** Uma linha sobre o destino dos textos, sempre à vista. */
    String aviso();

    /** Pergunta e devolve o JSON da resposta, no formato pedido. Pode demorar. */
    String responder(String chave, String instrucoes, String entrada, JsonObject formato) throws Falha, InterruptedException;
}
