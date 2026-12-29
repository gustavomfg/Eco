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
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="%2$.2f %3$.2f %4$.2f %5$.2f">
                <defs><marker id="ponta" markerUnits="userSpaceOnUse" markerWidth="1" markerHeight="1" orient="auto" \
                overflow="visible"><path d="M-14.3 -7.3 L0 0 L-14.3 7.3" fill="none" stroke="#1b1b1f" \
                stroke-width="%1$s" stroke-linecap="round" stroke-linejoin="round"/></marker></defs>
                <g fill="none" stroke="#1b1b1f" stroke-width="%1$s" stroke-linecap="round" stroke-linejoin="round" \
                font-family="Adwaita Sans, Inter, Noto Sans, sans-serif" font-size="%6$.0f">
                """, Forma.GROSSURA, x0 - m, y0 - m, x1 - x0 + 2 * m, y1 - y0 + 2 * m, Texto.LETRA)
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
                if (f != null) formas.add(f);
            }
            return formas;
        } catch (SAXException | ParserConfigurationException | NumberFormatException e) {
            throw new IOException("desenho.svg ilegível", e);
        }
    }

    private static Forma forma(Element e) throws IOException {
        switch (e.getTagName()) {
            case "polyline" -> {
                String pontos = e.getAttribute("points").strip();
                if (pontos.isEmpty()) return null;
                String[] n = pontos.split("[\\s,]+");
                Forma traco = null;
                for (int i = 0; i + 1 < n.length; i += 2) {
                    double x = numero(n[i]), y = numero(n[i + 1]);
                    if (traco == null) traco = new Traco(x, y);
                    else traco.puxar(x, y);
                }
                return traco;
            }
            case "rect" -> {
                double x = numero(e.getAttribute("x")), y = numero(e.getAttribute("y"));
                var r = new Retangulo(x, y);
                r.puxar(x + numero(e.getAttribute("width")), y + numero(e.getAttribute("height")));
                return r;
            }
            case "line" -> {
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
                return new Texto(numero(primeira.getAttribute("x")),
                        numero(primeira.getAttribute("y")) - Texto.LETRA, conteudo.toString());
            }
            default -> {
                return null;
            }
        }
    }

    private static double numero(String s) throws IOException {
        double n = Double.parseDouble(s);
        if (!Double.isFinite(n)) throw new IOException("número inválido no desenho");
        return n;
    }
}
