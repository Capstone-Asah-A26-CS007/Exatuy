package com.examora.config;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.annotation.WebListener;

/**
 * Mengonfigurasi atribut cookie sesi (JSESSIONID) saat aplikasi start.
 *
 * Perbaikan temuan pentest #47: cookie sesi sebelumnya hanya `HttpOnly` tanpa
 * `Secure` dan `SameSite`. Konfigurasi lewat `SessionCookieConfig` lebih andal
 * daripada atribut context.xml karena dijalankan langsung oleh aplikasi sebelum
 * sesi pertama dibuat (Tomcat menulis cookie sesi lewat jalur internal yang
 * tidak melewati response wrapper filter).
 *
 * Catatan pengujian lokal: bila diakses lewat http://localhost, browser akan
 * menolak cookie `Secure`. Set environment `COOKIE_SECURE=false` untuk dev.
 */
@WebListener
public class SessionCookieConfigListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        boolean secure = !"false".equalsIgnoreCase(System.getenv("COOKIE_SECURE"));
        SessionCookieConfig config = sce.getServletContext().getSessionCookieConfig();
        try {
            config.setHttpOnly(true);
            config.setSecure(secure);
            config.setAttribute("SameSite", "Lax");
        } catch (IllegalStateException alreadyInitialized) {
            // Konteks sudah menginisialisasi cookie config (mis. dari web.xml).
            System.err.println("SessionCookieConfig: tidak dapat diubah — " + alreadyInitialized.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // tidak ada yang dibersihkan
    }
}