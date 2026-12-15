package com.kelvin.fasting;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;

import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/** Bottom banner + frequency-capped interstitial. Ad unit IDs come from ads.properties via the manifest. */
final class Ads {
    private static final long MIN_GAP_MS = 3 * 60 * 1000L;   // at least 3 minutes between interstitials
    private static final int MAX_PER_DAY = 3;                // at most 3 interstitials a day
    private static final long GRACE_MS = 60 * 1000L;         // none in the first minute after launch

    private final Activity act;
    private final FrameLayout box;
    private final ConsentInformation consent;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private final long createdAt = System.currentTimeMillis();
    private final String bannerId;
    private final String interId;

    private AdView banner;
    private InterstitialAd inter;
    private boolean loadingInter;

    Ads(Activity act, FrameLayout box) {
        this.act = act;
        this.box = box;
        this.consent = UserMessagingPlatform.getConsentInformation(act);
        Bundle md = null;
        try {
            ApplicationInfo ai = act.getPackageManager()
                    .getApplicationInfo(act.getPackageName(), PackageManager.GET_META_DATA);
            md = ai.metaData;
        } catch (Exception ignored) {
        }
        bannerId = md != null ? md.getString("ad_banner_id") : null;
        interId = md != null ? md.getString("ad_interstitial_id") : null;
    }

    void start() {
        consent.requestConsentInfoUpdate(act, new ConsentRequestParameters.Builder().build(),
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(act, err -> initIfAllowed()),
                err -> initIfAllowed());
        initIfAllowed();
    }

    private void initIfAllowed() {
        if (!consent.canRequestAds() || started.getAndSet(true)) return;
        new Thread(() -> {
            MobileAds.initialize(act, status -> { });
            act.runOnUiThread(() -> {
                loadBanner();
                loadInter();
            });
        }).start();
    }

    private void loadBanner() {
        if (bannerId == null || act.isFinishing()) return;
        float density = act.getResources().getDisplayMetrics().density;
        int widthDp = (int) (act.getResources().getDisplayMetrics().widthPixels / density);
        banner = new AdView(act);
        banner.setAdUnitId(bannerId);
        banner.setAdSize(AdSize.getLargeAnchoredAdaptiveBannerAdSize(act, widthDp));
        box.removeAllViews();
        box.addView(banner);
        banner.loadAd(new AdRequest.Builder().build());
    }

    private void loadInter() {
        if (interId == null || inter != null || loadingInter) return;
        loadingInter = true;
        InterstitialAd.load(act, interId, new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
            @Override
            public void onAdLoaded(@NonNull InterstitialAd ad) {
                loadingInter = false;
                inter = ad;
                ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                    @Override
                    public void onAdDismissedFullScreenContent() {
                        inter = null;
                        loadInter();
                    }

                    @Override
                    public void onAdFailedToShowFullScreenContent(@NonNull AdError e) {
                        inter = null;
                        loadInter();
                    }
                });
            }

            @Override
            public void onAdFailedToLoad(@NonNull LoadAdError e) {
                loadingInter = false;
                inter = null;
            }
        });
    }

    /** Called from the web page at a natural break (goal reached, fast finished). Shows only within the caps. */
    void adBreak() {
        act.runOnUiThread(() -> {
            if (inter == null || act.isFinishing()) {
                loadInter();
                return;
            }
            long now = System.currentTimeMillis();
            if (now - createdAt < GRACE_MS) return;
            SharedPreferences p = act.getSharedPreferences("ads", Activity.MODE_PRIVATE);
            String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            int count = day.equals(p.getString("day", "")) ? p.getInt("count", 0) : 0;
            if (count >= MAX_PER_DAY || now - p.getLong("last", 0) < MIN_GAP_MS) return;
            p.edit().putString("day", day).putInt("count", count + 1).putLong("last", now).apply();
            inter.show(act);
        });
    }

    void pause() { if (banner != null) banner.pause(); }

    void resume() { if (banner != null) banner.resume(); }

    void destroy() { if (banner != null) banner.destroy(); }
}
