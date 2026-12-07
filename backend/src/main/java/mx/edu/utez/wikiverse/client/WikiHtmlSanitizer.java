package mx.edu.utez.wikiverse.client;

import mx.edu.utez.wikiverse.model.WikiSource;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Convierte el HTML de una página de wiki en contenido seguro para mostrar en Wikiverse:
 * quita scripts, estilos y elementos de navegación de la wiki, vuelve absolutas las imágenes
 * y convierte los enlaces internos en enlaces al lector de Wikiverse.
 */
@Component
public class WikiHtmlSanitizer {

    private static final String REMOVED_ELEMENTS = String.join(", ",
            "script", "style", "link", "meta", "noscript", "iframe", "form", "input", "button",
            ".mw-editsection", ".navbox", ".toc", "#toc", ".noprint", ".printfooter", ".catlinks",
            ".mw-empty-elt", ".references-small", ".mbox-small", ".ambox", ".portable-infobox-navigation",
            // Contenido que la wiki oculta: al quitar los estilos quedaría visible
            "[hidden]", "[style~=(?i)display\\s*:\\s*none]", ".history-json");

    private static final String INFOBOX_IMAGES = String.join(", ",
            ".infobox img", ".portable-infobox img", ".infobox-image img", "table.infobox img", "aside img");
    private static final int MIN_INFOBOX_IMAGE = 48;
    private static final int MIN_PAGE_IMAGE = 64;

    private static final Safelist SAFELIST = Safelist.relaxed()
            .addTags("figure", "figcaption", "abbr", "small", "big", "mark", "dl", "dt", "dd", "hr")
            .addAttributes(":all", "class", "id", "title")
            .addAttributes("a", "target", "rel")
            .addAttributes("img", "loading", "referrerpolicy", "decoding")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan", "scope")
            .preserveRelativeLinks(true);

    public String sanitize(String html, WikiSource source) {
        String server = source.getServerUrl();
        Document doc = Jsoup.parseBodyFragment(html, server);
        doc.select(REMOVED_ELEMENTS).remove();

        for (Element img : doc.select("img")) {
            // Fandom carga las imágenes de forma diferida con data-src
            String src = img.hasAttr("data-src") ? img.attr("data-src") : img.attr("src");
            if (src.isBlank() || src.startsWith("data:")) {
                img.remove();
                continue;
            }
            img.attr("src", absolute(server, src));
            img.removeAttr("srcset");
            img.attr("loading", "lazy").attr("decoding", "async").attr("referrerpolicy", "no-referrer");
        }

        String articlePrefix = source.getArticlePath().replace("$1", "");
        for (Element link : doc.select("a[href]")) {
            String href = link.attr("href");
            if (href.startsWith("#")) {
                continue;
            }
            String title = internalTitle(href, server, articlePrefix);
            if (title != null) {
                link.attr("href", "/pages/lectura/lector.html?fuente=" + source.getId() + "&titulo="
                        + URLEncoder.encode(title, StandardCharsets.UTF_8));
                link.removeAttr("target").removeAttr("rel");
            } else {
                link.attr("href", absolute(server, href));
                link.attr("target", "_blank").attr("rel", "noopener noreferrer");
            }
        }

        Document.OutputSettings output = new Document.OutputSettings().prettyPrint(false);
        return Jsoup.clean(doc.body().html(), server, SAFELIST, output);
    }

    /**
     * Imagen que representa la página: la primera del cuadro de información o, si no hay,
     * la primera de al menos 64 px. Se descartan iconos y letras decorativas pequeñas.
     */
    public String mainImage(String sanitizedHtml) {
        Document doc = Jsoup.parseBodyFragment(sanitizedHtml);
        for (Element img : doc.select(INFOBOX_IMAGES)) {
            if (size(img, "width") >= MIN_INFOBOX_IMAGE && size(img, "height") >= MIN_INFOBOX_IMAGE) {
                return httpsOrNull(img.attr("src"));
            }
        }
        for (Element img : doc.select("img")) {
            if (size(img, "width") >= MIN_PAGE_IMAGE && size(img, "height") >= MIN_PAGE_IMAGE) {
                return httpsOrNull(img.attr("src"));
            }
        }
        return null;
    }

    /** Tamaño declarado en el atributo; si no lo tiene se considera suficiente. */
    private static int size(Element img, String attribute) {
        String value = img.attr(attribute).trim();
        if (value.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String httpsOrNull(String src) {
        return src.startsWith("https://") && src.length() <= 1000 ? src : null;
    }

    /** Texto plano de un fragmento HTML (por ejemplo, el resumen de un resultado de búsqueda). */
    public String toText(String html) {
        return html == null ? "" : Jsoup.parse(html).text();
    }

    /** Devuelve el título si el enlace apunta a un artículo de la misma wiki; si no, null. */
    private String internalTitle(String href, String server, String articlePrefix) {
        String path = href;
        if (path.startsWith(server)) {
            path = path.substring(server.length());
        } else if (path.startsWith("//") || path.matches("^[a-zA-Z][a-zA-Z0-9+.-]*:.*")) {
            return null;
        }
        if (!path.startsWith(articlePrefix) || path.contains("?")) {
            return null;
        }
        String raw = path.substring(articlePrefix.length());
        int hash = raw.indexOf('#');
        if (hash >= 0) {
            raw = raw.substring(0, hash);
        }
        String title = URLDecoder.decode(raw, StandardCharsets.UTF_8).replace('_', ' ').trim();
        // Archivos, categorías y páginas especiales se abren en la wiki original
        if (title.isEmpty() || title.contains(":")) {
            return null;
        }
        return title;
    }

    private String absolute(String server, String url) {
        if (url.startsWith("//")) {
            return "https:" + url;
        }
        try {
            return URI.create(server + "/").resolve(url.startsWith("/") ? url.substring(1) : url).toString();
        } catch (IllegalArgumentException ex) {
            return url;
        }
    }
}
