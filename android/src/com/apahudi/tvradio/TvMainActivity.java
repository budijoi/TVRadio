package com.apahudi.tvradio;

/**
 * Varian khusus Smart TV: langsung membuka daftar kanal TV, teks lebih besar,
 * layar imersif, dan navigasi remote D-pad (kelas CSS `tv-mode` di halaman).
 *
 * Semua perilaku remote yang lain (panah = pindah fokus, OK = putar,
 * CH+/CH- & panah saat menonton = ganti kanal, BACK = tutup) ditangani
 * script.js saat parameter `tv=1` aktif, jadi halaman web tetap sama
 * dengan versi ponsel.
 */
public class TvMainActivity extends MainActivity {

    private static final String TV_START_URL = "https://appassets.local/tv.html?tv=1";

    @Override
    protected String getStartUrl() {
        return TV_START_URL;
    }

    @Override
    protected boolean isTvUi() {
        return true;
    }
}
