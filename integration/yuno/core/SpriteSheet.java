package com.yuno.core;

import com.liskovsoft.mediaserviceinterfaces.data.MediaItemStoryboard;

public final class SpriteSheet implements MediaItemStoryboard, MediaItemStoryboard.Size {
    private final int width, height, count, cols, rows, interval;
    private final String template;

    public static SpriteSheet parse(String spec) {
        String data = YunoCore.request("storyboard", spec);
        return data == null ? null : new SpriteSheet(data);
    }

    private SpriteSheet(String data) {
        String[] parts = data.split("\n", 2);
        String[] sizes = parts[0].split(",");
        width = Integer.parseInt(sizes[0]);
        height = Integer.parseInt(sizes[1]);
        count = Integer.parseInt(sizes[2]);
        cols = Integer.parseInt(sizes[3]);
        rows = Integer.parseInt(sizes[4]);
        interval = Integer.parseInt(sizes[5]);
        template = parts[1];
    }
    public int frameCount() { return count; }
    public int getGroupDurationMS() { return (int)Math.min(Integer.MAX_VALUE, (long)interval * rows * cols); }
    public Size getGroupSize() { return this; }
    public String getGroupUrl(int i) { return template.replace("$M", Integer.toString(i)); }
    public int getDurationEachMS() { return interval; }
    public int getStartNum() { return 0; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getRowCount() { return rows; }
    public int getColCount() { return cols; }
}
