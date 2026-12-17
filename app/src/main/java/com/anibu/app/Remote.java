package com.anibu.app;

import android.graphics.Bitmap;
import android.widget.ImageView;

/** Images the NexaStream server hosts under /files/ (market borders, badges, stickers). */
final class Remote {
    private Remote() {}

    static String url(String file) { return Net.base + "/files/" + file; }

    static void into(final ImageView iv, final String file, int px) {
        iv.setTag(file);
        if (file == null || file.isEmpty()) { iv.setImageDrawable(null); return; }
        ApiClient.shared().loadImage(url(file), px, new ApiClient.ImageCallback() {
            @Override public void onImage(Bitmap b) {
                if (b != null && file.equals(iv.getTag())) iv.setImageBitmap(b);
            }
        });
    }
}
