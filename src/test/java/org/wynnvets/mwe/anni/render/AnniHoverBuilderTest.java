package org.wynnvets.mwe.anni.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import org.junit.jupiter.api.Test;

/**
 * Pins which URLs of a snapshot {@link AnniHoverBuilder#safeOpenUrl} makes a click of: web links,
 * and the docs in place of anything else the computer would open.
 */
class AnniHoverBuilderTest {

    private static URI clicked(String raw) {
        return AnniHoverBuilder.safeOpenUrl(raw).uri();
    }

    @Test
    void aWebLinkIsKept() {
        for (String url :
                new String[] {
                    "https://www.wynnvets.org/docs/guild/anni/#primary-dps",
                    "http://localhost:8000/",
                    "HTTPS://www.wynnvets.org/"
                }) {
            assertEquals(URI.create(url), clicked(url));
        }
    }

    @Test
    void anythingElseOpensTheDocs() {
        for (String url :
                new String[] {
                    "file:///C:/Windows/System32/calc.exe",
                    "steam://run/1",
                    "discord://-/channels/1",
                    "javascript:alert(1)",
                    "www.wynnvets.org",
                    "not a url",
                    "",
                    null
                }) {
            assertEquals(
                    URI.create(AnniHoverBuilder.DOCS_ANNI_BASE), clicked(url), String.valueOf(url));
        }
    }
}
