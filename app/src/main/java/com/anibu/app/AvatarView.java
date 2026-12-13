package com.anibu.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** Round avatar: photo (or initial) with an optional animated border drawn around it. */
final class AvatarView extends FrameLayout {
    private final int sizeDp;
    private final FrameLayout inner;
    private final ImageView border;
    private String boundUid = "";

    AvatarView(Context c, int sizeDp) {
        super(c);
        this.sizeDp = sizeDp;
        inner = new FrameLayout(c);
        addView(inner, new LayoutParams(Ui.dp(sizeDp), Ui.dp(sizeDp), Gravity.CENTER));
        border = new ImageView(c);
        border.setScaleType(ImageView.ScaleType.FIT_CENTER);
        addView(border, new LayoutParams(-1, -1));
        setClipChildren(false);
    }

    AvatarView bind(String name, String photoB64, String borderFile) { return bind(name, photoB64, borderFile, ""); }

    AvatarView bind(String name, String photoB64, String borderFile, String remoteBorder) {
        Context c = getContext();
        boolean remote = remoteBorder != null && !remoteBorder.isEmpty();
        boolean hasBorder = remote || Borders.exists(c, borderFile);
        int innerDp = hasBorder ? Math.round(sizeDp * 0.74f) : sizeDp;
        inner.setLayoutParams(new LayoutParams(Ui.dp(innerDp), Ui.dp(innerDp), Gravity.CENTER));
        inner.removeAllViews();
        Bitmap bmp = Profiles.photoBitmap(photoB64);
        if (bmp != null) {
            ImageView iv = new ImageView(c);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(bmp);
            inner.addView(iv, new LayoutParams(-1, -1));
            Ui.clip(iv, innerDp);
        } else {
            inner.addView(Ui.avatar(c, name, innerDp), new LayoutParams(-1, -1));
        }
        if (remote) {
            border.setImageDrawable(null);
            border.setVisibility(View.VISIBLE);
            Remote.into(border, remoteBorder, 300);
        } else if (hasBorder) {
            Drawable d = Borders.load(c, borderFile);
            border.setImageDrawable(d);
            border.setVisibility(d == null ? View.GONE : View.VISIBLE);
        } else {
            border.setImageDrawable(null);
            border.setVisibility(View.GONE);
        }
        return this;
    }

    /** Show [name] initials at once, then swap in the person's photo/border when the profile loads. */
    AvatarView bindUid(final String uid, final String name) {
        boundUid = uid;
        Profiles.Prof p = Profiles.peek(uid);
        if (p != null) return bind(name, p.photo, p.border, p.bf);
        bind(name, "", "");
        Profiles.get(uid, new Profiles.Cb() {
            @Override public void on(Profiles.Prof prof) {
                if (uid.equals(boundUid)) bind(name, prof.photo, prof.border, prof.bf);
            }
        });
        return this;
    }
}
