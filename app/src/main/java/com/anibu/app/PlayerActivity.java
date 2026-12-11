package com.anibu.app;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.webkit.WebView;
import android.webkit.WebSettings;
import android.webkit.WebChromeClient;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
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
    private ExoPlayer player;
    private PlayerView playerView;
    private WebView webView;
    private LinearLayout root, servers;
    private final ArrayList<JSONObject> links=new ArrayList<>();
    private String episodeTitle="Episode";
    private int active=-1;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(9,7,17));
        getWindow().setNavigationBarColor(Color.rgb(9,7,17));
        episodeTitle=getIntent().getStringExtra("title");
        if(episodeTitle==null)episodeTitle="Episode";
        String slug=getIntent().getStringExtra("slug");
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(0xFF090711);
        setContentView(root);
        TextView heading=text("‹   "+episodeTitle,18,Color.WHITE,true);
        heading.setPadding(18,18,12,18); root.addView(heading);
        heading.setOnClickListener(v->finish());
        playerView=new PlayerView(this); playerView.setBackgroundColor(Color.BLACK);
        root.addView(playerView,new LinearLayout.LayoutParams(-1,0,1));
        TextView label=text("Pilih server video",14,0xFFDCC7FF,true);
        label.setPadding(16,14,16,8); root.addView(label);
        HorizontalScrollView scroll=new HorizontalScrollView(this);
        servers=new LinearLayout(this); servers.setOrientation(LinearLayout.HORIZONTAL); servers.setPadding(12,4,12,12);
        scroll.addView(servers); root.addView(scroll,new LinearLayout.LayoutParams(-1,-2));
        api.get("/anime/stream/episode/"+slug,(json,error)->{
            if(error!=null||json==null){Toast.makeText(this,"Link episode gagal dimuat. Coba lagi.",Toast.LENGTH_LONG).show();return;}
            JSONObject data=json.optJSONObject("data"); if(data==null)data=json;
            JSONArray arr=data.optJSONArray("stream_links");
            if(arr==null||arr.length()==0){Toast.makeText(this,"Belum ada server video.",Toast.LENGTH_LONG).show();return;}
            for(int i=0;i<arr.length();i++){JSONObject item=arr.optJSONObject(i);if(item!=null&&!item.optString("url","").isEmpty())links.add(item);}
            renderServers();
            playNextPlayable(0);
        });
    }
    private void renderServers(){
        servers.removeAllViews();
        for(int i=0;i<links.size();i++){
            final int index=i; String name=links.get(i).optString("server","Server "+(i+1));
            TextView chip=text(name,12,Color.WHITE,true); chip.setPadding(16,12,16,12);
            chip.setBackground(round(0xFF2A2040,22,0xFF7655A5));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2);p.setMargins(4,0,7,0);servers.addView(chip,p);
            chip.setOnClickListener(v->playSource(index));
        }
    }
    private void playNextPlayable(int start){
        for(int i=start;i<links.size();i++){
            String url=links.get(i).optString("url","");
            if(isDirect(url)){playSource(i);return;}
        }
        if(!links.isEmpty())playSource(0);
    }
    private boolean isDirect(String url){
        String u=url.toLowerCase(Locale.ROOT);
        return u.contains(".m3u8")||u.contains(".mp4")||u.contains(".mpd")||u.contains("hls.php");
    }
    private void playSource(int index){
        if(index<0||index>=links.size())return;
        active=index; String url=links.get(index).optString("url","");
        if(isDirect(url)){
            stopWeb();
            try{
                if(player!=null){player.release();player=null;}
                player=new ExoPlayer.Builder(this).build(); playerView.setPlayer(player); playerView.setVisibility(View.VISIBLE);
                player.addListener(new Player.Listener(){
                    @Override public void onPlayerError(androidx.media3.common.PlaybackException error){
                        Toast.makeText(PlayerActivity.this,"Server gagal diputar. Mencoba server berikutnya…",Toast.LENGTH_SHORT).show();
                        playNextPlayable(active+1);
                    }
                });
                player.setMediaItem(MediaItem.fromUri(url));player.prepare();player.play();
            }catch(Exception e){Toast.makeText(this,"Format video tidak didukung server ini.",Toast.LENGTH_LONG).show();}
        }else{
            releasePlayer(); playerView.setVisibility(View.GONE);
            if(webView!=null){root.removeView(webView);webView.destroy();}
            webView=new WebView(this); WebSettings settings=webView.getSettings();
            settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setMediaPlaybackRequiresUserGesture(false);
            webView.setWebChromeClient(new WebChromeClient());
            webView.setBackgroundColor(Color.BLACK);webView.loadUrl(url);
            root.addView(webView,1,new LinearLayout.LayoutParams(-1,0,1));
        }
    }
    private void stopWeb(){if(webView!=null){root.removeView(webView);webView.destroy();webView=null;}}
    private void releasePlayer(){if(player!=null){player.release();player=null;}playerView.setPlayer(null);}
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,1);t.setGravity(Gravity.CENTER_VERTICAL);return t;
    }
    private android.graphics.drawable.GradientDrawable round(int color,int radius,int stroke){
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);d.setStroke(1,stroke);return d;
    }
    @Override protected void onStop(){super.onStop();if(player!=null)player.pause();}
    @Override protected void onDestroy(){releasePlayer();stopWeb();super.onDestroy();}
}