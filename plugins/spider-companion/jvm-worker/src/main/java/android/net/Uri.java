package android.net;

import java.io.File;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class Uri {
    public static final Uri EMPTY = new Uri("");

    private final String raw;
    private final String scheme;
    private final String authority;
    private final String host;
    private final int port;
    private final String path;
    private final String query;
    private final String fragment;

    private Uri(String raw) {
        this.raw = raw == null ? "" : raw;
        String s = null, auth = null, h = null, p = "", q = null, f = null;
        int pt = -1;
        try {
            URI u = URI.create(this.raw);
            s = u.getScheme();
            auth = u.getRawAuthority();
            h = u.getHost();
            pt = u.getPort();
            p = u.getPath() != null ? u.getPath() : "";
            q = u.getRawQuery();
            f = u.getFragment();
        } catch (IllegalArgumentException ignored) {
            // Lenient fallback parser for unencoded query chars common in spider URLs
            String work = this.raw;
            int hashIdx = work.indexOf('#');
            if (hashIdx >= 0) {
                f = work.substring(hashIdx + 1);
                work = work.substring(0, hashIdx);
            }
            int qIdx = work.indexOf('?');
            if (qIdx >= 0) {
                q = work.substring(qIdx + 1);
                work = work.substring(0, qIdx);
            }
            int schemeIdx = work.indexOf("://");
            if (schemeIdx > 0) {
                s = work.substring(0, schemeIdx);
                work = work.substring(schemeIdx + 3);
                int slashIdx = work.indexOf('/');
                if (slashIdx >= 0) {
                    auth = work.substring(0, slashIdx);
                    p = work.substring(slashIdx);
                } else {
                    auth = work;
                    p = "";
                }
                int colonIdx = auth.lastIndexOf(':');
                if (colonIdx > 0 && !auth.endsWith("]")) {
                    h = auth.substring(0, colonIdx);
                    try {
                        pt = Integer.parseInt(auth.substring(colonIdx + 1));
                    } catch (NumberFormatException ignorePort) {
                        h = auth;
                    }
                } else {
                    h = auth;
                }
            } else {
                p = work;
            }
        }
        this.scheme = s;
        this.authority = auth;
        this.host = h;
        this.port = pt;
        this.path = p;
        this.query = q;
        this.fragment = f;
    }

    public static Uri parse(String uriString) {
        if (uriString == null) throw new NullPointerException("uriString");
        return new Uri(uriString);
    }

    public static Uri fromFile(File file) {
        if (file == null) throw new NullPointerException("file");
        return new Uri(file.toURI().toString());
    }

    public static String encode(String s) {
        return encode(s, null);
    }

    public static String encode(String s, String allow) {
        if (s == null) return null;
        String encoded = URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
        if (allow != null && !allow.isEmpty()) {
            for (int i = 0; i < allow.length(); i++) {
                char c = allow.charAt(i);
                String hex = URLEncoder.encode(String.valueOf(c), StandardCharsets.UTF_8);
                encoded = encoded.replace(hex, String.valueOf(c));
            }
        }
        return encoded;
    }

    public static String decode(String s) {
        if (s == null) return null;
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return s;
        }
    }

    public String getScheme() { return scheme; }
    public String getAuthority() { return authority != null ? decode(authority) : null; }
    public String getEncodedAuthority() { return authority; }
    public String getHost() { return host; }
    public int getPort() { return port; }
    public String getPath() { return path != null ? decode(path) : null; }
    public String getEncodedPath() { return path; }
    public String getQuery() { return query != null ? decode(query) : null; }
    public String getEncodedQuery() { return query; }
    public String getFragment() { return fragment; }

    public List<String> getPathSegments() {
        if (path == null || path.isEmpty()) return Collections.emptyList();
        List<String> segs = new ArrayList<>();
        for (String part : path.split("/")) {
            if (!part.isEmpty()) segs.add(decode(part));
        }
        return segs;
    }

    public String getLastPathSegment() {
        List<String> segs = getPathSegments();
        return segs.isEmpty() ? null : segs.get(segs.size() - 1);
    }

    public List<String> getQueryParameters(String key) {
        if (query == null || query.isEmpty() || key == null) return Collections.emptyList();
        List<String> values = new ArrayList<>();
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String k = eq >= 0 ? decode(pair.substring(0, eq)) : decode(pair);
            String v = eq >= 0 ? decode(pair.substring(eq + 1)) : "";
            if (key.equals(k)) values.add(v);
        }
        return values;
    }

    public String getQueryParameter(String key) {
        List<String> vals = getQueryParameters(key);
        return vals.isEmpty() ? null : vals.get(0);
    }

    public Set<String> getQueryParameterNames() {
        if (query == null || query.isEmpty()) return Collections.emptySet();
        Set<String> names = new LinkedHashSet<>();
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            names.add(eq >= 0 ? decode(pair.substring(0, eq)) : decode(pair));
        }
        return Collections.unmodifiableSet(names);
    }

    public Builder buildUpon() {
        Builder b = new Builder();
        b.scheme = this.scheme;
        b.authority = this.authority;
        b.path = this.path != null ? this.path : "";
        if (this.query != null && !this.query.isEmpty()) {
            for (String pair : this.query.split("&")) {
                if (pair.isEmpty()) continue;
                int eq = pair.indexOf('=');
                if (eq >= 0) {
                    b.params.add(new String[]{decode(pair.substring(0, eq)), decode(pair.substring(eq + 1))});
                } else {
                    b.params.add(new String[]{decode(pair), ""});
                }
            }
        }
        b.fragment = this.fragment;
        return b;
    }

    @Override
    public String toString() { return raw; }

    @Override
    public boolean equals(Object o) {
        return (o instanceof Uri other) && Objects.equals(raw, other.raw);
    }

    @Override
    public int hashCode() { return Objects.hashCode(raw); }

    public static final class Builder {
        private String scheme;
        private String authority;
        private String path = "";
        private final List<String[]> params = new ArrayList<>();
        private String fragment;

        public Builder scheme(String scheme) { this.scheme = scheme; return this; }
        public Builder authority(String authority) { this.authority = authority; return this; }
        public Builder encodedAuthority(String authority) { this.authority = authority; return this; }
        public Builder path(String path) { this.path = path == null ? "" : path; return this; }
        public Builder encodedPath(String path) { this.path = path == null ? "" : path; return this; }
        public Builder appendPath(String segment) {
            if (segment == null) return this;
            String enc = encode(segment);
            if (path.isEmpty() || !path.endsWith("/")) path += "/";
            path += enc;
            return this;
        }
        public Builder appendEncodedPath(String segment) {
            if (segment == null) return this;
            if (path.isEmpty() || !path.endsWith("/")) path += "/";
            path += segment;
            return this;
        }
        public Builder appendQueryParameter(String key, String value) {
            params.add(new String[]{key == null ? "" : key, value == null ? "" : value});
            return this;
        }
        public Builder clearQuery() { params.clear(); return this; }
        public Builder fragment(String fragment) { this.fragment = fragment; return this; }

        public Uri build() {
            StringBuilder sb = new StringBuilder();
            if (scheme != null && !scheme.isEmpty()) {
                sb.append(scheme).append(':');
            }
            if (authority != null) {
                sb.append("//").append(authority);
            }
            if (path != null && !path.isEmpty()) {
                if (authority != null && !path.startsWith("/")) sb.append('/');
                sb.append(path);
            }
            if (!params.isEmpty()) {
                sb.append('?');
                for (int i = 0; i < params.size(); i++) {
                    if (i > 0) sb.append('&');
                    sb.append(encode(params.get(i)[0])).append('=').append(encode(params.get(i)[1]));
                }
            }
            if (fragment != null && !fragment.isEmpty()) {
                sb.append('#').append(encode(fragment));
            }
            return new Uri(sb.toString());
        }

        @Override
        public String toString() { return build().toString(); }
    }
}
