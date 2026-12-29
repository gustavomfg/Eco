package eco;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import javafx.geometry.Point2D;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/** Os traços como SVG: o Eco lê de volta e qualquer navegador mostra. */
final class Desenho {

    private Desenho() {}

    static String paraSvg(List<List<Point2D>> tracos) {
        double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
        var linhas = new StringBuilder();
        for (var traco : tracos) {
            linhas.append("  <polyline points=\"");
            for (Point2D p : traco) {
                x0 = Math.min(x0, p.getX());
                y0 = Math.min(y0, p.getY());
                x1 = Math.max(x1, p.getX());
                y1 = Math.max(y1, p.getY());
                linhas.append(String.format(Locale.ROOT, "%.2f,%.2f ", p.getX(), p.getY()));
            }
            linhas.setLength(linhas.length() - 1);
            linhas.append("\"/>\n");
        }
        if (tracos.isEmpty()) x0 = y0 = x1 = y1 = 0;
        double m = 10;
        return String.format(Locale.ROOT, """
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="%.2f %.2f %.2f %.2f">
                <g fill="none" stroke="#1b1b1f" stroke-width="%s" stroke-linecap="round" stroke-linejoin="round">
                """, x0 - m, y0 - m, x1 - x0 + 2 * m, y1 - y0 + 2 * m, Traco.GROSSURA)
                + linhas + "</g>\n</svg>\n";
    }

    static List<List<Point2D>> deSvg(String svg) throws IOException {
        try {
            var fabrica = DocumentBuilderFactory.newInstance();
            // O arquivo pode ter vindo de outra pessoa: nada de buscar conteúdo de fora.
            fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var leitor = fabrica.newDocumentBuilder();
            leitor.setErrorHandler(null);
            var linhas = leitor.parse(new InputSource(new StringReader(svg))).getElementsByTagName("polyline");
            var tracos = new ArrayList<List<Point2D>>();
            for (int i = 0; i < linhas.getLength(); i++) {
                String pontos = ((Element) linhas.item(i)).getAttribute("points").strip();
                if (pontos.isEmpty()) continue;
                String[] n = pontos.split("[\\s,]+");
                var traco = new ArrayList<Point2D>();
                for (int j = 0; j + 1 < n.length; j += 2) {
                    double x = Double.parseDouble(n[j]), y = Double.parseDouble(n[j + 1]);
                    if (!Double.isFinite(x) || !Double.isFinite(y)) throw new IOException("ponto inválido");
                    traco.add(new Point2D(x, y));
                }
                if (!traco.isEmpty()) tracos.add(traco);
            }
            return tracos;
        } catch (SAXException | ParserConfigurationException | NumberFormatException e) {
            throw new IOException("desenho.svg ilegível", e);
        }
    }
}
