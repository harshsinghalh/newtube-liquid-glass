package com.newtube.mobile.ui.playback;

import static org.junit.Assert.*;
import android.app.Application;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import com.liskovsoft.smartyoutubetv2.tv.R;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34,application=Application.class,qualifiers="en-rUS-land-mdpi")
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class YunoLayoutTest {
    @Test public void phoneAndTablet() throws Exception {
        for(int[] size:new int[][]{{800,360},{640,320},{1024,600},{360,203},{320,180}}) {
            render(size[0],size[1]);
        }
    }
    private void render(int width,int height) throws Exception {
        Context context = new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_NewTube_Player);
        View root = LayoutInflater.from(context).inflate(R.layout.activity_mobile_playback,null);
        ViewGroup video = root.findViewById(R.id.mobile_video_area);
        video.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff24384c,0xff5e757e,0xff1c3843,0xff384656}));
        LiquidLens.Backdrop lenses = new LiquidLens.Backdrop();
        for (int id : new int[]{R.id.mobile_player_previous,R.id.mobile_player_next,R.id.mobile_player_play_pause,
                R.id.mobile_player_back,R.id.mobile_player_subtitles,R.id.mobile_player_cast,R.id.mobile_player_more,
                R.id.mobile_player_fullscreen,R.id.yuno_lock,R.id.yuno_pip,R.id.yuno_rewind,R.id.yuno_forward,
                R.id.yuno_audio,R.id.yuno_speed,R.id.yuno_quality,R.id.yuno_assistant,R.id.yuno_aspect,
                R.id.yuno_chapters,R.id.yuno_eq}) {
            View button=video.findViewById(id);
            assertNotNull(button);
            assertNotNull(button.getContentDescription());
            lenses.attach(button);
        }
        boolean inline=width<500;
        TextView title=video.findViewById(R.id.mobile_player_title);
        title.setText("Into the Northern Lights");
        if (inline) {
            title.setVisibility(View.GONE);
            video.findViewById(R.id.yuno_lock).setVisibility(View.GONE);
        }
        ((TextView)video.findViewById(R.id.mobile_player_duration)).setText(" / 23:52");
        ((TextView)video.findViewById(R.id.mobile_player_position)).setText("06:56");
        video.findViewById(R.id.mobile_player_progress).setVisibility(View.GONE);
        PlayerTimeBar time=video.findViewById(R.id.mobile_player_time_bar);
        time.setDuration(1432000); time.setPosition(416000); time.setBufferedPosition(635000);
        time.setTrackAtBottom(inline);
        time.setChapterStarts(new long[]{120000,360000,750000,900000,1100000});
        View row=video.findViewById(R.id.mobile_player_bottom_row);
        View center=video.findViewById(R.id.mobile_player_transport);
        ((FrameLayout.LayoutParams)time.getLayoutParams()).setMargins(inline?0:12,0,inline?0:12,inline?0:58);
        ((FrameLayout.LayoutParams)row.getLayoutParams()).bottomMargin=inline?21:2;
        PlayerGeometry.layout(video, width, height, inline, true);
        video.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        video.layout(0,0,width,height);
        assertTrue(center.getLeft()>=0 && center.getRight()<=width);
        if (!inline) assertTrue(time.getBottom()+6 < row.getTop());
        assertEquals(0, video.findViewById(R.id.yuno_tools).getWidth() % 48);
        assertTrue(center.getY() + center.getHeight() * (.5f + .5f * center.getScaleY()) <= row.getTop());
        assertTrue(center.getY() + center.getHeight() * (.5f - .5f * center.getScaleY()) >= 52);
        assertTrue(video.findViewById(R.id.mobile_player_fullscreen).getRight() <= width);
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        video.draw(new Canvas(bitmap));
        File folder=new File("build/reports/player"); folder.mkdirs();
        try (OutputStream out=new FileOutputStream(new File(folder,"controls-"+width+".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
        }
        if (inline) {
            TextView skip = video.findViewById(R.id.yuno_skip);
            skip.setVisibility(View.VISIBLE);
            skip.setText("Skip sponsor");
            ((FrameLayout.LayoutParams)skip.getLayoutParams()).setMargins(55,5,55,0);
            PlayerGeometry.layout(video, width, height, true, true);
            video.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                          View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
            video.layout(0,0,width,height);
            assertTrue(skip.getLeft() > video.findViewById(R.id.mobile_player_back).getRight());
            assertTrue(skip.getRight() <= video.findViewById(R.id.mobile_player_options).getLeft());
            assertTrue(skip.getBottom() <= 52);
        }
    }
}
