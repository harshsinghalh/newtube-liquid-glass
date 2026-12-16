package com.newtube.mobile.ui.playback;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.os.Build;
import android.view.View;

/** Native adaptation of Justin Finkelman's Sakuga slider (MIT). All coordinates in track fractions. */
final class SakugaThumb {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path drop = new Path();
    private long last, released;
    private float position, velocity, peak, burstX, direction;
    private boolean dragging;

    void render(View view, Canvas c, float start, float end, float target, float y, float r, boolean drag) {
        float width = Math.max(1, end-start);
        float to = (target-start)/width;
        long now = android.os.SystemClock.uptimeMillis();
        float dt = Math.min(.05f, (now-last)/1000f);
        boolean motion = Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled();
        if (!motion || !drag || last == 0 || now-last>250) {
            if (motion && dragging && !drag && Math.abs(peak)>1.3f) {
                released=now; direction=Math.signum(peak); burstX=target;
            }
            position=to; velocity=peak=0;
        } else {
            for (int n=(int)Math.ceil(dt/.008f); n>0; n--) {
                float step=dt/n;
                velocity+=(-420*(position-to)-30*velocity)*step;
                position+=velocity*step;
                dt-=step;
            }
            peak=Math.abs(velocity)>Math.abs(peak) ? velocity : peak*.96f;
            if (Math.abs(velocity)>.005f || Math.abs(position-to)>.0002f) view.postInvalidateOnAnimation();
        }
        dragging=drag; last=now;
        float cx=Math.max(start+r,Math.min(end-r,start+position*width));
        float speed=Math.abs(velocity);
        float stretch=1+Math.min(1.5f,speed*.3f);
        int save=c.save();
        c.translate(cx,y);
        c.scale(velocity<0 ? -1 : 1,1);
        paint.setStyle(Paint.Style.FILL);
        if (speed>.35f) {
            float s=Math.min(1,speed/2.4f);
            paint.setColor(0x98b8b3ff);
            for(int i=0;i<5;i++) {
                float k=(float)Math.sin(now*.015+i*2.2);
                c.drawCircle(-r*(1+i*1.1f),-r*(.6f+k*.52f+i*.18f),r*s*(1.2f-.15f*i),paint);
            }
            paint.setStrokeWidth(Math.max(1,r*.16f));
            paint.setColor(0xd5ffffff);
            for(int i=-1;i<=1;i++) c.drawLine(-2*r,i*r*.75f,-r*(5+4*s-Math.abs(i)),i*r*.75f,paint);
        }
        float h=r/(float)Math.sqrt(stretch);
        drop.reset();
        drop.moveTo(r,0);
        drop.cubicTo(r,-1.3f*h,0,-1.5f*h,-r*(2*stretch-1),0);
        drop.cubicTo(0,1.5f*h,r,1.3f*h,r,0);
        if (speed<.25f) {
            drop.reset(); drop.addCircle(0,0,r,Path.Direction.CW);
        }
        paint.setColor(0xfffafaff);
        c.drawPath(drop,paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(0xffff75ac); paint.setStrokeWidth(r*.25f);
        c.drawPath(drop,paint);
        c.restoreToCount(save);
        float life=(now-released)/470f;
        if (motion && released>0 && life<1) {
            paint.setColor(0xffd6caff);
            paint.setAlpha(Math.round((1-life)*255));
            float x=burstX+direction*r*life*7;
            c.drawArc(x-r,y-2*r,x+r,y+2*r,direction>0?-65:115,130,false,paint);
            for (int i=0;i<9;i++) {
                float dx=(float)Math.cos(i*2*Math.PI/9)*r,dy=(float)Math.sin(i*2*Math.PI/9)*r;
                c.drawLine(burstX+dx*(1+life*3),y+dy*(1+life*3),burstX+dx*(2+life*3),y+dy*(2+life*3),paint);
            }
            view.postInvalidateOnAnimation();
        }
    }
}
