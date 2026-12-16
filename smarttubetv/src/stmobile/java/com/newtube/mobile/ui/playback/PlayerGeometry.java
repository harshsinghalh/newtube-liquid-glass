package com.newtube.mobile.ui.playback;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.tv.R;

/** Layout shared by the player and the Android screenshot tests. Inputs are inset-free pixels. */
final class PlayerGeometry {
    private PlayerGeometry() {}

    static void layout(View root, int available, int height, boolean inline, boolean pipSupported) {
        float density = root.getResources().getDisplayMetrics().density;
        float fontScale = root.getResources().getConfiguration().fontScale;
        View tools = root.findViewById(R.id.yuno_tools);
        int button = Math.round(48 * density);
        int reserve = Math.round((88 + 125 * fontScale) * density);
        int count = Math.max(0, Math.min(7, (available - reserve) / button));
        tools.setVisibility(count == 0 ? View.GONE : View.VISIBLE);
        ViewGroup.LayoutParams params = tools.getLayoutParams();
        if (params.width != count * button) {
            params.width = count * button;
            tools.setLayoutParams(params);
        }
        TextView skip = root.findViewById(R.id.yuno_skip);
        boolean prompt = skip.getVisibility() == View.VISIBLE;
        boolean pip = pipSupported && available >= 320 * density && (!inline || !prompt || available >= 410 * density);
        root.findViewById(R.id.yuno_pip).setVisibility(pip ? View.VISIBLE : View.GONE);
        root.findViewById(R.id.yuno_lock).setVisibility(inline ? View.GONE : View.VISIBLE);
        if (!inline) {
            root.findViewById(R.id.mobile_player_title).setVisibility(available < 405 * density ? View.GONE : View.VISIBLE);
        }
        // In a short portrait box, a floating bottom-end chip would sit directly over Next.
        FrameLayout.LayoutParams chip = (FrameLayout.LayoutParams) skip.getLayoutParams();
        int gravity = inline ? Gravity.TOP | Gravity.START : Gravity.BOTTOM | Gravity.END;
        int maxWidth = inline ? Math.max(button, available - Math.round((pip ? 250 : 202) * density))
                : Math.round(260 * density);
        if (skip.getMaxWidth() != maxWidth) skip.setMaxWidth(maxWidth);
        if (chip.gravity != gravity) {
            chip.gravity = gravity;
            skip.setLayoutParams(chip);
        }
        View center = root.findViewById(R.id.mobile_player_transport);
        float maxHeight = inline && height > 0 ? Math.max(.68f, (height / density - 140) / 64) : 1f;
        float scale = Math.min(Math.min(1f, maxHeight), available / (304 * density));
        center.setScaleX(scale);
        center.setScaleY(scale);
        center.setTranslationY((inline ? -8 : -12) * density);
    }
}
