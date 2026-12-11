package com.anibu.app;
import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebChromeClient;
import android.webkit.WebViewClient;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.Player;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;

@UnstableApi
public class PlayerActivity extends Activity {
 private final ApiClient api=new ApiClient();
 private ExoPlayer player; private PlayerView playerView; private WebView webView;
 private LinearLayout root,servers; private TextView status;
 private final ArrayList<JSONObject> links=new ArrayList<>(); private String episodeTitle="Episode"; private int active=-1;
 @Override protected void onCreate(Bundle state){
  super.onCreate(state); getWindow().setStatusBarColor(0xFF090711);getWindow().setNavigationBarColor(0xFF090711);
  episodeTitle=getIntent().getStringExtra("title");if(episodeTitle==null)episodeTitle="Episode";
  String slug=getIntent().getStringExtra("slug");
  root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xFF090711);
  root.setPadding(0,systemBar("status_bar_height"),0,systemBar("navigation_bar_height"));setContentView(root);
  TextView heading=text("‹   "+episodeTitle,16,Color.WHITE,true);heading.setMaxLines(2);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);
  heading.setPadding(dp(16),dp(10),dp(14),dp(10));root.addView(heading);heading.setOnClickListener(v->finish());
  playerView=new PlayerView(this);playerView.setUseController(true);playerView.setBackgroundColor(Color.BLACK);
  root.addView(playerView,new LinearLayout.LayoutParams(-1,0,1));
  status=text("Memuat server video…",13,0xFFDCC7FF,false);status.setPadding(dp(16),dp(8),dp(16),dp(8));root.addView(status);
  TextView label=text("PILIH SERVER VIDEO",13,0xFFDCC7FF,true);label.setPadding(dp(16),dp(8),dp(16),dp(6));root.addView(label);
  HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);
  servers=new LinearLayout(this);servers.setOrientation(LinearLayout.HORIZONTAL);servers.setPadding(dp(12),dp(4),dp(12),dp(12));scroll.addView(servers);root.addView(scroll);
  if(slug==null||slug.trim().isEmpty()){setStatus("Slug episode tidak ditemukan.");return;}
  api.get("/anime/stream/episode/"+slug,(json,error)->{
   if(isFinishing())return;if(error!=null||json==null){setStatus("Gagal mengambil server. Periksa koneksi lalu coba lagi.");return;}
   JSONObject data=json.optJSONObject("data");if(data==null)data=json;JSONArray arr=data.optJSONArray("stream_links");
   if(arr==null||arr.length()==0){setStatus("API tidak menyediakan server untuk episode ini.");return;}
   for(int i=0;i<arr.length();i++){JSONObject item=arr.optJSONObject(i);if(item!=null&&!item.optString("url","").trim().isEmpty())links.add(item);}
   if(links.isEmpty()){setStatus("Tidak ada tautan server yang valid.");return;}renderServers();playSource(0);
  });
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private int systemBar(String n){int id=getResources().getIdentifier(n,"dimen","android");return id>0?getResources().getDimensionPixelSize(id):dp(24);}
 private void setStatus(String s){status.setText(s);}
 private TextView text(String s,int z,int c,boolean b){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(b)t.setTypeface(null,1);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
 private void renderServers(){servers.removeAllViews();for(int i=0;i<links.size();i++){final int ix=i;String n=links.get(i).optString("server","Server "+(i+1));TextView chip=text(n,12,Color.WHITE,true);chip.setPadding(dp(15),dp(11),dp(15),dp(11));chip.setBackground(round(i==active?0xFF7134C8:0xFF211A35,i==active?0xFFE1C7FF:0xFF554273));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(dp(4),0,dp(7),0);servers.addView(chip,p);chip.setOnClickListener(v->playSource(ix));}}
 private boolean hls(String u,String s){String x=u.toLowerCase(Locale.ROOT),n=s.toLowerCase(Locale.ROOT);return x.contains(".m3u8")||x.contains("hls.php")||n.contains("gdrive");}
 private boolean direct(String u,String s){String x=u.toLowerCase(Locale.ROOT);return hls(u,s)||x.contains(".mp4")||x.contains(".mpd");}
 private boolean isAnimeIndoEmbed(String url) {
  try {
   String host = android.net.Uri.parse(url).getHost();
   return host != null && (host.equalsIgnoreCase("anime-indo.lol") || host.endsWith(".anime-indo.lol"));
  } catch (Exception e) { return false; }
 }
 private void playSource(int ix){
  if(ix<0||ix>=links.size())return;
  active=ix;renderServers();
  JSONObject item=links.get(ix);
  String url=item.optString("url","").trim();
  String server=item.optString("server","Server "+(ix+1));
  if(url.isEmpty()){setStatus("Tautan server kosong.");playNext(ix+1);return;}
  stopWeb();releasePlayer();
  if(direct(url,server)){
   playerView.setVisibility(View.VISIBLE);
   setStatus("Menghubungkan ke "+server+"…");
   try{
    player=new ExoPlayer.Builder(this).build();
    playerView.setPlayer(player);
    player.addListener(new Player.Listener(){
     @Override public void onPlaybackStateChanged(int state){
      if(state==Player.STATE_BUFFERING)setStatus("Buffering "+server+"…");
      else if(state==Player.STATE_READY)setStatus("Memutar • "+server);
      else if(state==Player.STATE_ENDED)setStatus("Episode selesai.");
     }
     @Override public void onPlayerError(PlaybackException e){
      setStatus("Server "+server+" tidak dapat diputar. Mencoba server berikutnya…");
      playNext(ix+1);
     }
    });
    MediaItem.Builder media=new MediaItem.Builder().setUri(url);
    if(hls(url,server))media.setMimeType(MimeTypes.APPLICATION_M3U8);
    else if(url.toLowerCase(Locale.ROOT).contains(".mpd"))media.setMimeType(MimeTypes.APPLICATION_MPD);
    player.setMediaItem(media.build());
    player.prepare();
    player.play();
   }catch(Exception e){setStatus("Format server tidak didukung.");playNext(ix+1);}
  }else{
   playerView.setVisibility(View.GONE);
   setStatus("Memuat pemutar "+server+"…");
   webView=new WebView(this);
   webView.setBackgroundColor(Color.BLACK);
   webView.setLayerType(View.LAYER_TYPE_HARDWARE,null);
   WebSettings settings=webView.getSettings();
   settings.setJavaScriptEnabled(true);
   settings.setDomStorageEnabled(true);
   settings.setDatabaseEnabled(true);
   settings.setMediaPlaybackRequiresUserGesture(false);
   settings.setLoadsImagesAutomatically(true);
   settings.setJavaScriptCanOpenWindowsAutomatically(false);
   settings.setSupportMultipleWindows(false);
   settings.setAllowFileAccess(false);
   settings.setAllowContentAccess(true);
   settings.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
   android.webkit.CookieManager cookies=android.webkit.CookieManager.getInstance();
   cookies.setAcceptCookie(true);
   cookies.setAcceptThirdPartyCookies(webView,true);
   webView.setWebChromeClient(new WebChromeClient());
   webView.setWebViewClient(new WebViewClient(){
    @Override public void onPageFinished(WebView view,String loadedUrl){
     setStatus("Pemutar siap. Tekan tombol Play pada video jika belum berjalan.");
     cookies.flush();
    }
    @Override public void onReceivedError(WebView view,int code,String description,String failingUrl){
     setStatus("Embed gagal dimuat ("+code+"). Coba server lain.");
    }
    @Override public void onReceivedHttpError(WebView view,android.webkit.WebResourceRequest request,android.webkit.WebResourceResponse response){
     if(request.isForMainFrame())setStatus("Situs video menolak permintaan (HTTP "+response.getStatusCode()+").");
    }
   });
   root.addView(webView,1,new LinearLayout.LayoutParams(-1,0,1));
   java.util.HashMap<String,String> headers=new java.util.HashMap<>();
   if(isAnimeIndoEmbed(url))headers.put("Referer","https://anime-indo.lol/");
   webView.loadUrl(url,headers);
  }
 }
 private void playNext(int ix){if(ix>=links.size()){setStatus("Semua server gagal. Pilih server lain atau coba lagi nanti.");return;}playSource(ix);}
 private void stopWeb(){if(webView!=null){webView.stopLoading();webView.destroy();if(webView.getParent()==root)root.removeView(webView);webView=null;}}
 private void releasePlayer(){if(player!=null){player.release();player=null;}if(playerView!=null)playerView.setPlayer(null);}
 private android.graphics.drawable.GradientDrawable round(int c,int s){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(c);d.setCornerRadius(dp(22));d.setStroke(dp(1),s);return d;}
 @Override protected void onStop(){super.onStop();if(player!=null)player.pause();}
 @Override protected void onDestroy(){releasePlayer();stopWeb();super.onDestroy();}
}