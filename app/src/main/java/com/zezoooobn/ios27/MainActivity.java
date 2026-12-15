package com.zezoooobn.ios27;

import android.animation.TimeInterpolator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    FrameLayout root;
    View overlay;
    TextView dayTv, dateTv;
    int W, cw;

    /** iOS-like spring (damping ~0.82). */
    static class Spring implements TimeInterpolator {
        public float getInterpolation(float x) {
            if (x >= 1f) return 1f;
            double z = 0.82, wn = 2 * Math.PI / 0.42, wd = wn * Math.sqrt(1 - z * z), t = x * 0.5;
            return (float) (1 - Math.exp(-z * wn * t) * (Math.cos(wd * t) + z / Math.sqrt(1 - z * z) * Math.sin(wd * t)));
        }
    }

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0E0D2B, 0xFF2A2766, 0xFF6C69B8}));
        setContentView(root);
        W = getResources().getDisplayMetrics().widthPixels;
        cw = W / 4;

        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener((v, i) -> {
            col.setPadding(0, i.getSystemWindowInsetTop(), 0, i.getSystemWindowInsetBottom());
            return i;
        });

        ScrollView sv = new ScrollView(this);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        sv.addView(content);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Widgets row
        int size = (W - dp(36)) / 2;
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(12), dp(12), dp(12), dp(4));
        TextView weather = new TextView(this);
        weather.setText("Weather\nUnavailable");
        weather.setTextColor(0xCCFFFFFF);
        weather.setTextSize(20);
        weather.setTypeface(Typeface.DEFAULT_BOLD);
        weather.setGravity(Gravity.CENTER);
        weather.setBackground(card(0x88808FB8));
        row.addView(weather, new LinearLayout.LayoutParams(size, size));

        LinearLayout cal = new LinearLayout(this);
        cal.setOrientation(LinearLayout.VERTICAL);
        cal.setPadding(dp(18), dp(16), dp(16), dp(16));
        cal.setBackground(card(0xF01C1C1E));
        dayTv = new TextView(this);
        dayTv.setTextColor(0xFFFF453A);
        dayTv.setTextSize(14);
        dayTv.setTypeface(Typeface.DEFAULT_BOLD);
        dateTv = new TextView(this);
        dateTv.setTextColor(Color.WHITE);
        dateTv.setTextSize(44);
        TextView none = new TextView(this);
        none.setText("No Events Today");
        none.setTextColor(0xFFAAAAAA);
        none.setTextSize(15);
        cal.addView(dayTv);
        cal.addView(dateTv);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-2, -2);
        np.topMargin = dp(18);
        cal.addView(none, np);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(size, size);
        cp.leftMargin = dp(12);
        row.addView(cal, cp);
        content.addView(row);

        // App grid
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        grid.setPadding(0, dp(8), 0, dp(24));
        content.addView(grid);
        int isz = dp(60);

        String[] names = {"FaceTime", "Calendar", "Photos", "Mail", "Notes", "Maps", "TV", "News", "App Store", "Games", "Health", "Wallet"};
        String[] gl = {"📹", "📅", "🌸", "✉️", "📝", "🗺️", "📺", "📰", "🅰️", "🚀", "❤️", "💳"};
        int[] c1 = {0xFF5BE37D, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF3DA5FF, 0xFFFFE04D, 0xFF5BE37D, 0xFF2A2A2C, 0xFFFFFFFF, 0xFF2D9CFF, 0xFFFF6B5E, 0xFFFFFFFF, 0xFF2A2A2C};
        int[] c2 = {0xFF1FB840, 0xFFF2F2F7, 0xFFF2F2F7, 0xFF0A6CFF, 0xFFFFFFFF, 0xFF35C759, 0xFF000000, 0xFFF2F2F7, 0xFF0A5FE0, 0xFFE0281C, 0xFFF2F2F7, 0xFF000000};
        for (int i = 0; i < names.length; i++) {
            final String n = names[i];
            addCell(grid, cell(n, fakeIcon(gl[i], c1[i], c2[i], isz), isz, true, c2[i], () -> err(n), cw), cw);
        }
        final Intent st = new Intent(Settings.ACTION_SETTINGS);
        addCell(grid, cell("Settings", fakeIcon("⚙️", 0xFFB0B0B5, 0xFF6E6E73, isz), isz, true, 0xFF6E6E73, () -> launch(st), cw), cw);

        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        Collections.sort(apps, (a, c) -> a.loadLabel(pm).toString().compareToIgnoreCase(c.loadLabel(pm).toString()));
        for (ResolveInfo r : apps) {
            String pk = r.activityInfo.packageName;
            if (pk.equals(getPackageName())) continue;
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(r.loadIcon(pm));
            final float rad = isz * 0.2237f;
            iv.setOutlineProvider(new ViewOutlineProvider() {
                public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), rad); }
            });
            iv.setClipToOutline(true);
            final Intent in = new Intent(Intent.ACTION_MAIN).setClassName(pk, r.activityInfo.name);
            addCell(grid, cell(r.loadLabel(pm).toString(), iv, isz, true, 0xFF1C1C1E, () -> launch(in), cw), cw);
        }

        // Search pill
        TextView search = new TextView(this);
        search.setText("🔍  Search");
        search.setTextColor(0xDDFFFFFF);
        search.setTextSize(14);
        search.setTypeface(Typeface.DEFAULT_BOLD);
        search.setGravity(Gravity.CENTER);
        GradientDrawable sb = new GradientDrawable();
        sb.setColor(0x33FFFFFF);
        sb.setCornerRadius(dp(18));
        search.setBackground(sb);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(110), dp(36));
        sp.gravity = Gravity.CENTER_HORIZONTAL;
        sp.topMargin = dp(6);
        col.addView(search, sp);

        // Dock
        LinearLayout dock = new LinearLayout(this);
        dock.setPadding(dp(6), dp(10), dp(6), dp(10));
        GradientDrawable db = new GradientDrawable();
        db.setColor(0x40FFFFFF);
        db.setCornerRadius(dp(32));
        dock.setBackground(db);
        final Intent dial = new Intent(Intent.ACTION_DIAL);
        final Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"));
        final Intent sms = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING);
        View[] d = {
            cell("Phone", fakeIcon("📞", 0xFF5BE37D, 0xFF1FB840, isz), isz, false, 0xFF1FB840, () -> launch(dial), cw),
            cell("Safari", fakeIcon("🧭", 0xFFFFFFFF, 0xFFE5F0FF, isz), isz, false, 0xFFE5F0FF, () -> launch(web), cw),
            cell("Messages", fakeIcon("💬", 0xFF5BE37D, 0xFF1FB840, isz), isz, false, 0xFF1FB840, () -> launch(sms), cw),
            cell("Music", fakeIcon("🎵", 0xFFFFFFFF, 0xFFF2F2F7, isz), isz, false, 0xFFF2F2F7, () -> err("Music"), cw)};
        for (View v : d) dock.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(-1, -2);
        dp2.setMargins(dp(12), dp(10), dp(12), dp(10));
        col.addView(dock, dp2);
        upd();
    }

    GradientDrawable card(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(26));
        return g;
    }

    View fakeIcon(String glyph, int c1, int c2, int sz) {
        TextView t = new TextView(this);
        t.setText(glyph);
        t.setTextSize(28);
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{c1, c2});
        d.setCornerRadius(sz * 0.2237f);
        t.setBackground(d);
        return t;
    }

    LinearLayout cell(String label, View icon, int sz, boolean showLabel, int color, Runnable act, int cellW) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(0, dp(8), 0, dp(8));
        c.addView(icon, new LinearLayout.LayoutParams(sz, sz));
        if (showLabel) {
            TextView l = new TextView(this);
            l.setText(label);
            l.setTextColor(Color.WHITE);
            l.setTextSize(11);
            l.setSingleLine(true);
            l.setEllipsize(android.text.TextUtils.TruncateAt.END);
            l.setGravity(Gravity.CENTER);
            l.setShadowLayer(3, 0, 1, 0x66000000);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cellW - dp(8), -2);
            lp.topMargin = dp(5);
            c.addView(l, lp);
        }
        c.setOnTouchListener((v, e) -> {
            int a = e.getAction();
            if (a == MotionEvent.ACTION_DOWN) v.animate().scaleX(.9f).scaleY(.9f).setDuration(90).start();
            else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL)
                v.animate().scaleX(1f).scaleY(1f).setInterpolator(new Spring()).setDuration(400).start();
            return false;
        });
        c.setOnClickListener(v -> open(icon, color, act));
        return c;
    }

    void addCell(GridLayout g, View c, int w) {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = w;
        p.height = -2;
        g.addView(c, p);
    }

    /** Zoom from the icon to full screen with a spring, then run [after]. */
    void open(View icon, int color, Runnable after) {
        if (overlay != null) return;
        int[] l = new int[2];
        icon.getLocationInWindow(l);
        int w = root.getWidth(), h = root.getHeight();
        overlay = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(14));
        overlay.setBackground(g);
        root.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        overlay.setScaleX((float) icon.getWidth() / w);
        overlay.setScaleY((float) icon.getHeight() / h);
        overlay.setTranslationX(l[0] + icon.getWidth() / 2f - w / 2f);
        overlay.setTranslationY(l[1] + icon.getHeight() / 2f - h / 2f);
        overlay.animate().scaleX(1f).scaleY(1f).translationX(0).translationY(0)
                .setDuration(500).setInterpolator(new Spring()).withEndAction(after).start();
    }

    void hideOverlay() {
        if (overlay == null) return;
        final View o = overlay;
        overlay = null;
        o.animate().alpha(0f).setDuration(250).withEndAction(() -> root.removeView(o)).start();
    }

    void err(String app) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("No Internet Connection")
                .setMessage("Connect to Wi\u2011Fi or cellular data to use " + app + ".")
                .setPositiveButton("OK", null)
                .setOnDismissListener(d -> hideOverlay())
                .show();
    }

    void launch(Intent in) {
        try {
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(in);
            overridePendingTransition(0, 0);
        } catch (Exception e) {
            hideOverlay();
            Toast.makeText(this, "Can't open this app", Toast.LENGTH_SHORT).show();
        }
    }

    void upd() {
        Calendar c = Calendar.getInstance();
        dayTv.setText(new SimpleDateFormat("EEEE", Locale.ENGLISH).format(c.getTime()).toUpperCase(Locale.ENGLISH));
        dateTv.setText(String.valueOf(c.get(Calendar.DAY_OF_MONTH)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        upd();
        hideOverlay();
    }

    @Override
    public void onBackPressed() { /* launcher: do nothing */ }
                                                                                                     }
