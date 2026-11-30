package com.archive.backend.event.domain;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** The one rule of the web addresses of events and compos: absolute, over HTTP or HTTPS. */
public final class WebAddress {

    private WebAddress() {}

    public static boolean isAbsoluteHttp(String value) {
        try {
            URI uri = new URI(value);
            @Nullable String scheme = uri.getScheme();
            return scheme != null
                    && (scheme.toLowerCase(Locale.ROOT).equals("http")
                            || scheme.toLowerCase(Locale.ROOT).equals("https"))
                    && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
