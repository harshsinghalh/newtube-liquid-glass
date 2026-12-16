package com.newtube.mobile.ui.playback;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.yuno.core.SpriteSheet;

/** One in-flight sheet, one rendered bitmap, and Glide's bounded cache. No second /player call. */
final class ScrubFrames {
    private final ImageView view;
    private final Matrix matrix = new Matrix();
    private SpriteSheet sheet;
    private int page = -1, tile;
    private Bitmap bitmap;
    private CustomTarget<Bitmap> request;
    private boolean dragging;

    ScrubFrames(ImageView view) {
        this.view = view;
        view.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), 12*v.getResources().getDisplayMetrics().density);
            }
        });
        view.setClipToOutline(true);
        view.addOnLayoutChangeListener((v,a,b,c,d,e,f,g,h) -> paint());
    }

    void set(SpriteSheet data) {
        hide();
        clear();
        sheet = data;
    }
    private void clear() {
        page = -1;
        if (request != null) Glide.with(view.getContext().getApplicationContext()).clear(request);
        request = null;
        bitmap = null;
        view.setImageDrawable(null);
    }
    void hide() {
        dragging = false;
        view.setVisibility(View.GONE);
    }
    void move(long ms, long duration) {
        if (sheet == null || ms < 0 || duration <= 0) return;
        dragging = true;
        long index = Math.min(sheet.frameCount()-1L, ms/sheet.getDurationEachMS());
        int perPage = sheet.getColCount()*sheet.getRowCount();
        int next = (int)(index/perPage);
        tile = (int)(index%perPage);
        float offset = (float)ms/duration - .5f;
        view.setTranslationX(offset * Math.max(0, ((View)view.getParent()).getWidth()-view.getLayoutParams().width-48));
        if (page == next) { paint(); return; }
        clear();
        view.setVisibility(View.INVISIBLE);
        page = next;
        request = new CustomTarget<Bitmap>() {
            @Override public void onResourceReady(@NonNull Bitmap b, @Nullable Transition<? super Bitmap> t) {
                if (request != this) return;
                bitmap = b;
                paint();
            }
            @Override public void onLoadCleared(@Nullable Drawable placeholder) {
                if (request == this) {
                    view.setImageDrawable(null);
                    bitmap = null;
                }
            }
            @Override public void onLoadFailed(@Nullable Drawable placeholder) {
                if (request == this) view.setVisibility(View.GONE);
            }
        };
        Glide.with(view.getContext().getApplicationContext()).asBitmap().load(sheet.getGroupUrl(page))
                .disallowHardwareConfig().dontTransform().into(request);
    }
    private void paint() {
        if (!dragging || bitmap == null || sheet == null) return;
        int x = tile % sheet.getColCount() * sheet.getWidth();
        int y = tile / sheet.getColCount() * sheet.getHeight();
        if (x + sheet.getWidth() > bitmap.getWidth() || y + sheet.getHeight() > bitmap.getHeight()) {
            view.setVisibility(View.INVISIBLE);
            return;
        }
        view.setVisibility(View.VISIBLE);
        if (view.getWidth() == 0 || view.getHeight() == 0) return;
        view.setImageBitmap(bitmap);
        matrix.setTranslate(-x,-y);
        matrix.postScale((float)view.getWidth()/sheet.getWidth(),(float)view.getHeight()/sheet.getHeight());
        view.setImageMatrix(matrix);
    }
}
