package eco;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/** As formas como SVG: o Eco lê de volta e qualquer navegador mostra. */
final class Desenho {

    private Desenho() {}

    static String paraSvg(List<Forma> formas) {
        double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
        var corpo = new StringBuilder();
        for (Forma f : formas) {
            String svg = f.svg();
            if (svg.isEmpty()) continue;
            if (f.getId() != null) {
                int nome = svg.indexOf(' ');
                svg = svg.substring(0, nome) + " id=\"" + escapar(f.getId()) + "\"" + svg.substring(nome);
            }
            corpo.append("  ").append(svg).append('\n');
            var b = f.getBoundsInParent();
            x0 = Math.min(x0, b.getMinX());
            y0 = Math.min(y0, b.getMinY());
            x1 = Math.max(x1, b.getMaxX());
            y1 = Math.max(y1, b.getMaxY());
        }
        if (corpo.isEmpty()) x0 = y0 = x1 = y1 = 0;
        double m = 10;
        return String.format(Locale.ROOT, """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="%.2f %.2f %.2f %.2f">
                <g fill="none" stroke="#1b1b1f" stroke-width="%s" stroke-linecap="round" stroke-linejoin="round" \
                font-family="Adwaita Sans, Inter, Noto Sans, sans-serif" font-size="%.0f">
                """, x0 - m, y0 - m, x1 - x0 + 2 * m, y1 - y0 + 2 * m, Pincel.PADRAO.grossura(), Texto.LETRA)
                + corpo + "</g>\n</svg>\n";
    }

    static List<Forma> deSvg(String svg) throws IOException {
        try {
            var fabrica = DocumentBuilderFactory.newInstance();
            // O arquivo pode ter vindo de outra pessoa: nada de buscar conteúdo de fora.
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var leitor = fabrica.newDocumentBuilder();
            leitor.setErrorHandler(null);
            var tudo = leitor.parse(new InputSource(new StringReader(svg))).getElementsByTagName("*");
            var formas = new ArrayList<Forma>();
            for (int i = 0; i < tudo.getLength(); i++) {
                Forma f = forma((Element) tudo.item(i));
                if (f == null) continue;
                var lido = (Element) tudo.item(i);
                f.pintar(pincel(lido));
                if (!lido.getAttribute("id").isEmpty()) f.setId(lido.getAttribute("id"));
                if (f instanceof Seta s) s.lerLigacoes(lido.getAttribute("data-inicio"), lido.getAttribute("data-fim"));
                formas.add(f);
            }
            return formas;
        } catch (SAXException | ParserConfigurationException | NumberFormatException e) {
            throw new IOException("desenho.svg ilegível", e);
        }
    }

    private static Forma forma(Element e) throws IOException {
        switch (e.getTagName()) {
            case "polyline" -> {
                return traco(e.getAttribute("points"));
            }
            case "path" -> {
                if (!e.getAttribute("data-pontos").isEmpty()) return traco(e.getAttribute("data-pontos"));
                String[] n = e.getAttribute("data-seta").split("[\\s,]+");
                if (n.length != 4) return null;
                var s = new Seta(numero(n[0]), numero(n[1]));
                s.puxar(numero(n[2]), numero(n[3]));
                return s;
            }
            case "rect" -> {
                double x = numero(e.getAttribute("x")), y = numero(e.getAttribute("y"));
                var r = new Retangulo(x, y);
                r.puxar(x + numero(e.getAttribute("width")), y + numero(e.getAttribute("height")));
                return r;
            }
            case "line" -> { // como as setas eram gravadas no começo
                var s = new Seta(numero(e.getAttribute("x1")), numero(e.getAttribute("y1")));
                s.puxar(numero(e.getAttribute("x2")), numero(e.getAttribute("y2")));
                return s;
            }
            case "text" -> {
                var linhas = e.getElementsByTagName("tspan");
                if (linhas.getLength() == 0) return null;
                var conteudo = new StringJoiner("\n");
                for (int i = 0; i < linhas.getLength(); i++) conteudo.add(linhas.item(i).getTextContent());
                var primeira = (Element) linhas.item(0);
                String tamanho = e.getAttribute("font-size");
                double letra = tamanho.isEmpty() ? Texto.LETRA : numero(tamanho);
                return new Texto(numero(primeira.getAttribute("x")),
                        numero(primeira.getAttribute("y")) - letra, letra, conteudo.toString());
            }
            default -> {
                return null;
            }
        }
    }

    private static Forma traco(String pontos) throws IOException {
        if (pontos.isBlank()) return null;
        String[] n = pontos.strip().split("[\\s,]+");
        Forma traco = null;
        for (int i = 0; i + 1 < n.length; i += 2) {
            double x = numero(n[i]), y = numero(n[i + 1]);
            if (traco == null) traco = new Traco(x, y);
            else traco.puxar(x, y);
        }
        return traco;
    }

    private static Pincel pincel(Element e) throws IOException {
        String grossura = e.getAttribute("data-grossura");
        if (grossura.isEmpty()) grossura = e.getAttribute("stroke-width");
        return new Pincel(grossura.isEmpty() ? Pincel.PADRAO.grossura() : numero(grossura),
                Pincel.Ponta.de(e.getAttribute("data-ponta")));
    }

    /** Um caractere que o XML não aceita (vindo de um colar) deixaria o desenho inteiro ilegível. */
    static String escapar(String texto) {
        var s = new StringBuilder();
        texto.codePoints().forEach(c -> {
            switch (c) {
                case '&' -> s.append("&amp;");
                case '<' -> s.append("&lt;");
                case '>' -> s.append("&gt;");
                case '"' -> s.append("&quot;");
                default -> {
                    boolean vale = c == '\t' || c >= 0x20 && c < 0xD800 || c > 0xDFFF && c < 0xFFFE || c > 0xFFFF;
                    if (vale) s.appendCodePoint(c);
                }
            }
        });
        return s.toString();
    }

    private static double numero(String s) throws IOException {
        double n = Double.parseDouble(s);
        if (!Double.isFinite(n)) throw new IOException("número inválido no desenho");
        return n;
    }
}
