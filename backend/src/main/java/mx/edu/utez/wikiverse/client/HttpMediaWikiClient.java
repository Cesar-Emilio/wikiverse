package mx.edu.utez.wikiverse.client;

import mx.edu.utez.wikiverse.exception.WikiUnavailableException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
public class HttpMediaWikiClient implements MediaWikiClient {

    // Las wikis piden identificar a los clientes automáticos con un User-Agent descriptivo
    private static final String USER_AGENT = "Wikiverse/0.1 (proyecto escolar; consulta de wikis de videojuegos)";

    private final RestClient http;

    public HttpMediaWikiClient() {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(factory).defaultHeader("User-Agent", USER_AGENT).build();
    }

    @Override
    public SiteInfo siteInfo(String apiUrl) {
        SiteInfoResponse response = get(apiUrl, Map.of(
                "action", "query", "meta", "siteinfo", "siprop", "general"), SiteInfoResponse.class);
        if (response == null || response.query() == null || response.query().general() == null) {
            throw new WikiUnavailableException("La dirección no corresponde a la API de una wiki", false);
        }
        SiteInfoResponse.General general = response.query().general();
        String server = general.server().startsWith("//") ? "https:" + general.server() : general.server();
        return new SiteInfo(general.sitename(), server, general.articlepath(), general.lang());
    }

    @Override
    public List<SearchHit> search(String apiUrl, String query, int limit) {
        SearchResponse response = get(apiUrl, Map.of(
                "action", "query", "list", "search", "srsearch", query,
                "srlimit", String.valueOf(limit), "srprop", "snippet"), SearchResponse.class);
        if (response == null || response.error() != null || response.query() == null) {
            throw new WikiUnavailableException("La wiki no devolvió resultados", false);
        }
        return response.query().search().stream()
                .map(item -> new SearchHit(item.title(), item.snippet()))
                .toList();
    }

    @Override
    public ParsedPage parse(String apiUrl, String title) {
        ParseResponse response = get(apiUrl, Map.of(
                "action", "parse", "page", title, "prop", "text|displaytitle", "redirects", "1",
                "disableeditsection", "1", "disablelimitreport", "1", "disabletoc", "1"), ParseResponse.class);
        if (response == null) {
            throw new WikiUnavailableException("La wiki no respondió", false);
        }
        if (response.error() != null) {
            boolean missing = "missingtitle".equals(response.error().code()) || "invalidtitle".equals(response.error().code());
            throw new WikiUnavailableException("La página no existe en esta wiki", missing);
        }
        ParseResponse.Parse parse = response.parse();
        return new ParsedPage(parse.title(), parse.displaytitle(), parse.text());
    }

    @Override
    public List<String> pageImages(String apiUrl, String query, int limit) {
        PageImagesResponse response = get(apiUrl, Map.of(
                "action", "query", "generator", "search", "gsrsearch", query, "gsrlimit", String.valueOf(limit),
                "prop", "pageimages", "piprop", "thumbnail", "pithumbsize", "640", "redirects", "1"),
                PageImagesResponse.class);
        if (response == null || response.query() == null || response.query().pages() == null) {
            return List.of();
        }
        // El generador no respeta el orden de relevancia: viene en el campo index
        return response.query().pages().stream()
                .filter(page -> page.thumbnail() != null && page.thumbnail().source() != null)
                .sorted(Comparator.comparingInt(PageImagesResponse.Page::index))
                .map(page -> page.thumbnail().source())
                .map(source -> source.startsWith("//") ? "https:" + source : source)
                .filter(source -> source.startsWith("https://"))
                .toList();
    }

    private <T> T get(String apiUrl, Map<String, String> params, Class<T> type) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(apiUrl);
        params.keySet().forEach(key -> builder.queryParam(key, "{" + key + "}"));
        builder.queryParam("format", "json").queryParam("formatversion", "2");
        // encode() antes de expandir codifica por completo los valores (espacios, &, +, acentos)
        URI uri = builder.encode().buildAndExpand(params).toUri();
        try {
            return http.get().uri(uri).retrieve().body(type);
        } catch (RestClientException ex) {
            throw new WikiUnavailableException("La wiki no respondió", ex);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ApiErrorBody(String code, String info) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SiteInfoResponse(Query query) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Query(General general) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record General(String sitename, String server, String articlepath, String lang) {
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SearchResponse(Query query, ApiErrorBody error) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Query(List<Item> search) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Item(String title, String snippet) {
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PageImagesResponse(Query query) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Query(List<Page> pages) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Page(String title, int index, Thumbnail thumbnail) {
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Thumbnail(String source) {
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParseResponse(Parse parse, ApiErrorBody error) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Parse(String title, String displaytitle, String text) {
        }
    }
}
