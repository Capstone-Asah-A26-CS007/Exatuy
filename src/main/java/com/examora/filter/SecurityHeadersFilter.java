package com.examora.filter;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;

import java.io.IOException;

/**
 * Security Headers Filter - Adds security-related HTTP headers to all responses.
 *
 * Temuan pentest #47 (Insecure Session Cookie) diperbaiki di sini:
 *  - Cookie sesi diberi atribut `Secure` + `SameSite=Lax` ketika request datang
 *    lewat HTTPS (aplikasi berjalan di balik Cloudflare, sehingga origin melihat
 *    HTTP dan protokol asli dibaca dari `X-Forwarded-Proto`).
 *  - Header HSTS dikirim saat HTTPS.
 *  - `HttpOnly` sudah diatur di WEB-INF/web.xml (cookie-config).
 *
 * Penulisan atribut cookie dilakukan lewat response wrapper agar juga berlaku
 * untuk Set-Cookie yang dibuat Tomcat sendiri (JSESSIONID), tanpa memaksa
 * `Secure` saat pengujian lokal via http://localhost.
 */
@WebFilter("/*")
public class SecurityHeadersFilter implements Filter {

    private static final String HSTS = "max-age=31536000; includeSubDomains";

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Initialization
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletResponse httpResponse = (HttpServletResponse) response;
        HttpServletRequest httpRequest = (HttpServletRequest) request;

        boolean https = isHttps(httpRequest);

        // Content Security Policy - Prevents XSS attacks
        httpResponse.setHeader("Content-Security-Policy",
            "default-src 'self'; " +
            "script-src 'self' 'unsafe-inline' 'unsafe-eval' https://cdn.jsdelivr.net https://static.cloudflareinsights.com; " +
            "style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net https://fonts.googleapis.com; " +
            "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com https://fonts.googleapis.com; " +
            "img-src 'self' data: https:; " +
            "connect-src 'self' https://cdn.jsdelivr.net https://fonts.googleapis.com; " +
            "frame-ancestors 'none'; " +
            "base-uri 'self'; " +
            "form-action 'self'");

        // HSTS - hanya ketika koneksi (asli) sudah HTTPS
        if (https) {
            httpResponse.setHeader("Strict-Transport-Security", HSTS);
        }

        // X-Frame-Options - Prevents clickjacking
        httpResponse.setHeader("X-Frame-Options", "DENY");

        // X-Content-Type-Options - Prevents MIME type sniffing
        httpResponse.setHeader("X-Content-Type-Options", "nosniff");

        // X-XSS-Protection - Enables browser XSS filter (legacy but still useful)
        httpResponse.setHeader("X-XSS-Protection", "1; mode=block");

        // Referrer-Policy - Controls referrer information
        httpResponse.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        // Permissions-Policy - Restricts browser features
        httpResponse.setHeader("Permissions-Policy",
            "geolocation=(), " +
            "microphone=(), " +
            "camera=(), " +
            "payment=(), " +
            "usb=()");

        // Cache-Control - Prevents caching of sensitive pages
        String path = httpRequest.getRequestURI();
        if (path.contains("/admin/") || path.contains("/user/") || path.contains("Servlet")) {
            httpResponse.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
            httpResponse.setHeader("Pragma", "no-cache");
            httpResponse.setHeader("Expires", "0");
        }

        chain.doFilter(request, new CookieSecurityWrapper(httpResponse, https));
    }

    /** HTTPS bila TLS diakhiri langsung atau diteruskan proxy/Cloudflare. */
    private boolean isHttps(HttpServletRequest request) {
        if (request.isSecure()) {
            return true;
        }
        String forwarded = request.getHeader("X-Forwarded-Proto");
        if (forwarded != null && forwarded.toLowerCase().contains("https")) {
            return true;
        }
        String cfVisitor = request.getHeader("CF-Visitor");
        return cfVisitor != null && cfVisitor.toLowerCase().contains("https");
    }

    @Override
    public void destroy() {
        // Cleanup
    }

    /**
     * Menambahkan `Secure` (hanya saat HTTPS) dan `SameSite=Lax` pada semua
     * header Set-Cookie, termasuk JSESSIONID yang dibuat container.
     */
    private static class CookieSecurityWrapper extends HttpServletResponseWrapper {

        private final boolean addSecure;

        CookieSecurityWrapper(HttpServletResponse response, boolean addSecure) {
            super(response);
            this.addSecure = addSecure;
        }

        @Override
        public void setHeader(String name, String value) {
            super.setHeader(name, harden(name, value));
        }

        @Override
        public void addHeader(String name, String value) {
            super.addHeader(name, harden(name, value));
        }

        /**
         * Penting: Tomcat menulis JSESSIONID lewat {@code addCookie()}, sehingga
         * atribut harus ditempel pada objek Cookie — bukan hanya pada header.
         */
        @Override
        public void addCookie(jakarta.servlet.http.Cookie cookie) {
            if (cookie != null) {
                if (addSecure) {
                    cookie.setSecure(true);
                }
                try {
                    cookie.setAttribute("SameSite", "Lax");
                } catch (UnsupportedOperationException | IllegalStateException ignored) {
                    // container lama: abaikan, header tetap diperkuat lewat addHeader
                }
            }
            super.addCookie(cookie);
        }

        private String harden(String name, String value) {
            if (value == null || !"Set-Cookie".equalsIgnoreCase(name)) {
                return value;
            }
            String cookie = value;
            String lower = cookie.toLowerCase();
            if (addSecure && !lower.contains("; secure")) {
                cookie = cookie + "; Secure";
                lower = cookie.toLowerCase();
            }
            if (!lower.contains("samesite")) {
                cookie = cookie + "; SameSite=Lax";
            }
            return cookie;
        }
    }
}