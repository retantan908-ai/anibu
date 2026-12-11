package com.anibu.app;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(11, 9, 18);
    private static final int PANEL = Color.rgb(27, 22, 40);
    private static final int PANEL_2 = Color.rgb(38, 31, 55);
    private static final int PURPLE = Color.rgb(185, 155, 255);
    private static final int MUTED = Color.rgb(171, 164, 188);
    private final ApiClient api = new ApiClient();
    private final ArrayList<Anime> catalog = new ArrayList<>();
    private final ArrayList<Genre> genres = new ArrayList<>();
    private LinearLayout root;
    private LinearLayout content;
    private TextView pageTitle;
    private String currentScreen = "home";
    private int genrePage = 1;
    private String currentGenre = "";
    private String currentGenreTitle = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        showShell();
        showHome();
        loadCatalog();
        loadGenres();
    }

    private void showShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setPadding(dp(20), dp(18), dp(20), dp(12));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView brand = text("ANIBU", 21, Color.WHITE, true);
        brand.setLetterSpacing(0.10f);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));

        TextView status = text("ANIME • COMMUNITY", 10, PURPLE, true);
        status.setPadding(dp(10), dp(7), dp(10), dp(7));
        status.setBackground(round(PANEL_2, 18, 0, Color.TRANSPARENT));
        header.addView(status);
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(4), dp(18), dp(22));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(7), dp(8), dp(7), dp(8));
        nav.setBackground(round(0xEE211B30, 28, 1, 0x665B4B78));
        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, dp(66));
        navParams.setMargins(dp(14), dp(3), dp(14), dp(12));
        root.addView(nav, navParams);

        addNavItem(nav, "⌂", "Home", "home", false);
        addNavItem(nav, "⌕", "Explore", "explore", false);
        addNavItem(nav, "✦", "", "more", true);
        addNavItem(nav, "◌", "Chat", "chat", false);
        addNavItem(nav, "◉", "Profile", "profile", false);
    }

    private void addNavItem(LinearLayout nav, String symbol, String label, String screen, boolean center) {
        LinearLayout item = new LinearLayout(this);
        item.setGravity(Gravity.CENTER);
        item.setOrientation(LinearLayout.VERTICAL);
        if (center) {
            TextView icon = text(symbol, 25, Color.WHITE, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(round(0xFF8D62E8, 19, 1, 0xFFCFB9FF));
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(43), dp(43));
            item.addView(icon, iconParams);
        } else {
            TextView icon = text(symbol, 20, PURPLE, true);
            item.addView(icon);
            TextView title = text(label, 10, MUTED, false);
            item.addView(title);
        }
        item.setOnClickListener(v -> {
            if ("home".equals(screen)) showHome();
            else if ("explore".equals(screen)) showExplore();
            else if ("more".equals(screen)) showMore();
            else if ("chat".equals(screen)) showPlaceholder("Chat", "Fitur chat akan dihubungkan setelah backend komunitas Anibu disiapkan.");
            else showPlaceholder("Profile", "Login dan profil pengguna memerlukan konfigurasi Firebase. Belum ada akun demo yang dibuat.");
        });
        nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private void showHome() {
        currentScreen = "home";
        content.removeAllViews();
        addText("Temukan cerita berikutnya.", 25, Color.WHITE, true);
        addText("Katalog anime diperbarui dari API.", 13, MUTED, false);
        addSpacer(18);
        EditText search = searchBox("Cari dari katalog yang sudah dimuat...");
        content.addView(search);
        addSpacer(18);
        sectionTitle("Jelajahi genre");
        addGenreStrip(content);
        addSpacer(18);
        sectionTitle("Semua anime");
        if (catalog.isEmpty()) {
            addLoadingCard("Mengambil katalog anime…");
        } else {
            renderAnimeList(catalog, content);
        }
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                content.removeViews(content.indexOfChild(search) + 2, Math.max(0, content.getChildCount() - (content.indexOfChild(search) + 2)));
                sectionTitle("Hasil pencarian");
                ArrayList<Anime> filtered = new ArrayList<>();
                String q = s.toString().toLowerCase(Locale.ROOT).trim();
                for (Anime anime : catalog) {
                    if (anime.title.toLowerCase(Locale.ROOT).contains(q)) filtered.add(anime);
                }
                if (q.isEmpty()) filtered.addAll(catalog);
                renderAnimeList(filtered, content);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void loadCatalog() {
        api.get("/anime/stream/list", (json, error) -> {
            if (error != null || json == null) {
                if ("home".equals(currentScreen) && catalog.isEmpty()) {
                    content.removeAllViews();
                    addText("Katalog belum bisa dimuat", 20, Color.WHITE, true);
                    addText("Periksa koneksi atau alamat API. Kamu masih bisa mencoba halaman Explore.", 13, MUTED, false);
                    addButton("Buka Explore", () -> showExplore());
                }
                return;
            }
            catalog.clear();
            Set<String> seen = new HashSet<>();
            JSONObject data = json.optJSONObject("data");
            if (data != null) {
                addAnimeArray(data.optJSONArray("animeList"), seen);
                addAnimeArray(data.optJSONArray("list"), seen);
                JSONObject ongoing = data.optJSONObject("ongoing");
                JSONObject completed = data.optJSONObject("completed");
                if (ongoing != null) addAnimeArray(ongoing.optJSONArray("animeList"), seen);
                if (completed != null) addAnimeArray(completed.optJSONArray("animeList"), seen);
            }
            addAnimeArray(json.optJSONArray("data"), seen);
            if ("home".equals(currentScreen)) showHome();
        });
    }

    private void loadGenres() {
        api.get("/anime/stream/genres", (json, error) -> {
            if (error != null || json == null) return;
            genres.clear();
            JSONArray array = json.optJSONArray("data");
            if (array == null) return;
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) continue;
                Genre genre = Genre.fromJson(item);
                if (!genre.title.isEmpty() && !genre.slug.isEmpty() && isAllowedGenre(genre.slug)) {
                    genres.add(genre);
                }
            }
            if ("home".equals(currentScreen)) showHome();
            else if ("explore".equals(currentScreen)) showExplore();
        });
    }

    private void addAnimeArray(JSONArray array, Set<String> seen) {
        if (array == null) return;
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) continue;
            Anime anime = Anime.fromJson(item);
            if (anime.title.isEmpty() || anime.slug.isEmpty()) continue;
            if (seen.add(anime.slug)) catalog.add(anime);
        }
    }

    private void showExplore() {
        currentScreen = "explore";
        content.removeAllViews();
        addText("Explore", 26, Color.WHITE, true);
        addText("Pilih genre untuk menemukan anime.", 13, MUTED, false);
        addSpacer(16);
        EditText search = searchBox("Cari genre...");
        content.addView(search);
        addSpacer(14);
        LinearLayout genreContainer = new LinearLayout(this);
        genreContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(genreContainer);
        renderGenres(genreContainer, "");
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderGenres(genreContainer, s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        addSpacer(12);
        addButton("Lihat semua anime A–Z", () -> {
            if (catalog.isEmpty()) loadCatalog();
            else {
                content.removeAllViews();
                addText("Semua anime", 24, Color.WHITE, true);
                renderAnimeList(catalog, content);
            }
        });
        if (genres.isEmpty()) addLoadingCard("Mengambil daftar genre…");
    }

    private void renderGenres(LinearLayout target, String query) {
        target.removeAllViews();
        String q = query.toLowerCase(Locale.ROOT).trim();
        int count = 0;
        for (Genre genre : genres) {
            if (!genre.title.toLowerCase(Locale.ROOT).contains(q)) continue;
            TextView chip = text(genre.title + "  ›", 14, Color.WHITE, true);
            chip.setPadding(dp(15), dp(12), dp(15), dp(12));
            chip.setBackground(round(PANEL, 15, 1, 0x665B4B78));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.bottomMargin = dp(8);
            target.addView(chip, params);
            chip.setOnClickListener(v -> loadGenre(genre, 1, false));
            count++;
        }
        if (count == 0 && !genres.isEmpty()) {
            TextView empty = text("Genre tidak ditemukan.", 13, MUTED, false);
            target.addView(empty);
        }
    }

    private void addGenreStrip(LinearLayout target) {
        if (genres.isEmpty()) {
            addLoadingCard("Daftar genre sedang dimuat…");
            return;
        }
        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int shown = Math.min(12, genres.size());
        for (int i = 0; i < shown; i++) {
            Genre genre = genres.get(i);
            TextView chip = text(genre.title, 12, Color.WHITE, true);
            chip.setPadding(dp(13), dp(10), dp(13), dp(10));
            chip.setBackground(round(PANEL_2, 18, 1, 0x665B4B78));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = dp(8);
            row.addView(chip, p);
            chip.setOnClickListener(v -> loadGenre(genre, 1, false));
        }
        horizontal.addView(row);
        target.addView(horizontal);
    }

    private void loadGenre(Genre genre, int page, boolean append) {
        currentScreen = "genre";
        currentGenre = genre.slug;
        currentGenreTitle = genre.title;
        genrePage = page;
        if (!append) {
            content.removeAllViews();
            addButton("‹  Kembali ke Explore", () -> showExplore());
            addSpacer(12);
            addText(genre.title, 25, Color.WHITE, true);
            addText("Halaman " + page, 12, MUTED, false);
            addSpacer(12);
            addLoadingCard("Memuat anime…");
        }
        String path = "/anime/stream/genres/" + genre.slug + "/" + page;
        api.get(path, (json, error) -> {
            if (!"genre".equals(currentScreen)) return;
            if (error != null || json == null) {
                content.removeAllViews();
                addButton("‹  Kembali", () -> showExplore());
                addText("Genre gagal dimuat", 19, Color.WHITE, true);
                addText("API tidak merespons. Coba lagi saat koneksi tersedia.", 13, MUTED, false);
                return;
            }
            ArrayList<Anime> results = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            JSONArray array = json.optJSONArray("data");
            addAnimeArrayTo(results, array, seen);
            content.removeAllViews();
            addButton("‹  Kembali ke Explore", () -> showExplore());
            addSpacer(12);
            addText(currentGenreTitle, 25, Color.WHITE, true);
            addText("Halaman " + page, 12, MUTED, false);
            addSpacer(12);
            if (results.isEmpty()) addText("Belum ada hasil pada halaman ini.", 13, MUTED, false);
            else renderAnimeList(results, content);
            addSpacer(10);
            addButton("Muat halaman berikutnya", () -> loadGenre(genre, page + 1, true));
        });
    }

    private void addAnimeArrayTo(ArrayList<Anime> target, JSONArray array, Set<String> seen) {
        if (array == null) return;
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) continue;
            Anime anime = Anime.fromJson(item);
            if (!anime.title.isEmpty() && !anime.slug.isEmpty() && seen.add(anime.slug)) target.add(anime);
        }
    }

    private void renderAnimeList(ArrayList<Anime> items, LinearLayout target) {
        if (items.isEmpty()) {
            addText("Belum ada data anime.", 13, MUTED, false);
            return;
        }
        for (Anime anime : items) {
            LinearLayout card = new LinearLayout(this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setPadding(dp(10), dp(10), dp(10), dp(10));
            card.setBackground(round(PANEL, 17, 1, 0x553F3458));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = dp(9);
            target.addView(card, cardParams);

            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            poster.setBackground(round(PANEL_2, 10, 0, Color.TRANSPARENT));
            card.addView(poster, new LinearLayout.LayoutParams(dp(72), dp(98)));
            if (!anime.poster.isEmpty()) {
                poster.setTag(anime.poster);
                api.loadImage(anime.poster, bitmap -> {
                    if (bitmap != null && anime.poster.equals(poster.getTag())) poster.setImageBitmap(bitmap);
                });
            }

            LinearLayout textBox = new LinearLayout(this);
            textBox.setOrientation(LinearLayout.VERTICAL);
            textBox.setPadding(dp(12), 0, 0, 0);
            card.addView(textBox, new LinearLayout.LayoutParams(0, -2, 1));
            TextView title = text(anime.title, 14, Color.WHITE, true);
            title.setMaxLines(3);
            textBox.addView(title);
            String meta = joinMeta(anime.type, anime.status);
            if (!meta.isEmpty()) {
                TextView info = text(meta, 11, MUTED, false);
                info.setPadding(0, dp(6), 0, 0);
                textBox.addView(info);
            }
            TextView open = text("Lihat detail  ›", 12, PURPLE, true);
            open.setPadding(0, dp(9), 0, 0);
            textBox.addView(open);
            card.setOnClickListener(v -> openDetail(anime.slug));
        }
    }

    private String joinMeta(String type, String status) {
        if (type.isEmpty()) return status;
        if (status.isEmpty()) return type;
        return type + "  •  " + status;
    }

    private void openDetail(String slug) {
        currentScreen = "detail";
        content.removeAllViews();
        addButton("‹  Kembali", () -> showExplore());
        addSpacer(12);
        addLoadingCard("Mengambil detail anime…");
        String safeSlug = URLEncoder.encode(slug, StandardCharsets.UTF_8).replace("+", "%20");
        api.get("/anime/stream/anime/" + safeSlug, (json, error) -> {
            if (!"detail".equals(currentScreen)) return;
            content.removeAllViews();
            addButton("‹  Kembali", () -> showExplore());
            if (error != null || json == null) {
                addText("Detail gagal dimuat", 20, Color.WHITE, true);
                addText("Periksa koneksi lalu coba kembali.", 13, MUTED, false);
                return;
            }
            JSONObject data = json.optJSONObject("data");
            if (data == null) data = json;
            String title = data.optString("title", "Detail anime");
            String posterUrl = data.optString("poster", "");
            String synopsis = data.optString("synopsis", "");
            JSONArray genreArray = data.optJSONArray("genres");
            boolean restricted = false;
            ArrayList<String> safeGenres = new ArrayList<>();
            if (genreArray != null) {
                for (int i = 0; i < genreArray.length(); i++) {
                    String genre = genreArray.optString(i, "");
                    if (!isAllowedGenre(genre.toLowerCase(Locale.ROOT).replace(" ", "-"))) restricted = true;
                    else safeGenres.add(genre);
                }
            }
            addSpacer(12);
            TextView heading = text(title, 23, Color.WHITE, true);
            content.addView(heading);
            addSpacer(10);
            if (!posterUrl.isEmpty()) {
                ImageView poster = new ImageView(this);
                poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
                content.addView(poster, new LinearLayout.LayoutParams(dp(132), dp(184)));
                api.loadImage(posterUrl, bitmap -> { if (bitmap != null) poster.setImageBitmap(bitmap); });
            }
            addSpacer(12);
            sectionTitle("Genre");
            if (safeGenres.isEmpty()) addText("Belum ada informasi genre.", 12, MUTED, false);
            else addText(android.text.TextUtils.join("  •  ", safeGenres), 12, MUTED, false);
            addSpacer(12);
            sectionTitle("Sinopsis");
            addText(synopsis.isEmpty() ? "Sinopsis belum tersedia." : synopsis, 13, MUTED, false);
            addSpacer(16);
            sectionTitle("Daftar episode");
            if (restricted) {
                addText("Daftar episode disembunyikan karena metadata anime memuat kategori yang dibatasi untuk pengalaman remaja.", 13, MUTED, false);
                return;
            }
            JSONArray episodes = data.optJSONArray("episodes");
            if (episodes == null || episodes.length() == 0) {
                addText("Daftar episode belum tersedia.", 13, MUTED, false);
                return;
            }
            for (int i = 0; i < episodes.length(); i++) {
                JSONObject episode = episodes.optJSONObject(i);
                if (episode == null) continue;
                String episodeTitle = episode.optString("eps_title", "Episode " + (i + 1));
                String episodeSlug = episode.optString("eps_slug", "");
                if (episodeSlug.isEmpty()) continue;
                TextView episodeRow = text("▶   " + episodeTitle, 13, Color.WHITE, true);
                episodeRow.setPadding(dp(14), dp(14), dp(14), dp(14));
                episodeRow.setBackground(round(PANEL, 13, 1, 0x553F3458));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
                p.bottomMargin = dp(7);
                content.addView(episodeRow, p);
                episodeRow.setOnClickListener(v -> Toast.makeText(this,
                        "Pemutar belum diaktifkan. Anibu hanya akan memutar video dari sumber yang memiliki izin pemutaran pihak ketiga.",
                        Toast.LENGTH_LONG).show());
            }
        });
    }

    private boolean isAllowedGenre(String slug) {
        String normalized = slug == null ? "" : slug.toLowerCase(Locale.ROOT).trim();
        return !(normalized.equals("ecchi") || normalized.equals("echhi")
                || normalized.equals("erotica") || normalized.equals("gore")
                || normalized.equals("magical-sex-shift"));
    }

    private void showMore() {
        showPlaceholder("Anibu", "Pusat fitur Anibu. Achievement, Anime Collection, Clan, Creator Studio, dan fitur komunitas akan ditambahkan setelah backend serta aturan keamanannya siap.");
    }

    private void showPlaceholder(String title, String message) {
        currentScreen = "placeholder";
        content.removeAllViews();
        addText(title, 26, Color.WHITE, true);
        addSpacer(8);
        addText(message, 14, MUTED, false);
        addSpacer(18);
        addButton("Kembali ke Home", () -> showHome());
    }

    private EditText searchBox(String hint) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(MUTED);
        input.setTextSize(13);
        input.setHint(hint);
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        input.setBackground(round(PANEL, 15, 1, 0x665B4B78));
        return input;
    }

    private void sectionTitle(String value) {
        addText(value, 16, Color.WHITE, true);
    }

    private void addText(String value, int size, int color, boolean bold) {
        TextView view = text(value, size, color, bold);
        content.addView(view);
        LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) view.getLayoutParams();
        p.bottomMargin = dp(5);
        view.setLayoutParams(p);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private void addButton(String label, Runnable action) {
        TextView button = text(label, 13, Color.WHITE, true);
        button.setPadding(dp(14), dp(12), dp(14), dp(12));
        button.setBackground(round(PANEL_2, 14, 1, 0x665B4B78));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(8);
        content.addView(button, p);
        button.setOnClickListener(v -> action.run());
    }

    private void addLoadingCard(String label) {
        TextView card = text(label, 13, MUTED, false);
        card.setPadding(dp(15), dp(18), dp(15), dp(18));
        card.setBackground(round(PANEL, 15, 1, 0x553F3458));
        content.addView(card, new LinearLayout.LayoutParams(-1, -2));
    }

    private void addSpacer(int height) {
        View spacer = new View(this);
        content.addView(spacer, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private GradientDrawable round(int color, int radius, int stroke, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke > 0) drawable.setStroke(dp(stroke), strokeColor);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
