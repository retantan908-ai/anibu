package com.anibu.app;

import android.view.View;

/** One full-size page inside MainActivity (a tab or something pushed on top of it). */
abstract class Screen {
    protected final MainActivity act;
    private View root;

    Screen(MainActivity act) { this.act = act; }

    abstract View create();

    final View view() {
        if (root == null) root = create();
        return root;
    }

    void onShow() {}
    void onHide() {}
    void onDestroy() {}
    boolean onBack() { return false; }
}
