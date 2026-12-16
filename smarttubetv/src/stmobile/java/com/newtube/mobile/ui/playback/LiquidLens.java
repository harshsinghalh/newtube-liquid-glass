package com.newtube.mobile.ui.playback;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.TextureView;
import android.view.View;
import com.yuno.BitmapBoxBlur;
import java.util.ArrayList;

/**
 * Euthopiar-style glass with Yuno's tiny frame blur. A single bounded sample feeds
 * all lenses. The decoded picture is never copied at presentation resolution.
 */
final class LiquidLens extends Drawable {
    static final class Backdrop {
        private final ArrayList<LiquidLens> lenses = new ArrayList<>();
        private final Bitmap frame = Bitmap.createBitmap(72, 42, Bitmap.Config.ARGB_8888);
        private final int[] origin = new int[2];
        private int width, height;
        private long nextSample;
        void attach(View v) {
            if (v == null) return;
            LiquidLens lens = new LiquidLens(this, v);
            lenses.add(lens);
            v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4dffffff), lens, null));
            android.animation.StateListAnimator press = new android.animation.StateListAnimator();
            press.addState(new int[]{android.R.attr.state_pressed}, scale(v, .88f, 85));
            press.addState(new int[0], scale(v, 1, 210));
            v.setStateListAnimator(press);
        }
        private android.animation.ObjectAnimator scale(View v, float value, int duration) {
            android.animation.ObjectAnimator anim = android.animation.ObjectAnimator.ofPropertyValuesHolder(v,
                    android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, value),
                    android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, value));
            anim.setDuration(duration);
            if (value == 1) anim.setInterpolator(new android.view.animation.OvershootInterpolator(1.3f));
            return anim;
        }
        void update(TextureView texture) {
            long now = android.os.SystemClock.uptimeMillis();
            if (now < nextSample || texture == null || !texture.isAvailable() || !texture.isShown()) return;
            nextSample = now + 400;
            try {
                if (texture.getBitmap(frame) == null) return;
                BitmapBoxBlur.INSTANCE.apply(frame, 1, 2);
                texture.getLocationInWindow(origin);
                width = texture.getWidth();
                height = texture.getHeight();
                for (LiquidLens lens : lenses) if (lens.view.isShown()) lens.invalidateSelf();
            } catch (RuntimeException unavailable) {
                width = 0; // A surface handoff can occur during PiP or minimization.
            }
        }
    }

    private final View view;
    private final Backdrop back;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF face = new RectF();
    private final Path clip = new Path();
    private final Matrix matrix = new Matrix();
    private final BitmapShader sample;
    private final float density;
    private final int[] position = new int[2];
    private Shader tint, rim;
    private int alpha = 255;

    private LiquidLens(Backdrop back, View view) {
        this.view = view;
        this.back = back;
        density = view.getResources().getDisplayMetrics().density;
        sample = new BitmapShader(back.frame, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    }
    @Override protected void onBoundsChange(Rect bounds) {
        face.set(bounds);
        face.inset(2.7f * density, 2.7f * density);
        clip.reset();
        if (face.isEmpty()) return;
        float r = face.height() / 2;
        clip.addRoundRect(face,r,r,Path.Direction.CW);
        tint = new LinearGradient(face.left,face.top,face.right,face.bottom,
                new int[] {0x76d5e7ff,0x66243242,0x86101a29,0x5844596a}, new float[]{0,.33f,.73f,1},Shader.TileMode.CLAMP);
        rim = new LinearGradient(face.left,face.top,face.right,face.bottom,
                new int[] {0xeaffffff,0x53ffffff,0x28ffffff,0xa6e5f6ff}, null, Shader.TileMode.CLAMP);
    }

    @Override public void draw(Canvas canvas) {
        if (face.isEmpty()) return;
        int save = canvas.save();
        canvas.clipPath(clip);
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(null);
        paint.setColor(0x80060a12);
        canvas.drawPath(clip,paint);
        if (back.width>0 && back.height>0) {
            view.getLocationInWindow(position);
            float dx=back.origin[0]-position[0], dy=back.origin[1]-position[1];
            matrix.setScale(back.width/(float)back.frame.getWidth(),back.height/(float)back.frame.getHeight());
            matrix.postTranslate(dx,dy);
            matrix.postScale(1.16f,1.16f,face.centerX(),face.centerY());
            sample.setLocalMatrix(matrix);
            paint.setShader(sample);
            paint.setAlpha(alpha*3/5);
            canvas.drawPath(clip,paint);
        }
        paint.setShader(tint);
        paint.setAlpha(alpha);
        canvas.drawPath(clip,paint);
        canvas.restoreToCount(save);
        paint.setStyle(Paint.Style.STROKE);
        paint.setShader(rim);
        paint.setStrokeWidth(density);
        canvas.drawPath(clip,paint);
    }
    @Override public void setAlpha(int a) { alpha=a; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
