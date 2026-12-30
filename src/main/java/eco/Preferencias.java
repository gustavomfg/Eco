package eco;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** O que o Eco lembra entre uma abertura e outra: último quadro, tema e fundo. */
final class Preferencias {

    private final Path arquivo;
    private final Properties dados = new Properties();

    Preferencias() {
        String xdg = System.getenv("XDG_CONFIG_HOME");
        Path base = xdg == null || xdg.isBlank()
                ? Path.of(System.getProperty("user.home"), ".config") : Path.of(xdg);
        arquivo = base.resolve("eco").resolve("eco.properties");
        if (Files.exists(arquivo)) {
            try (var leitor = Files.newBufferedReader(arquivo)) {
                dados.load(leitor);
            } catch (IOException | IllegalArgumentException e) {
                System.err.println("Preferências ilegíveis, usando o padrão: " + e.getMessage());
            }
        }
    }

    String ler(String chave, String padrao) {
        return dados.getProperty(chave, padrao);
    }

    void guardar(String chave, String valor) {
        dados.setProperty(chave, valor);
        gravar();
    }

    /** Volta a valer o padrão. */
    void esquecer(String chave) {
        if (dados.remove(chave) != null) gravar();
    }

    /** Perder uma preferência não atrapalha o uso, então uma falha aqui só vai para o terminal. */
    private void gravar() {
        try {
            Files.createDirectories(arquivo.getParent());
            try (var escritor = Files.newBufferedWriter(arquivo)) {
                dados.store(escritor, "Preferências do Eco");
            }
        } catch (IOException e) {
            System.err.println("Não consegui guardar as preferências: " + e.getMessage());
        }
    }
}
