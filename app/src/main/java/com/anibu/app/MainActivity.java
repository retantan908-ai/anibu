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
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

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
        root.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF090711, 0xFF17102B, 0xFF080611}));
        setContentView(root);

        LinearLayout header = new LinearLayout(this);
        header.setPadding(dp(20), dp(15), dp(18), dp(12));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout brandBox = new LinearLayout(this);
        brandBox.setOrientation(LinearLayout.VERTICAL);
        LinearLayout brandLine = new LinearLayout(this);
        brandLine.setGravity(Gravity.CENTER_VERTICAL);
        CrownMarkView brandMark = new CrownMarkView(this);
        brandLine.addView(brandMark, new LinearLayout.LayoutParams(dp(30), dp(25)));
        TextView brand = text("ANIBU", 25, 0xFFE9D9FF, true);
        brand.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams brandTextParams = new LinearLayout.LayoutParams(-2, -2);
        brandTextParams.leftMargin = dp(6);
        brandLine.addView(brand, brandTextParams);
        brandBox.addView(brandLine);
        TextView tagline = text("Anime • Friends • More", 10, 0xFFC5B4E5, false);
        brandBox.addView(tagline);
        header.addView(brandBox, new LinearLayout.LayoutParams(0, -2, 1));
        TextView search = text("⌕", 27, Color.WHITE, false);
        search.setGravity(Gravity.CENTER);
        search.setBackground(round(0xAA211A35, 30, 1, 0x665F4B91));
        header.addView(search, new LinearLayout.LayoutParams(dp(46), dp(46)));
        search.setOnClickListener(v -> showExplore());
        TextView bell = text("♧", 23, Color.WHITE, false);
        bell.setGravity(Gravity.CENTER);
        bell.setBackground(round(0xAA211A35, 30, 1, 0x665F4B91));
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(46), dp(46));
        bp.leftMargin = dp(10);
        header.addView(bell, bp);
        bell.setOnClickListener(v -> showPlaceholder("Notifikasi", "Notifikasi akan aktif setelah akun Anibu dan backend komunitas tersedia."));
        FrameLayout avatar = new FrameLayout(this);
        avatar.setBackground(round(0xFF6E39C9, 30, 2, 0xFFD9BCFF));
        avatar.addView(new ProfileAvatarView(this), new FrameLayout.LayoutParams(-1,-1));
        CrownMarkView crownBadge = new CrownMarkView(this);
        avatar.addView(crownBadge,new FrameLayout.LayoutParams(dp(17),dp(14),Gravity.END|Gravity.BOTTOM));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(46), dp(46));
        ap.leftMargin = dp(10);
        header.addView(avatar, ap);
        avatar.setOnClickListener(v -> startActivity(new android.content.Intent(this, AuthActivity.class)));
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(5), dp(16), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(8), dp(7), dp(8), dp(7));
        nav.setBackground(round(0xE9161222, 30, 1, 0x997D62B4));
        nav.setElevation(dp(12));
        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, dp(70));
        navParams.setMargins(dp(12), dp(3), dp(12), dp(12));
        root.addView(nav, navParams);
        addNavItem(nav, "⌂", "Beranda", "home", false);
        addNavItem(nav, "◇", "Explore", "explore", false);
        addNavItem(nav, "✦", "", "more", true);
        addNavItem(nav, "☏", "Chat", "chat", false);
        addNavItem(nav, "♙", "Profil", "profile", false);
    }

    private void addNavItem(LinearLayout nav, String symbol, String label, String screen, boolean center) {
        LinearLayout item = new LinearLayout(this);
        item.setGravity(Gravity.CENTER);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setPadding(dp(2), dp(2), dp(2), dp(2));
        boolean selected = screen.equals(currentScreen);
        if (center) {
            TextView icon = text("✦", 25, Color.WHITE, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(round(0xFF783CE0, 22, 1, 0xFFE1C7FF));
            icon.setElevation(dp(7));
            item.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(44)));
        } else {
            TextView icon = text(symbol, 21, selected ? 0xFFFFFFFF : 0xFFC8B8E5, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(round(selected ? 0x667B4BC0 : 0x001C172B, 18, selected ? 1 : 0,
                    selected ? 0x887D5AB5 : 0x001C172B));
            item.addView(icon, new LinearLayout.LayoutParams(dp(48), dp(34)));
            TextView title = text(label, 9, selected ? 0xFFFFFFFF : 0xFFB8ADC9, selected);
            title.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, dp(18));
            titleParams.topMargin = dp(2);
            item.addView(title, titleParams);
        }
        item.setOnClickListener(v -> {
            if ("home".equals(screen)) showHome();
            else if ("explore".equals(screen)) showExplore();
            else if ("more".equals(screen)) showMore();
            else if ("chat".equals(screen)) showPlaceholder("Global Chat", "Chat komunitas akan aktif setelah backend Anibu disiapkan.");
            else startActivity(new android.content.Intent(this, AuthActivity.class));
        });
        nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private void showHome() {
        currentScreen = "home";
        content.removeAllViews();

        LinearLayout profile = glassCard();
        profile.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout profileTop = new LinearLayout(this);
        profileTop.setGravity(Gravity.CENTER_VERTICAL);
        profileTop.setOrientation(LinearLayout.HORIZONTAL);
        FrameLayout avatar = new FrameLayout(this);
        avatar.setBackground(round(0xFF54249D, 50, 2, 0xFFD8B9FF));
        avatar.addView(new ProfileAvatarView(this),new FrameLayout.LayoutParams(-1,-1));
        CrownMarkView crownBadge = new CrownMarkView(this);
        avatar.addView(crownBadge,new FrameLayout.LayoutParams(dp(21),dp(17),Gravity.END|Gravity.BOTTOM));
        profileTop.addView(avatar, new LinearLayout.LayoutParams(dp(68), dp(68)));
        LinearLayout user = new LinearLayout(this);
        user.setOrientation(LinearLayout.VERTICAL);
        user.setPadding(dp(12), 0, 0, 0);
        TextView login = text("Selamat datang di Anibu", 16, Color.WHITE, true);
        user.addView(login);
        user.addView(text("Buat profil • Gabung komunitas", 11, 0xFFCBBBE4, false));
        profileTop.addView(user, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = text("›", 30, PURPLE, true);
        profileTop.addView(arrow);
        profile.addView(profileTop);
        addSpacer(12, profile);
        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        addStat(stats, "✦", "EXP", "0");
        addStat(stats, "◉", "Anicoin", "0");
        addStat(stats, "✧", "Collection", "0");
        profile.addView(stats);
        addCardToContent(profile);

        addSpacer(15);
        FrameLayout heroFrame = new FrameLayout(this);
        heroFrame.setBackground(round(0xFF281247,22,1,0x886E55A4));
        heroFrame.setMinimumHeight(dp(185));
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18),dp(18),dp(18),dp(18));
        hero.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xEE32145B,0xDD17102B,0xAA40206C}));
        heroFrame.addView(hero,new FrameLayout.LayoutParams(-1,-1));
        ProfileAvatarView heroArt=new ProfileAvatarView(this);
        FrameLayout.LayoutParams artParams=new FrameLayout.LayoutParams(dp(142),dp(168),Gravity.END|Gravity.CENTER_VERTICAL);
        artParams.rightMargin=dp(4);heroFrame.addView(heroArt,artParams);
        hero.addView(text("WELCOME TO", 11, 0xFFE4D5FF, true));
        LinearLayout heroBrand = new LinearLayout(this);
        heroBrand.setGravity(Gravity.CENTER_VERTICAL);
        heroBrand.addView(text("ANIBU", 29, 0xFFD6B5FF, true));
        CrownMarkView heroCrown = new CrownMarkView(this);
        LinearLayout.LayoutParams heroCrownParams = new LinearLayout.LayoutParams(dp(31), dp(25));
        heroCrownParams.leftMargin = dp(8);
        heroBrand.addView(heroCrown, heroCrownParams);
        hero.addView(heroBrand);
        hero.addView(text("Your Ultimate Anime Hub", 13, Color.WHITE, false));
        addSpacer(12, hero);
        TextView explore = text("Explore Now   →", 12, Color.WHITE, true);
        explore.setPadding(dp(14), dp(10), dp(14), dp(10));
        explore.setBackground(round(0xFF843BEA, 22, 1, 0xFFCFAEFF));
        hero.addView(explore, new LinearLayout.LayoutParams(-2, -2));
        explore.setOnClickListener(v -> showExplore());
        addCardToContent(heroFrame);

        addSpacer(18);
        sectionTitle("✦  Trending Anime");
        addText("Pilihan dari katalog anime", 11, MUTED, false);
        if (catalog.isEmpty()) addLoadingCard("Mengambil katalog anime…");
        else renderTrending(catalog);
        addSpacer(16);

        LinearLayout lower = new LinearLayout(this);
        lower.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout clan = glassCard();
        clan.setPadding(dp(12), dp(13), dp(12), dp(13));
        clan.addView(text("ANIBU  •  Clan Teratas", 13, Color.WHITE, true));
        addSpacer(10, clan);
        clan.addView(text("Fitur Clan", 16, 0xFFD7B7FF, true));
        clan.addView(text("Buat clan, undang teman, dan kumpulkan kontribusi bersama.", 10, MUTED, false));
        TextView clanOpen=text("Segera hadir  ›",11,PURPLE,true); clan.addView(clanOpen);
        clanOpen.setOnClickListener(v -> showMore());
        LinearLayout chat = glassCard();
        chat.setPadding(dp(12), dp(13), dp(12), dp(13));
        chat.addView(text("☏  Global Chat", 13, Color.WHITE, true));
        addSpacer(10, chat);
        chat.addView(text("Komunitas Anibu", 15, 0xFFD7B7FF, true));
        chat.addView(text("Diskusi anime dan ngobrol bersama pengguna lain.", 10, MUTED, false));
        TextView chatOpen=text("Segera hadir  ›",11,PURPLE,true); chat.addView(chatOpen);
        chatOpen.setOnClickListener(v -> showPlaceholder("Global Chat", "Chat komunitas akan aktif setelah backend disiapkan."));
        lower.addView(clan,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams cp=(LinearLayout.LayoutParams)clan.getLayoutParams(); cp.rightMargin=dp(7); clan.setLayoutParams(cp);
        lower.addView(chat,new LinearLayout.LayoutParams(0,-2,1));
        addCardToContent(lower);
    }

    private LinearLayout glassCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(0xD9211A35, 22, 1, 0x886E55A4));
        card.setElevation(dp(5));
        return card;
    }

    private void addCardToContent(View view) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(3);
        content.addView(view, p);
    }

    private void addSpacer(int height, LinearLayout target) {
        View spacer = new View(this);
        target.addView(spacer, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private void addStat(LinearLayout row, String icon, String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(9), dp(5), dp(9));
        box.setBackground(round(0xAA302447, 15, 1, 0x554F3C70));
        box.addView(text(icon + "  " + label, 10, 0xFFE3D5FF, true));
        box.addView(text(value, 17, Color.WHITE, true));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), 0, dp(3), 0);
        row.addView(box, p);
    }

    private void renderTrending(ArrayList<Anime> items) {
        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int count = Math.min(12, items.size());
        for (int i = 0; i < count; i++) {
            Anime anime = items.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(5), dp(5), dp(5), dp(8));
            card.setBackground(round(0xDD211A35, 17, 1, 0x995F4A91));
            ImageView poster = new ImageView(this);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            card.addView(poster, new LinearLayout.LayoutParams(dp(112), dp(145)));
            if (!anime.poster.isEmpty()) {
                poster.setTag(anime.poster);
                api.loadImage(anime.poster, bitmap -> {
                    if (bitmap != null && anime.poster.equals(poster.getTag())) poster.setImageBitmap(bitmap);
                });
            }
            TextView title = text(anime.title, 11, Color.WHITE, true);
            title.setMaxLines(2);
            title.setPadding(dp(4), dp(6), dp(4), 0);
            card.addView(title);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.rightMargin = dp(9);
            row.addView(card, p);
            card.setOnClickListener(v -> openDetail(anime.slug));
        }
        horizontal.addView(row);
        content.addView(horizontal, new LinearLayout.LayoutParams(-1, -2));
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
        String safeSlug = slug.replaceAll("[^A-Za-z0-9._~-]", "");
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
                episodeRow.setOnClickListener(v -> {
                    android.content.Intent intent = new android.content.Intent(this, PlayerActivity.class);
                    intent.putExtra("slug", episodeSlug);
                    intent.putExtra("title", title + " • " + episodeTitle);
                    startActivity(intent);
                });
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
