package mx.edu.utez.wikiverse.wiki;

import java.util.List;

/**
 * Acceso a la API de una wiki basada en MediaWiki (Fandom, wiki.gg y wikis independientes).
 * Todas las operaciones lanzan {@link WikiUnavailableException} si la wiki no responde.
 */
public interface MediaWikiClient {

    SiteInfo siteInfo(String apiUrl);

    List<SearchHit> search(String apiUrl, String query, int limit);

    ParsedPage parse(String apiUrl, String title);

    record SiteInfo(String siteName, String serverUrl, String articlePath, String language) {
    }

    record SearchHit(String title, String snippetHtml) {
    }

    record ParsedPage(String title, String displayTitle, String html) {
    }
}
