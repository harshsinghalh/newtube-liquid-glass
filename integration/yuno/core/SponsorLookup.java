package com.yuno.core;

import com.liskovsoft.mediaserviceinterfaces.data.SponsorSegment;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import java.io.IOException;
import java.util.*;
import okhttp3.*;

public final class SponsorLookup {
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .callTimeout(8, java.util.concurrent.TimeUnit.SECONDS).build();
    private SponsorLookup() {}

    public static List<SponsorSegment> fetch(String id, Set<String> categories) {
        List<SponsorSegment> result = new ArrayList<>();
        if (categories == null || categories.isEmpty() || id == null) return result;
        boolean alt = GlobalPreferences.isInitialized() && GlobalPreferences.sInstance.isContentBlockAltServerEnabled();
        String url = YunoCore.request("sponsor-url", id + "\n" + (alt ? "alt" : "primary") + "\n" +
                android.text.TextUtils.join("\n", categories));
        if (url == null) return result;
        Request query = new Request.Builder().url(url).header("User-Agent", "Yuno/2").build();
        try (Response response = HTTP.newCall(query).execute()) {
            if (!response.isSuccessful() || response.body() == null) return result;
            okio.BufferedSource source = response.body().source();
            if (source.request(4194305)) return result;
            String rows = YunoCore.request("sponsor-segments", id + "\n" + source.readUtf8());
            if (rows != null && !rows.isEmpty()) for (String row : rows.split("\n")) {
                String[] fields = row.split(",");
                long a = Long.parseLong(fields[0]), b = Long.parseLong(fields[1]);
                if (categories.contains(fields[2])) result.add(new SponsorSegment() {
                    public long getStartMs() { return a; }
                    public long getEndMs() { return b; }
                    public String getCategory() { return fields[2]; }
                    public String getAction() { return ACTION_SKIP; }
                });
            }
        } catch (IOException ignored) { /* Offline or unavailable. Playback is independent. */ }
        return result;
    }
}
