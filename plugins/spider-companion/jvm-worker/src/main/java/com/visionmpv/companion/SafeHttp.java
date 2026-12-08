package com.visionmpv.companion;

import okhttp3.Dns;
import okhttp3.OkHttpClient;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.net.SocketFactory;

/**
 * SSRF-hardened OkHttpClient for untrusted third-party spiders.
 * Blocks loopback, RFC1918 private networks, link-local, cloud metadata, and CGNAT IPs
 * unless explicitly opted in for automated local unit tests via -Dvision.companion.allowPrivateNet=true.
 */
public final class SafeHttp {
    private static final boolean ALLOW_PRIVATE_FOR_TEST =
            Boolean.parseBoolean(System.getProperty("vision.companion.allowPrivateNet", "false"));

    private static final Dns SAFE_DNS = hostname -> {
        if (!ALLOW_PRIVATE_FOR_TEST && isBlockedHostLiteral(hostname)) {
            throw new UnknownHostException("Blocked private/internal host: " + hostname);
        }
        List<InetAddress> all = Dns.SYSTEM.lookup(hostname);
        if (ALLOW_PRIVATE_FOR_TEST) return all;
        List<InetAddress> safe = new ArrayList<>(all.size());
        for (InetAddress addr : all) {
            if (isBlockedAddress(addr)) {
                throw new UnknownHostException("Blocked private/internal IP for " + hostname + ": " + addr.getHostAddress());
            }
            safe.add(addr);
        }
        if (safe.isEmpty()) throw new UnknownHostException("No public IP resolved for " + hostname);
        return safe;
    };

    /**
     * TCP-layer SSRF guard: OkHttp skips Dns.lookup() for IP literals and redirects to IP literals.
     * Checking inside Socket.connect() unconditionally blocks loopback, private LAN, and metadata IPs.
     */
    private static final SocketFactory SAFE_SOCKET_FACTORY = new SocketFactory() {
        private final SocketFactory delegate = SocketFactory.getDefault();

        private void checkAddr(InetAddress addr) throws IOException {
            if (!ALLOW_PRIVATE_FOR_TEST && isBlockedAddress(addr)) {
                throw new IOException("SSRF blocked private/internal IP: " + (addr == null ? "null" : addr.getHostAddress()));
            }
        }

        @Override
        public Socket createSocket() {
            return new Socket() {
                @Override
                public void connect(SocketAddress endpoint) throws IOException {
                    connect(endpoint, 0);
                }

                @Override
                public void connect(SocketAddress endpoint, int timeout) throws IOException {
                    if (!ALLOW_PRIVATE_FOR_TEST && endpoint instanceof InetSocketAddress isa) {
                        InetAddress addr = isa.getAddress() != null ? isa.getAddress() : InetAddress.getByName(isa.getHostString());
                        checkAddr(addr);
                    }
                    super.connect(endpoint, timeout);
                }
            };
        }

        @Override
        public Socket createSocket(String host, int port) throws IOException {
            if (!ALLOW_PRIVATE_FOR_TEST) checkAddr(InetAddress.getByName(host));
            return delegate.createSocket(host, port);
        }

        @Override
        public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
            if (!ALLOW_PRIVATE_FOR_TEST) checkAddr(InetAddress.getByName(host));
            return delegate.createSocket(host, port, localHost, localPort);
        }

        @Override
        public Socket createSocket(InetAddress host, int port) throws IOException {
            checkAddr(host);
            return delegate.createSocket(host, port);
        }

        @Override
        public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
            checkAddr(address);
            return delegate.createSocket(address, port, localAddress, localPort);
        }
    };

    private static final OkHttpClient SHARED = new OkHttpClient.Builder()
            .dns(SAFE_DNS)
            .socketFactory(SAFE_SOCKET_FACTORY)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build();

    private SafeHttp() {}

    public static OkHttpClient client() {
        return SHARED;
    }

    public static Dns safeDns() {
        return SAFE_DNS;
    }

    public static boolean isBlockedHostLiteral(String host) {
        if (host == null) return true;
        String h = host.trim().toLowerCase();
        if (h.startsWith("[") && h.endsWith("]")) {
            h = h.substring(1, h.length() - 1);
        }
        if (h.isEmpty()
                || h.equals("localhost")
                || h.endsWith(".localhost")
                || h.endsWith(".local")
                || h.equals("metadata.google.internal")) {
            return true;
        }
        if (h.matches("^\\d{1,3}(\\.\\d{1,3}){3}$") || h.contains(":")) {
            try {
                return isBlockedAddress(InetAddress.getByName(h));
            } catch (UnknownHostException e) {
                return true;
            }
        }
        return false;
    }

    public static boolean isBlockedAddress(InetAddress addr) {
        if (addr == null) return true;
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }
        byte[] raw = addr.getAddress();
        if (addr instanceof Inet4Address && raw.length == 4) {
            int b0 = raw[0] & 0xFF;
            int b1 = raw[1] & 0xFF;
            // 0.0.0.0/8, 100.64.0.0/10 (CGNAT), 169.254.0.0/16, 198.18.0.0/15
            if (b0 == 0) return true;
            if (b0 == 100 && (b1 & 0xC0) == 64) return true;
            if (b0 == 169 && b1 == 254) return true;
            if (b0 == 198 && (b1 == 18 || b1 == 19)) return true;
            if (b0 >= 224) return true;
        }
        if (addr instanceof Inet6Address && raw.length == 16) {
            int b0 = raw[0] & 0xFF;
            // fc00::/7 unique local IPv6
            if ((b0 & 0xFE) == 0xFC) return true;
        }
        return false;
    }
}
