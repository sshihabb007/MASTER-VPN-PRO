package com.shihab.shieldvpn;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.VpnService;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.shihab.shieldvpn.ShihabLocalAuthProxyServer.UpstreamEndpoint;
import com.shihab.shieldvpn.ShihabModels.ShihabCountryHub;
import com.shihab.shieldvpn.ShihabModels.ShihabCountryInfo;
import com.shihab.shieldvpn.ShihabModels.ShihabGeoAudit;
import com.shihab.shieldvpn.ShihabModels.ShihabPreferencesStore;
import com.shihab.shieldvpn.ShihabModels.ShihabRelayNode;
import com.shihab.shieldvpn.ShihabModels.ShihabSpeedResult;
import com.shihab.shieldvpn.ShihabModels.ShihabUpdateCheckResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shihab Shield VPN — Android Smartphone Main Activity (v1.4.0 Dark Cyber Glass / Clean Light Mode).
 * Engineered by Mehedi Hasan Shihab (sshihabb007).
 */
public class ShihabMainActivity extends Activity {

    private static final int REQ_VPN_CONSENT = 901;
    private static final int REQ_IKEV2_PROVISION = 902;
    private static final int REQ_POST_NOTIFICATIONS = 903;

    private final ExecutorService mBgExecutor = Executors.newCachedThreadPool();
    private final Handler mUiHandler = new Handler(Looper.getMainLooper());

    private ShihabPreferencesStore mPrefs;
    private List<ShihabRelayNode> mPublicRelays = new ArrayList<ShihabRelayNode>();
    private ShihabRelayNode mSelectedSpecificNode = null;
    private ShihabGeoAudit mOriginGeo = new ShihabGeoAudit();
    private ShihabGeoAudit mCurrentGeo = new ShihabGeoAudit();
    private double mPeakMbps = 0.0;
    private int mLastPingMs = 24;
    private int mLastJitterMs = 2;

    private boolean mLightTheme = false;
    private volatile boolean mConnecting = false;
    private int mConnectGeneration = 0;

    private int mActiveTab = 0;
    private String mGlobeCameraMode = "3D";
    private String mServerViewMode = "COUNTRIES"; // COUNTRIES | PROXIES | OVPN | PRIVATE
    private String mRegionFilter = "ALL";
    private String mSearchQuery = "";
    private String mLogFilter = "ALL"; // ALL | TUNNEL | VERIFY | SYSTEM
    private String mUpdateStatusText = "Installed: v" + ShihabModels.APP_VERSION + " • Tap to check GitHub Releases";

    // Top & Bottom Bar Views
    private TextView mTopStatusPill;
    private final TextView[] mBottomNavButtons = new TextView[5];
    private final View[] mTabContainers = new View[5];

    // Dashboard Views
    private TextView mDashCcBadge;
    private TextView mDashLocTitle;
    private TextView mDashLocSubtitle;
    private TextView mHomeRouteStrip;
    private ShihabGlobeView mGlobeView;
    private TextView mDashModeTag;
    private TextView mDashIpVal;
    private TextView mDashLiveRateVal;
    private TextView mDashTrafficVal;
    private TextView mDashPingVal;
    private TextView mDashTimerVal;
    private Button mConnectOrbButton;
    private TextView mBottomBannerText;

    // Servers Tab Views
    private TextView mServerSummarySub;
    private LinearLayout mServerRowsContainer;

    // Diagnostics Tab Views
    private TextView mDiagSpeedVal;
    private TextView mDiagPingVal;
    private TextView mAuditRouteStrip;
    private TextView mDiagIpVal;
    private TextView mDiagRouteVal;
    private TextView mDiagIspVal;
    private TextView mDiagLeakBadge;
    private TextView mLogsBox;

    // Update Status Views (Shield & About tabs)
    private TextView mShieldUpdateStatus;
    private TextView mAboutUpdateStatus;

    private final Runnable mTimerRunnable = new Runnable() {
        @Override
        public void run() {
            refreshDashboardUi();
            mUiHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mPrefs = new ShihabPreferencesStore(this);
        mLightTheme = mPrefs.isLightTheme();

        rebuildRootUi();
        triggerRelayCatalogSync();
        triggerGeoIpAudit();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mUiHandler.removeCallbacks(mTimerRunnable);
        mUiHandler.post(mTimerRunnable);
    }

    @Override
    protected void onPause() {
        mUiHandler.removeCallbacks(mTimerRunnable);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        mUiHandler.removeCallbacks(mTimerRunnable);
        mBgExecutor.shutdownNow();
        super.onDestroy();
    }

    // =========================================================================
    // THEME PALETTE (DARK CYBER GLASS <-> CLEAN LIGHT MODE)
    // =========================================================================
    private String colBgRoot() { return mLightTheme ? "#F1F5F9" : "#0F1115"; }
    private String colBgBar() { return mLightTheme ? "#FFFFFF" : "#13161C"; }
    private String colBgCard() { return mLightTheme ? "#FFFFFF" : "#1A1D24"; }
    private String colBorderCard() { return mLightTheme ? "#CBD5E1" : "#272B35"; }
    private String colBgRow() { return mLightTheme ? "#F8FAFC" : "#181B22"; }
    private String colBorderRow() { return mLightTheme ? "#DCE4EE" : "#252A34"; }
    private String colBgInput() { return mLightTheme ? "#FFFFFF" : "#171A21"; }
    private String colBorderInput() { return mLightTheme ? "#CBD5E1" : "#2A2F3A"; }
    private String colBgStrip() { return mLightTheme ? "#EFF6FF" : "#131923"; }
    private String colBorderStrip() { return mLightTheme ? "#BFDBFE" : "#243247"; }
    private String colBgLogBox() { return mLightTheme ? "#F8FAFC" : "#111319"; }
    private String colBorderLogBox() { return mLightTheme ? "#CBD5E1" : "#242934"; }
    private int colTextPrimary() { return Color.parseColor(mLightTheme ? "#0F172A" : "#FFFFFF"); }
    private int colTextBody() { return Color.parseColor(mLightTheme ? "#334155" : "#C6CFDC"); }
    private int colTextMuted() { return Color.parseColor(mLightTheme ? "#64748B" : "#8A93A2"); }
    private int colAccentBlue() { return Color.parseColor(mLightTheme ? "#0284C7" : "#38BDF8"); }
    private int colAccentGreen() { return Color.parseColor(mLightTheme ? "#059669" : "#10B981"); }
    private String colActionSecondaryBg() { return mLightTheme ? "#334155" : "#252B36"; }
    private String colActionLinkBg() { return mLightTheme ? "#1E293B" : "#1F2633"; }
    private String colActionBorder() { return mLightTheme ? "#475569" : "#364153"; }

    private void applySystemBarsTheme() {
        try {
            Window window = getWindow();
            if (window == null) return;
            window.setStatusBarColor(Color.parseColor(colBgBar()));
            window.setNavigationBarColor(Color.parseColor(colBgBar()));
            View decor = window.getDecorView();
            if (decor != null) {
                int flags = decor.getSystemUiVisibility();
                if (mLightTheme) {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    }
                } else {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    }
                }
                decor.setSystemUiVisibility(flags);
            }
        } catch (Exception ignored) {}
    }

    private void toggleThemeMode(boolean light) {
        if (mLightTheme == light) return;
        mLightTheme = light;
        mPrefs.setThemeMode(light ? "light" : "dark");
        mPrefs.appendLog("SYSTEM", "Switched theme to " + (light ? "Clean Light Mode" : "Dark Cyber Glass"));
        rebuildRootUi();
    }

    private void rebuildRootUi() {
        applySystemBarsTheme();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor(colBgRoot()));
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(buildTopHeaderBar());

        FrameLayout contentHost = new FrameLayout(this);
        LinearLayout.LayoutParams hostLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        contentHost.setLayoutParams(hostLp);

        mTabContainers[0] = buildDashboardTab();
        mTabContainers[1] = buildServersTab();
        mTabContainers[2] = buildDiagnosticsTab();
        mTabContainers[3] = buildShieldSettingsTab();
        mTabContainers[4] = buildAboutDeveloperTab();

        for (int i = 0; i < mTabContainers.length; i++) {
            contentHost.addView(mTabContainers[i]);
        }
        root.addView(contentHost);
        root.addView(buildBottomNavigationBar());

        setContentView(root);
        if (mGlobeView != null) {
            mGlobeView.setLightTheme(mLightTheme);
            mGlobeView.setCameraMode(mGlobeCameraMode);
        }
        switchTab(mActiveTab);
        refreshDashboardUi();
        refreshDiagnosticsViews();
        refreshLogsView();
    }

    // =========================================================================
    // UI BUILDERS (DARK CYBER GLASS / CLEAN LIGHT BENTO)
    // =========================================================================
    private View buildTopHeaderBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(12), dp(10), dp(12), dp(10));
        bar.setBackgroundColor(Color.parseColor(colBgBar()));

        mTopStatusPill = new TextView(this);
        mTopStatusPill.setText("\u25CF Disconnected");
        mTopStatusPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        mTopStatusPill.setTypeface(Typeface.DEFAULT_BOLD);
        mTopStatusPill.setTextColor(colTextMuted());
        mTopStatusPill.setPadding(dp(9), dp(4), dp(9), dp(4));
        mTopStatusPill.setBackground(roundRect(colBgRow(), colBorderCard(), 14));
        bar.addView(mTopStatusPill);

        TextView title = new TextView(this);
        title.setText("MASTER VPN PRO");
        title.setTextColor(colTextPrimary());
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(title, tLp);

        TextView themeBtn = makeSmallPillButton(mLightTheme ? "Dark" : "Light", false);
        themeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleThemeMode(!mLightTheme);
            }
        });
        bar.addView(themeBtn);

        bar.addView(spaceH(5));

        TextView refreshBtn = makeSmallPillButton("\u21BB", false);
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(ShihabMainActivity.this, "Syncing global public relays...", Toast.LENGTH_SHORT).show();
                triggerRelayCatalogSync();
                triggerGeoIpAudit();
            }
        });
        bar.addView(refreshBtn);

        bar.addView(spaceH(5));

        TextView infoBtn = makeSmallPillButton("i", false);
        infoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(4);
            }
        });
        bar.addView(infoBtn);

        return bar;
    }

    private View buildDashboardTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(18));

        // 1. Virtual Location + 3D Cyber Shield Globe Card
        LinearLayout globeCard = makeBentoCard();
        LinearLayout hdrRow = new LinearLayout(this);
        hdrRow.setOrientation(LinearLayout.HORIZONTAL);
        hdrRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView vLocLbl = new TextView(this);
        vLocLbl.setText("Virtual Location");
        vLocLbl.setTextColor(colTextMuted());
        vLocLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        hdrRow.addView(vLocLbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final String[] cams = new String[]{"3D", "Shield", "Orbit", "2D"};
        final List<TextView> camBtns = new ArrayList<TextView>();
        for (final String cm : cams) {
            final TextView b = makeSmallPillButton(cm, cm.equals(mGlobeCameraMode));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(4);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mGlobeCameraMode = cm;
                    if (mGlobeView != null) mGlobeView.setCameraMode(cm);
                    for (TextView x : camBtns) stylePillButton(x, x == b);
                }
            });
            camBtns.add(b);
            hdrRow.addView(b, lp);
        }
        globeCard.addView(hdrRow);

        LinearLayout locRow = new LinearLayout(this);
        locRow.setOrientation(LinearLayout.HORIZONTAL);
        locRow.setGravity(Gravity.CENTER_VERTICAL);
        locRow.setPadding(0, dp(10), 0, dp(6));
        locRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(1);
            }
        });

        mDashCcBadge = new TextView(this);
        mDashCcBadge.setText("US");
        mDashCcBadge.setTextColor(Color.WHITE);
        mDashCcBadge.setTypeface(Typeface.DEFAULT_BOLD);
        mDashCcBadge.setGravity(Gravity.CENTER);
        mDashCcBadge.setBackground(roundRect("#0284C7", "#38BDF8", 20));
        locRow.addView(mDashCcBadge, new LinearLayout.LayoutParams(dp(40), dp(40)));

        LinearLayout locTexts = new LinearLayout(this);
        locTexts.setOrientation(LinearLayout.VERTICAL);
        locTexts.setPadding(dp(10), 0, dp(8), 0);
        mDashLocTitle = new TextView(this);
        mDashLocTitle.setText("United States");
        mDashLocTitle.setTextColor(colTextPrimary());
        mDashLocTitle.setTypeface(Typeface.DEFAULT_BOLD);
        mDashLocTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        locTexts.addView(mDashLocTitle);

        mDashLocSubtitle = new TextView(this);
        mDashLocSubtitle.setText("Syncing 250-ISO global catalog...");
        mDashLocSubtitle.setTextColor(colTextMuted());
        mDashLocSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        locTexts.addView(mDashLocSubtitle);
        locRow.addView(locTexts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chev = new TextView(this);
        chev.setText("\u203A");
        chev.setTextColor(colTextMuted());
        chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        locRow.addView(chev);
        globeCard.addView(locRow);

        // Origin -> Exit Route Strip
        mHomeRouteStrip = makeRouteStripView();
        globeCard.addView(mHomeRouteStrip);
        globeCard.addView(spaceV(4));

        mGlobeView = new ShihabGlobeView(this);
        mGlobeView.setLightTheme(mLightTheme);
        mGlobeView.setCameraMode(mGlobeCameraMode);
        globeCard.addView(mGlobeView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(196)));
        col.addView(globeCard);

        col.addView(spaceV(10));

        // 2. Server Information & Real Live Throughput Card
        LinearLayout infoCard = makeBentoCard();
        LinearLayout infoHdr = new LinearLayout(this);
        infoHdr.setOrientation(LinearLayout.HORIZONTAL);
        infoHdr.setGravity(Gravity.CENTER_VERTICAL);

        TextView sTitle = new TextView(this);
        sTitle.setText("Server & Live Telemetry");
        sTitle.setTextColor(colTextMuted());
        sTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        infoHdr.addView(sTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView rotateBtn = makeSmallPillButton("\u21BB Rotate IP", false);
        rotateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rotateShihabGatewayIp();
            }
        });
        infoHdr.addView(rotateBtn);

        infoHdr.addView(spaceH(6));

        mDashModeTag = makeSmallPillButton("READY", true);
        infoHdr.addView(mDashModeTag);
        infoCard.addView(infoHdr);

        infoCard.addView(spaceV(8));
        mDashIpVal = addMetricLine(infoCard, "Active Gateway / IP", "\u2014");
        mDashLiveRateVal = addMetricLine(infoCard, "Live Speed (Down / Up)", "0 B/s \u2193 | 0 B/s \u2191");
        mDashTrafficVal = addMetricLine(infoCard, "Session Traffic (RX / TX)", "0 B \u2193 | 0 B \u2191");
        mDashPingVal = addMetricLine(infoCard, "Latency", mLastPingMs + " ms");
        mDashTimerVal = addMetricLine(infoCard, "Connected Time", "00:00:00");
        col.addView(infoCard);

        col.addView(spaceV(14));

        // 3. Connect Power Orb
        LinearLayout orbWrap = new LinearLayout(this);
        orbWrap.setOrientation(LinearLayout.VERTICAL);
        orbWrap.setGravity(Gravity.CENTER);

        mConnectOrbButton = new Button(this);
        mConnectOrbButton.setText("CONNECT");
        mConnectOrbButton.setTextColor(Color.WHITE);
        mConnectOrbButton.setTypeface(Typeface.DEFAULT_BOLD);
        mConnectOrbButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        mConnectOrbButton.setAllCaps(false);
        mConnectOrbButton.setBackground(roundRect("#1DA1F2", "#38BDF8", 48));
        mConnectOrbButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mConnecting) {
                    mConnectGeneration++;
                    mConnecting = false;
                    refreshDashboardUi();
                    return;
                }
                if (ShihabShieldVpnService.isShihabTunnelConnected()) {
                    disconnectShihabVpn();
                } else {
                    initiateShihabVpnConnect();
                }
            }
        });
        orbWrap.addView(mConnectOrbButton, new LinearLayout.LayoutParams(dp(156), dp(52)));

        mBottomBannerText = new TextView(this);
        mBottomBannerText.setText("Tap Connect for 3-Node Local Auth Relay + Secure DNS");
        mBottomBannerText.setTextColor(colTextMuted());
        mBottomBannerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        mBottomBannerText.setGravity(Gravity.CENTER);
        mBottomBannerText.setPadding(0, dp(8), 0, 0);
        orbWrap.addView(mBottomBannerText);

        col.addView(orbWrap);
        sv.addView(col);
        return sv;
    }

    private View buildServersTab() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(14), dp(10), dp(14), dp(8));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleStack = new LinearLayout(this);
        titleStack.setOrientation(LinearLayout.VERTICAL);
        TextView h = new TextView(this);
        h.setText("250-ISO Countries & Private Servers");
        h.setTextColor(colTextPrimary());
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        titleStack.addView(h);

        mServerSummarySub = new TextView(this);
        mServerSummarySub.setText("Fetching live public relays...");
        mServerSummarySub.setTextColor(colTextMuted());
        mServerSummarySub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        titleStack.addView(mServerSummarySub);
        topRow.addView(titleStack, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView addPrivBtn = makeSmallPillButton("+ Private", true);
        addPrivBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddPrivateServerDialog();
            }
        });
        topRow.addView(addPrivBtn);
        wrap.addView(topRow);

        wrap.addView(spaceV(8));

        EditText searchIn = new EditText(this);
        searchIn.setHint("Search United States, UK, Japan, ISO code, IP...");
        searchIn.setHintTextColor(colTextMuted());
        searchIn.setTextColor(colTextPrimary());
        searchIn.setText(mSearchQuery);
        searchIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        searchIn.setSingleLine(true);
        searchIn.setPadding(dp(12), dp(8), dp(12), dp(8));
        searchIn.setBackground(roundRect(colBgInput(), colBorderInput(), 8));
        searchIn.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                mSearchQuery = s.toString().trim().toLowerCase(Locale.US);
                renderServerRows();
            }
        });
        wrap.addView(searchIn);

        wrap.addView(spaceV(8));

        // Mode switcher pills (horizontally scrollable)
        HorizontalScrollView modeScroll = new HorizontalScrollView(this);
        modeScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout modeBar = new LinearLayout(this);
        modeBar.setOrientation(LinearLayout.HORIZONTAL);
        final String[][] modes = new String[][]{
                {"COUNTRIES", "Countries"},
                {"PROXIES", "Proxies"},
                {"OVPN", ".ovpn Export"},
                {"PRIVATE", "Private"}
        };
        final List<TextView> modeViews = new ArrayList<TextView>();
        for (final String[] m : modes) {
            final TextView tv = makeSmallPillButton(m[1], m[0].equals(mServerViewMode));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mServerViewMode = m[0];
                    for (TextView x : modeViews) stylePillButton(x, x == tv);
                    renderServerRows();
                }
            });
            modeViews.add(tv);
            modeBar.addView(tv, lp);
        }
        modeScroll.addView(modeBar);
        wrap.addView(modeScroll);

        wrap.addView(spaceV(6));

        // Catalog scope (Official 147 / All 250 ISO) + 4K Streaming + Region filters
        HorizontalScrollView filterScroll = new HorizontalScrollView(this);
        filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout filterBar = new LinearLayout(this);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);

        final TextView catalogToggle = makeSmallPillButton(
                mPrefs.isShowExtendedCatalog() ? "All 250 ISO" : "Official (147)",
                mPrefs.isShowExtendedCatalog());
        LinearLayout.LayoutParams catLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        catLp.rightMargin = dp(6);
        catalogToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !mPrefs.isShowExtendedCatalog();
                mPrefs.setShowExtendedCatalog(next);
                catalogToggle.setText(next ? "All 250 ISO" : "Official (147)");
                stylePillButton(catalogToggle, next);
                renderServerRows();
            }
        });
        filterBar.addView(catalogToggle, catLp);

        final TextView streamToggle = makeSmallPillButton("4K / Streaming", mPrefs.isStreamingOnly());
        LinearLayout.LayoutParams strLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        strLp.rightMargin = dp(6);
        streamToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean next = !mPrefs.isStreamingOnly();
                mPrefs.setStreamingOnly(next);
                stylePillButton(streamToggle, next);
                renderServerRows();
            }
        });
        filterBar.addView(streamToggle, strLp);

        final String[] regs = new String[]{"ALL", "Americas", "EMEA", "Asia & Oceania"};
        final List<TextView> regViews = new ArrayList<TextView>();
        for (final String rg : regs) {
            final TextView tv = makeSmallPillButton("ALL".equals(rg) ? "All Regions" : rg, rg.equals(mRegionFilter));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mRegionFilter = rg;
                    for (TextView x : regViews) stylePillButton(x, x == tv);
                    renderServerRows();
                }
            });
            regViews.add(tv);
            filterBar.addView(tv, lp);
        }
        filterScroll.addView(filterBar);
        wrap.addView(filterScroll);

        wrap.addView(spaceV(8));

        ScrollView listScroll = new ScrollView(this);
        mServerRowsContainer = new LinearLayout(this);
        mServerRowsContainer.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(mServerRowsContainer);
        wrap.addView(listScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        return wrap;
    }

    private View buildDiagnosticsTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(18));

        LinearLayout speedCard = makeBentoCard();
        TextView stTitle = new TextView(this);
        stTitle.setText("Live Speed & RTT Benchmark");
        stTitle.setTextColor(colTextPrimary());
        stTitle.setTypeface(Typeface.DEFAULT_BOLD);
        stTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        speedCard.addView(stTitle);
        speedCard.addView(spaceV(6));
        mDiagSpeedVal = addMetricLine(speedCard, "Cloudflare HTTPS Throughput",
                String.format(Locale.US, "%.1f Mbps", mPeakMbps));
        mDiagPingVal = addMetricLine(speedCard, "RTT / Jitter", mLastPingMs + " / " + mLastJitterMs + " ms");

        Button runSpeedBtn = makeActionButton("Run Speed Test", "#1DA1F2");
        runSpeedBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(ShihabMainActivity.this, "Running Cloudflare HTTPS benchmark...", Toast.LENGTH_SHORT).show();
                mBgExecutor.execute(new Runnable() {
                    @Override
                    public void run() {
                        final ShihabSpeedResult r = ShihabRelayService.runShihabSpeedProbe();
                        mPrefs.appendLog("VERIFY", "Speed test: " + r.downloadMbps + " Mbps (RTT " + r.pingMs + " ms, jitter " + r.jitterMs + " ms)");
                        mUiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (r.downloadMbps > mPeakMbps) mPeakMbps = r.downloadMbps;
                                if (r.pingMs > 0) mLastPingMs = r.pingMs;
                                mLastJitterMs = r.jitterMs;
                                if (mDiagSpeedVal != null) {
                                    mDiagSpeedVal.setText(String.format(Locale.US, "%.1f Mbps", r.downloadMbps));
                                    mDiagPingVal.setText(r.pingMs + " / " + r.jitterMs + " ms");
                                }
                                refreshLogsView();
                            }
                        });
                    }
                });
            }
        });
        speedCard.addView(spaceV(8));
        speedCard.addView(runSpeedBtn);
        col.addView(speedCard);

        col.addView(spaceV(10));

        LinearLayout geoCard = makeBentoCard();
        LinearLayout gHdr = new LinearLayout(this);
        gHdr.setOrientation(LinearLayout.HORIZONTAL);
        gHdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView gTitle = new TextView(this);
        gTitle.setText("4-Provider GeoIP Race & Leak Audit");
        gTitle.setTextColor(colTextPrimary());
        gTitle.setTypeface(Typeface.DEFAULT_BOLD);
        gTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        gHdr.addView(gTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mDiagLeakBadge = makeSmallPillButton("AUDITING", false);
        gHdr.addView(mDiagLeakBadge);
        geoCard.addView(gHdr);

        geoCard.addView(spaceV(6));
        mAuditRouteStrip = makeRouteStripView();
        geoCard.addView(mAuditRouteStrip);
        geoCard.addView(spaceV(6));

        mDiagIpVal = addMetricLine(geoCard, "Public IP", "Detecting...");
        mDiagRouteVal = addMetricLine(geoCard, "Location / Provider", "\u2014");
        mDiagIspVal = addMetricLine(geoCard, "ISP / ASN", "\u2014");

        Button verifyBtn = makeActionButton("Verify IP Now (4-Provider Race)", colActionSecondaryBg());
        verifyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerGeoIpAudit();
            }
        });
        geoCard.addView(spaceV(8));
        geoCard.addView(verifyBtn);
        col.addView(geoCard);

        col.addView(spaceV(10));

        // Structured Engine Activity Logs with Category Filter Pills
        LinearLayout logCard = makeBentoCard();
        LinearLayout lHdr = new LinearLayout(this);
        lHdr.setOrientation(LinearLayout.HORIZONTAL);
        lHdr.setGravity(Gravity.CENTER_VERTICAL);
        TextView lTitle = new TextView(this);
        lTitle.setText("Structured Activity Logs");
        lTitle.setTextColor(colTextPrimary());
        lTitle.setTypeface(Typeface.DEFAULT_BOLD);
        lTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        lHdr.addView(lTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView clrBtn = makeSmallPillButton("Clear", false);
        clrBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mPrefs.clearLogs();
                refreshLogsView();
            }
        });
        lHdr.addView(clrBtn);
        logCard.addView(lHdr);
        logCard.addView(spaceV(6));

        LinearLayout logFilterBar = new LinearLayout(this);
        logFilterBar.setOrientation(LinearLayout.HORIZONTAL);
        final String[] logCats = new String[]{"ALL", "TUNNEL", "VERIFY", "SYSTEM"};
        final List<TextView> logCatBtns = new ArrayList<TextView>();
        for (final String cat : logCats) {
            final TextView pill = makeSmallPillButton(cat, cat.equals(mLogFilter));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(6);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mLogFilter = cat;
                    for (TextView x : logCatBtns) stylePillButton(x, x == pill);
                    refreshLogsView();
                }
            });
            logCatBtns.add(pill);
            logFilterBar.addView(pill, lp);
        }
        logCard.addView(logFilterBar);
        logCard.addView(spaceV(6));

        mLogsBox = new TextView(this);
        mLogsBox.setTextColor(colTextBody());
        mLogsBox.setTypeface(Typeface.MONOSPACE);
        mLogsBox.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        mLogsBox.setPadding(dp(8), dp(8), dp(8), dp(8));
        mLogsBox.setBackground(roundRect(colBgLogBox(), colBorderLogBox(), 6));
        logCard.addView(mLogsBox);

        col.addView(logCard);
        sv.addView(col);
        return sv;
    }

    private View buildShieldSettingsTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(18));

        // 1. Tunnel-Scoped DNS & Loopback Relay Controls
        LinearLayout dnsCard = makeBentoCard();
        TextView dTitle = new TextView(this);
        dTitle.setText("Tunnel-Scoped Secure DNS & Local Auth Relay");
        dTitle.setTextColor(colTextPrimary());
        dTitle.setTypeface(Typeface.DEFAULT_BOLD);
        dTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        dnsCard.addView(dTitle);
        dnsCard.addView(spaceV(6));

        final String[] dnsOpts = new String[]{
                "Cloudflare (1.1.1.1)",
                "AdGuard Adblock DNS (94.140.14.14)",
                "Quad9 Malware Block (9.9.9.9)",
                "Google Public DNS (8.8.8.8)"
        };
        Spinner dnsSpin = new Spinner(this);
        ArrayAdapter<String> ad = createThemedSpinnerAdapter(dnsOpts);
        dnsSpin.setAdapter(ad);
        String savedDns = mPrefs.getDnsProvider();
        for (int i = 0; i < dnsOpts.length; i++) {
            if (dnsOpts[i].equals(savedDns)) dnsSpin.setSelection(i);
        }
        dnsSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                mPrefs.setDnsProvider(dnsOpts[pos]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        dnsCard.addView(dnsSpin);

        dnsCard.addView(spaceV(10));

        Switch swRot = new Switch(this);
        swRot.setText("Dynamic IP Rotation (Fresh gateway IP per connect)");
        swRot.setTextColor(colTextBody());
        swRot.setChecked(mPrefs.isDynamicRotationEnabled());
        swRot.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                mPrefs.setDynamicRotationEnabled(isChecked);
            }
        });
        dnsCard.addView(swRot);

        dnsCard.addView(spaceV(8));

        Switch swProxy = new Switch(this);
        swProxy.setText("Route via 127.0.0.1 Local Auth Multi-Node Relay (Android 10+)");
        swProxy.setTextColor(colTextBody());
        swProxy.setChecked(mPrefs.isProxyAttachmentEnabled());
        swProxy.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                mPrefs.setProxyAttachmentEnabled(isChecked);
            }
        });
        dnsCard.addView(swProxy);
        col.addView(dnsCard);

        col.addView(spaceV(10));

        // 2. Appearance (Dark Cyber Glass <-> Clean Light Mode)
        LinearLayout themeCard = makeBentoCard();
        TextView thTitle = new TextView(this);
        thTitle.setText("Appearance & Visual Theme");
        thTitle.setTextColor(colTextPrimary());
        thTitle.setTypeface(Typeface.DEFAULT_BOLD);
        thTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        themeCard.addView(thTitle);
        themeCard.addView(spaceV(6));

        Switch swLight = new Switch(this);
        swLight.setText("Clean Light Mode (Off = Dark Cyber Glass)");
        swLight.setTextColor(colTextBody());
        swLight.setChecked(mLightTheme);
        swLight.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                toggleThemeMode(isChecked);
            }
        });
        themeCard.addView(swLight);
        col.addView(themeCard);

        col.addView(spaceV(10));

        // 3. Per-App Split-Tunneling
        LinearLayout splitCard = makeBentoCard();
        TextView spTitle = new TextView(this);
        spTitle.setText("Per-App Split-Tunneling (Bypass VPN)");
        spTitle.setTextColor(colTextPrimary());
        spTitle.setTypeface(Typeface.DEFAULT_BOLD);
        spTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        splitCard.addView(spTitle);
        splitCard.addView(spaceV(6));

        final EditText bypassIn = new EditText(this);
        bypassIn.setText(mPrefs.getBypassPackagesCsv());
        bypassIn.setHint("e.g. com.whatsapp, com.google.android.youtube");
        bypassIn.setHintTextColor(colTextMuted());
        bypassIn.setTextColor(colTextPrimary());
        bypassIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        bypassIn.setPadding(dp(10), dp(8), dp(10), dp(8));
        bypassIn.setBackground(roundRect(colBgInput(), colBorderInput(), 8));
        splitCard.addView(bypassIn);

        Button saveSplitBtn = makeActionButton("Save App Bypass List", "#1DA1F2");
        saveSplitBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mPrefs.setBypassPackagesCsv(bypassIn.getText().toString());
                Toast.makeText(ShihabMainActivity.this, "Saved per-app split-tunnel list.", Toast.LENGTH_SHORT).show();
            }
        });
        splitCard.addView(spaceV(8));
        splitCard.addView(saveSplitBtn);
        col.addView(splitCard);

        col.addView(spaceV(10));

        // 4. Safe HTTPS GitHub Release Update Checker
        LinearLayout updCard = makeBentoCard();
        TextView upTitle = new TextView(this);
        upTitle.setText("Software Updates (GitHub Releases)");
        upTitle.setTextColor(colTextPrimary());
        upTitle.setTypeface(Typeface.DEFAULT_BOLD);
        upTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        updCard.addView(upTitle);
        updCard.addView(spaceV(4));

        mShieldUpdateStatus = new TextView(this);
        mShieldUpdateStatus.setText(mUpdateStatusText);
        mShieldUpdateStatus.setTextColor(colTextMuted());
        mShieldUpdateStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        updCard.addView(mShieldUpdateStatus);
        updCard.addView(spaceV(8));

        Button checkUpdBtn = makeActionButton("Check for Updates", colActionSecondaryBg());
        checkUpdBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerGitHubUpdateCheck();
            }
        });
        updCard.addView(checkUpdBtn);
        col.addView(updCard);

        sv.addView(col);
        return sv;
    }

    private View buildAboutDeveloperTab() {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(10), dp(14), dp(18));

        LinearLayout card = makeBentoCard();
        TextView t1 = new TextView(this);
        t1.setText("MASTER VPN PRO \u2014 Android Edition v" + ShihabModels.APP_VERSION);
        t1.setTextColor(colTextPrimary());
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        card.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText("Engineered & Designed by Mehedi Hasan Shihab");
        t2.setTextColor(colAccentBlue());
        t2.setTypeface(Typeface.DEFAULT_BOLD);
        t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        t2.setPadding(0, dp(4), 0, dp(8));
        card.addView(t2);

        TextView desc = new TextView(this);
        desc.setText("Open-source 250-ISO Android VPN & Local Loopback Authenticated Multi-Node Proxy Shield "
                + "powered by Android VpnService, automatic 3-node failover with real RX/TX live throughput "
                + "telemetry, 4-provider parallel GeoIP race auditing, Android 11+ VpnManager IKEv2/IPsec "
                + "provisioning, Cloudflare/AdGuard/Quad9 Secure DNS, Per-App Split-Tunneling, 1-tap .ovpn "
                + "export, Dark/Light themes, and an interactive 3D Cyber Shield Globe.");
        desc.setTextColor(colTextBody());
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        card.addView(desc);

        card.addView(spaceV(10));

        mAboutUpdateStatus = new TextView(this);
        mAboutUpdateStatus.setText(mUpdateStatusText);
        mAboutUpdateStatus.setTextColor(colTextMuted());
        mAboutUpdateStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        card.addView(mAboutUpdateStatus);
        card.addView(spaceV(6));

        Button aboutUpdBtn = makeActionButton("Check for Updates (GitHub)", "#1DA1F2");
        aboutUpdBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerGitHubUpdateCheck();
            }
        });
        card.addView(aboutUpdBtn);

        card.addView(spaceV(10));

        addDeveloperLinkButton(card, "Portfolio \u2014 sshihabb007.github.io", "https://sshihabb007.github.io/");
        addDeveloperLinkButton(card, "GitHub \u2014 github.com/sshihabb007", "https://github.com/sshihabb007");
        addDeveloperLinkButton(card, "LinkedIn \u2014 Mehedi Hasan Shihab", "https://www.linkedin.com/in/mehedi-hasan-shihab");
        addDeveloperLinkButton(card, "Email \u2014 sshihabb007@gmail.com", "mailto:sshihabb007@gmail.com");

        TextView foot = new TextView(this);
        foot.setText("Copyright \u00A9 2026 Mehedi Hasan Shihab \u2022 MIT Open-Source License");
        foot.setTextColor(colTextMuted());
        foot.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        foot.setPadding(0, dp(10), 0, 0);
        card.addView(foot);

        col.addView(card);
        sv.addView(col);
        return sv;
    }

    private View buildBottomNavigationBar() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(Color.parseColor(colBgBar()));
        nav.setPadding(dp(6), dp(8), dp(6), dp(10));

        String[] labels = new String[]{"Home", "Servers", "Audit", "Shield", "About"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView tv = new TextView(this);
            tv.setText(labels[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setPadding(dp(4), dp(8), dp(4), dp(8));
            tv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    switchTab(idx);
                }
            });
            mBottomNavButtons[i] = tv;
            nav.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return nav;
    }

    private void switchTab(int idx) {
        mActiveTab = idx;
        for (int i = 0; i < mTabContainers.length; i++) {
            if (mTabContainers[i] != null) {
                mTabContainers[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            }
            if (mBottomNavButtons[i] != null) {
                boolean active = (i == idx);
                mBottomNavButtons[i].setTextColor(active ? colAccentBlue() : colTextMuted());
                mBottomNavButtons[i].setBackground(active
                        ? roundRect(mLightTheme ? "#E0F2FE" : "#1B2838", mLightTheme ? "#0284C7" : "#2B4666", 10)
                        : null);
            }
        }
        if (idx == 1) renderServerRows();
        if (idx == 2) {
            refreshDiagnosticsViews();
            refreshLogsView();
        }
    }

    // =========================================================================
    // CONNECTION (OFF-UI-THREAD PROBING), RELAY SYNC, GEOIP & UPDATE CHECKER
    // =========================================================================
    private void triggerRelayCatalogSync() {
        mBgExecutor.execute(new Runnable() {
            @Override
            public void run() {
                final List<ShihabRelayNode> fetched = ShihabRelayService.fetchAllShihabPublicRelays();
                mPrefs.appendLog("SYSTEM", "Synced " + fetched.size() + " public relays (Monosans + Vakhov + ipspeed + VPN Gate).");
                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        mPublicRelays = fetched;
                        refreshDashboardUi();
                        if (mActiveTab == 1) renderServerRows();
                        if (mActiveTab == 2) refreshLogsView();
                    }
                });
            }
        });
    }

    private void triggerGeoIpAudit() {
        final boolean wasConnected = ShihabShieldVpnService.isShihabTunnelConnected();
        final String expected = wasConnected ? ShihabShieldVpnService.getShihabActiveCountryCode() : "";
        final String originIpSnapshot = mOriginGeo.publicIp;
        final String activeHostSnapshot = extractHostOnly(ShihabShieldVpnService.getLiveActiveHost());

        mBgExecutor.execute(new Runnable() {
            @Override
            public void run() {
                final ShihabGeoAudit audit = ShihabRelayService.verifyShihabGeoIp(expected, originIpSnapshot);

                // Cache verified country for any connected proxy that geolocated elsewhere
                if (wasConnected
                        && audit.geoMismatch
                        && !activeHostSnapshot.isEmpty()
                        && !audit.publicIp.equals(originIpSnapshot)
                        && audit.countryShort != null
                        && audit.countryShort.length() == 2
                        && !"--".equals(audit.countryShort)) {
                    mPrefs.recordVerifiedGeoForIp(activeHostSnapshot, audit.countryShort);
                    mPrefs.appendLog("VERIFY", "Recorded mis-geo host " + activeHostSnapshot
                            + " -> actual " + audit.countryShort + " (expected " + expected + ")");
                } else {
                    String statusTag = !wasConnected
                            ? "DIRECT"
                            : (audit.leakDetected ? "CHECK" : "PROTECTED");
                    mPrefs.appendLog("VERIFY", "[" + statusTag + "] Observed " + audit.publicIp
                            + " (" + audit.countryShort + ") via "
                            + (audit.providerSource.isEmpty() ? "public GeoIP" : audit.providerSource));
                }

                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        mCurrentGeo = audit;
                        if (!ShihabShieldVpnService.isShihabTunnelConnected()
                                && !"\u2014".equals(audit.publicIp)
                                && !audit.publicIp.isEmpty()) {
                            mOriginGeo = audit;
                        }
                        refreshDiagnosticsViews();
                        refreshDashboardUi();
                        if (mActiveTab == 2) refreshLogsView();
                    }
                });
            }
        });
    }

    private void triggerGitHubUpdateCheck() {
        mUpdateStatusText = "Checking GitHub Releases (HTTPS)...";
        updateStatusLabels();
        Toast.makeText(this, "Checking GitHub for updates...", Toast.LENGTH_SHORT).show();

        mBgExecutor.execute(new Runnable() {
            @Override
            public void run() {
                final ShihabUpdateCheckResult res =
                        ShihabRelayService.checkLatestGitHubRelease(ShihabModels.APP_VERSION);
                if (!res.errorMessage.isEmpty()) {
                    mPrefs.appendLog("SYSTEM", res.errorMessage);
                } else if (res.updateAvailable) {
                    mPrefs.appendLog("SYSTEM", "Update available: v" + res.latestVersion
                            + " (current v" + res.currentVersion + ")");
                } else {
                    mPrefs.appendLog("SYSTEM", "App is up to date (v" + res.currentVersion + ").");
                }

                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) return;
                        if (!res.errorMessage.isEmpty()) {
                            mUpdateStatusText = res.errorMessage;
                            updateStatusLabels();
                            Toast.makeText(ShihabMainActivity.this, res.errorMessage, Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (res.updateAvailable) {
                            mUpdateStatusText = "Update available: v" + res.latestVersion + " (installed v" + res.currentVersion + ")";
                            updateStatusLabels();
                            showUpdateAvailableDialog(res);
                        } else {
                            mUpdateStatusText = "Up to date (v" + res.currentVersion + " \u2022 latest v" + res.latestVersion + ")";
                            updateStatusLabels();
                            Toast.makeText(ShihabMainActivity.this,
                                    "MASTER VPN PRO v" + res.currentVersion + " is up to date.",
                                    Toast.LENGTH_SHORT).show();
                        }
                        if (mActiveTab == 2) refreshLogsView();
                    }
                });
            }
        });
    }

    private void updateStatusLabels() {
        if (mShieldUpdateStatus != null) mShieldUpdateStatus.setText(mUpdateStatusText);
        if (mAboutUpdateStatus != null) mAboutUpdateStatus.setText(mUpdateStatusText);
    }

    private void showUpdateAvailableDialog(final ShihabUpdateCheckResult res) {
        AlertDialog.Builder dlg = new AlertDialog.Builder(this)
                .setTitle("Update Available: v" + res.latestVersion)
                .setMessage("A newer release of MASTER VPN PRO is available on GitHub.\n\n"
                        + "Installed: v" + res.currentVersion + "\n"
                        + "Latest: v" + res.latestVersion + "\n\n"
                        + "Downloads open directly from official GitHub Releases.")
                .setNegativeButton("Later", null)
                .setNeutralButton("Release Page", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        openExternalUrl(res.releaseUrl);
                    }
                });

        if (res.apkDownloadUrl != null && !res.apkDownloadUrl.isEmpty()) {
            dlg.setPositiveButton("Download APK", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    openExternalUrl(res.apkDownloadUrl);
                }
            });
        } else {
            dlg.setPositiveButton("Open GitHub", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    openExternalUrl(res.releaseUrl);
                }
            });
        }
        dlg.show();
    }

    private void openExternalUrl(String url) {
        if (url == null || url.isEmpty()) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ex) {
            Toast.makeText(this, "Unable to open URL: " + ex.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void initiateShihabVpnConnect() {
        Intent prepareIntent = VpnService.prepare(this);
        if (prepareIntent != null) {
            startActivityForResult(prepareIntent, REQ_VPN_CONSENT);
            return;
        }
        requestNotificationsPermissionIfNeeded();
        startShihabVpnServiceAsync();
    }

    private void requestNotificationsPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIFICATIONS);
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VPN_CONSENT && resultCode == RESULT_OK) {
            requestNotificationsPermissionIfNeeded();
            startShihabVpnServiceAsync();
        } else if (requestCode == REQ_IKEV2_PROVISION && resultCode == RESULT_OK) {
            Toast.makeText(this, "Android IKEv2 VPN profile provisioned! Activate from system VPN settings.", Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Runs relay failover selection & parallel 1-RTT socket probing strictly OFF the Android UI main thread,
     * then launches ShihabShieldVpnService with up to 3 verified failover upstream endpoints.
     */
    private void startShihabVpnServiceAsync() {
        final int gen = ++mConnectGeneration;
        mConnecting = true;

        if (mConnectOrbButton != null) {
            mConnectOrbButton.setText("PROBING...");
            mConnectOrbButton.setBackground(roundRect("#0284C7", "#38BDF8", 48));
        }
        if (mTopStatusPill != null) {
            mTopStatusPill.setText("\u25CF Probing...");
            mTopStatusPill.setTextColor(colAccentBlue());
        }
        if (mDashModeTag != null) {
            mDashModeTag.setText("PROBING");
        }
        if (mBottomBannerText != null) {
            mBottomBannerText.setText("Probing fastest gateways...");
        }

        final List<ShihabRelayNode> allSnapshot = new ArrayList<ShihabRelayNode>();
        allSnapshot.addAll(mPrefs.getPrivateRelays());
        allSnapshot.addAll(mPublicRelays);

        final String targetCc = mPrefs.getSelectedCountry();
        final ShihabRelayNode specificNode = mSelectedSpecificNode;
        final boolean dynamicRotation = mPrefs.isDynamicRotationEnabled();
        final Set<String> recentHosts = mPrefs.getRecentHosts();
        final Map<String, String> verifiedGeo = mPrefs.getVerifiedGeoByIp();
        final String dnsProvider = mPrefs.getDnsProvider();
        final boolean attachProxy = mPrefs.isProxyAttachmentEnabled();
        final String bypassCsv = mPrefs.getBypassPackagesCsv();

        mBgExecutor.execute(new Runnable() {
            @Override
            public void run() {
                List<ShihabRelayNode> selectedRelays = new ArrayList<ShihabRelayNode>();
                if (specificNode != null) {
                    int rtt = ShihabRelayService.measureDirectTcpSingleRttMs(
                            specificNode.host, specificNode.port > 0 ? specificNode.port : 443, 900);
                    if (rtt > 0) specificNode.pingMs = rtt;
                    selectedRelays.add(specificNode);
                    // Only append public failover backups when the chosen node is not a dedicated Private Proxy
                    if (!"PRIVATE_PROXY".equals(specificNode.sourceType)) {
                        List<ShihabRelayNode> backups = ShihabRelayService.selectOrderedFailoverRelays(
                                allSnapshot, specificNode.countryShort, true, dynamicRotation, recentHosts, verifiedGeo, 3);
                        for (ShihabRelayNode b : backups) {
                            if (selectedRelays.size() >= 3) break;
                            if (!(b.host.equals(specificNode.host) && b.port == specificNode.port)) {
                                selectedRelays.add(b);
                            }
                        }
                    }
                } else {
                    selectedRelays = ShihabRelayService.selectOrderedFailoverRelays(
                            allSnapshot, targetCc, true, dynamicRotation, recentHosts, verifiedGeo, 3);
                }

                final List<UpstreamEndpoint> upstreams = new ArrayList<UpstreamEndpoint>();
                for (ShihabRelayNode n : selectedRelays) {
                    if ("OPEN_PROXY".equals(n.sourceType) || "PRIVATE_PROXY".equals(n.sourceType)) {
                        if (n.host != null && !n.host.isEmpty() && n.port > 0 && n.port <= 65535) {
                            upstreams.add(new UpstreamEndpoint(
                                    n.host, n.port, n.useTls, n.username, n.password));
                            if (upstreams.size() >= 3) break;
                        }
                    }
                }

                final ShihabRelayNode primary = selectedRelays.isEmpty() ? null : selectedRelays.get(0);
                final ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(
                        primary != null ? primary.countryShort : targetCc,
                        primary != null ? primary.countryLong : "");
                final int primaryPing = (primary != null && primary.pingMs > 0 && primary.pingMs < 900)
                        ? primary.pingMs
                        : mLastPingMs;

                mUiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || gen != mConnectGeneration || !mConnecting) {
                            return;
                        }
                        mConnecting = false;
                        mLastPingMs = primaryPing;

                        UpstreamEndpoint firstEp = upstreams.isEmpty() ? null : upstreams.get(0);
                        if (firstEp != null) {
                            mPrefs.recordRecentHost(firstEp.host);
                        }

                        Intent svc = new Intent(ShihabMainActivity.this, ShihabShieldVpnService.class);
                        svc.setAction(ShihabShieldVpnService.ACTION_CONNECT);
                        svc.putExtra(ShihabShieldVpnService.EXTRA_COUNTRY, meta.code);
                        svc.putExtra(ShihabShieldVpnService.EXTRA_COUNTRY_LONG, meta.name);
                        svc.putExtra(ShihabShieldVpnService.EXTRA_DNS, dnsProvider);
                        svc.putExtra(ShihabShieldVpnService.EXTRA_ATTACH_PROXY, attachProxy);
                        svc.putExtra(ShihabShieldVpnService.EXTRA_BYPASS_PKGS, bypassCsv);
                        svc.putExtra(ShihabShieldVpnService.EXTRA_UPSTREAM_LIST_JSON,
                                ShihabLocalAuthProxyServer.serializeEndpoints(upstreams));

                        // Backward-compatible single-proxy extras
                        if (firstEp != null) {
                            svc.putExtra(ShihabShieldVpnService.EXTRA_HOST, firstEp.host);
                            svc.putExtra(ShihabShieldVpnService.EXTRA_PORT, firstEp.port);
                            svc.putExtra(ShihabShieldVpnService.EXTRA_PROXY_HOST, firstEp.host);
                            svc.putExtra(ShihabShieldVpnService.EXTRA_PROXY_PORT, firstEp.port);
                            svc.putExtra(ShihabShieldVpnService.EXTRA_PROXY_USER, firstEp.username);
                            svc.putExtra(ShihabShieldVpnService.EXTRA_PROXY_PASS, firstEp.password);
                            svc.putExtra(ShihabShieldVpnService.EXTRA_PROXY_TLS, firstEp.useTls);
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            startForegroundService(svc);
                        } else {
                            startService(svc);
                        }

                        mUiHandler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                if (!isFinishing()) {
                                    refreshDashboardUi();
                                    triggerGeoIpAudit();
                                }
                            }
                        }, 800L);
                    }
                });
            }
        });
    }

    private void disconnectShihabVpn() {
        mConnectGeneration++;
        mConnecting = false;
        Intent svc = new Intent(this, ShihabShieldVpnService.class);
        svc.setAction(ShihabShieldVpnService.ACTION_DISCONNECT);
        startService(svc);
        mUiHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing()) {
                    refreshDashboardUi();
                    triggerGeoIpAudit();
                }
            }
        }, 450L);
    }

    private void rotateShihabGatewayIp() {
        mSelectedSpecificNode = null;
        mPrefs.setDynamicRotationEnabled(true);
        Toast.makeText(this, "Probing & rotating to a fresh gateway IP...", Toast.LENGTH_SHORT).show();
        initiateShihabVpnConnect();
    }

    private String buildRouteStripText(boolean connected, ShihabCountryInfo exitMeta) {
        String origCc = (mOriginGeo.countryShort == null || mOriginGeo.countryShort.isEmpty())
                ? "--" : mOriginGeo.countryShort;
        String origIp = (mOriginGeo.publicIp == null || mOriginGeo.publicIp.isEmpty())
                ? "\u2014" : mOriginGeo.publicIp;

        String exitCc = exitMeta.code;
        String exitIp = connected
                ? (!ShihabShieldVpnService.getLiveActiveHost().isEmpty()
                    ? extractHostOnly(ShihabShieldVpnService.getLiveActiveHost())
                    : mCurrentGeo.publicIp)
                : exitMeta.city;
        String clock = ShihabModels.formatCountryUtcClock(exitMeta.utcMinutes);
        return "Origin: " + origCc + " (" + origIp + ")  \u2192  Exit: " + exitCc + " (" + exitIp + ")  \u2022  " + clock;
    }

    private static String extractHostOnly(String hostPort) {
        if (hostPort == null) return "";
        String s = hostPort.trim();
        int idx = s.lastIndexOf(':');
        if (idx > 0 && !s.contains("]")) {
            return s.substring(0, idx);
        }
        return s;
    }

    private void refreshDashboardUi() {
        if (mTopStatusPill == null || mConnectOrbButton == null) return;

        boolean connected = ShihabShieldVpnService.isShihabTunnelConnected();
        String cc = connected
                ? ShihabShieldVpnService.getShihabActiveCountryCode()
                : mPrefs.getSelectedCountry();
        ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(cc, "");

        if (mConnecting) {
            mTopStatusPill.setText("\u25CF Probing...");
            mTopStatusPill.setTextColor(colAccentBlue());
            mTopStatusPill.setBackground(roundRect(mLightTheme ? "#E0F2FE" : "#182A3E", "#0284C7", 14));
        } else if (connected) {
            mTopStatusPill.setText("\u25CF Protected (" + meta.code + ")");
            mTopStatusPill.setTextColor(colAccentGreen());
            mTopStatusPill.setBackground(roundRect(mLightTheme ? "#ECFDF5" : "#102B23", "#10B981", 14));
        } else {
            mTopStatusPill.setText("\u25CF Disconnected");
            mTopStatusPill.setTextColor(colTextMuted());
            mTopStatusPill.setBackground(roundRect(colBgRow(), colBorderCard(), 14));
        }

        mDashCcBadge.setText(meta.code);
        mDashLocTitle.setText(meta.name + (meta.hasStreaming ? "  \u2022  4K" : ""));
        mDashLocSubtitle.setText(connected
                ? ShihabShieldVpnService.getShihabActiveModeSummary()
                : (meta.city + " \u2022 " + ShihabModels.formatCountryUtcClock(meta.utcMinutes)
                + " \u2022 " + mPublicRelays.size() + " live relays"));

        String routeText = buildRouteStripText(connected, meta);
        if (mHomeRouteStrip != null) mHomeRouteStrip.setText(routeText);
        if (mAuditRouteStrip != null) mAuditRouteStrip.setText(routeText);

        if (mConnecting) {
            mDashModeTag.setText("PROBING");
        } else {
            mDashModeTag.setText(connected ? "ACTIVE TUNNEL" : "READY");
        }

        String activeHost = ShihabShieldVpnService.getLiveActiveHost();
        if (activeHost == null || activeHost.isEmpty()) {
            activeHost = ShihabShieldVpnService.getShihabActiveEndpoint();
        }
        int localPort = ShihabShieldVpnService.getLiveLocalProxyPort();
        if (connected) {
            mDashIpVal.setText(localPort > 0
                    ? (activeHost + " (via :" + localPort + ")")
                    : activeHost);
            mDashLiveRateVal.setText(
                    ShihabShieldVpnService.formatRate(ShihabShieldVpnService.getLiveDownBps()) + " \u2193  |  "
                    + ShihabShieldVpnService.formatRate(ShihabShieldVpnService.getLiveUpBps()) + " \u2191");
            mDashTrafficVal.setText(
                    ShihabShieldVpnService.formatBytes(ShihabShieldVpnService.getLiveRxBytes()) + " \u2193  |  "
                    + ShihabShieldVpnService.formatBytes(ShihabShieldVpnService.getLiveTxBytes()) + " \u2191");
        } else {
            mDashIpVal.setText(mCurrentGeo.publicIp);
            mDashLiveRateVal.setText(mPeakMbps > 0.0
                    ? String.format(Locale.US, "Peak %.1f Mbps (Idle)", mPeakMbps)
                    : "0 B/s \u2193  |  0 B/s \u2191");
            mDashTrafficVal.setText("0 B \u2193  |  0 B \u2191");
        }

        mDashPingVal.setText(mLastPingMs + " ms");

        long connectedElapsedStart = ShihabShieldVpnService.getLiveConnectedSinceMs();
        if (connected && connectedElapsedStart > 0L) {
            long sec = Math.max(0L, (SystemClock.elapsedRealtime() - connectedElapsedStart) / 1000L);
            mDashTimerVal.setText(ShihabShieldVpnService.formatDurationHms(sec));
        } else {
            mDashTimerVal.setText("00:00:00");
        }

        if (mConnecting) {
            mConnectOrbButton.setText("PROBING...");
            mConnectOrbButton.setBackground(roundRect("#0284C7", "#38BDF8", 48));
            mBottomBannerText.setText("Probing fastest gateways...");
        } else if (connected) {
            mConnectOrbButton.setText("DISCONNECT");
            mConnectOrbButton.setBackground(roundRect("#10B981", "#34D399", 48));
            mBottomBannerText.setText("Protected via " + meta.name + " (" + activeHost + ")");
        } else {
            mConnectOrbButton.setText("CONNECT");
            mConnectOrbButton.setBackground(roundRect("#1DA1F2", "#38BDF8", 48));
            mBottomBannerText.setText("Select any of 250 ISO locations or tap Connect");
        }

        if (mGlobeView != null) {
            mGlobeView.setRouteEndpoints(mOriginGeo.lat, mOriginGeo.lon, meta.lat, meta.lon, connected);
        }
    }

    private void refreshDiagnosticsViews() {
        if (mDiagIpVal == null) return;
        boolean connected = ShihabShieldVpnService.isShihabTunnelConnected();
        String cc = connected
                ? ShihabShieldVpnService.getShihabActiveCountryCode()
                : mPrefs.getSelectedCountry();
        ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(cc, "");

        if (mAuditRouteStrip != null) {
            mAuditRouteStrip.setText(buildRouteStripText(connected, meta));
        }
        mDiagIpVal.setText(mCurrentGeo.publicIp);
        String prov = mCurrentGeo.providerSource.isEmpty() ? "" : (" [" + mCurrentGeo.providerSource + "]");
        mDiagRouteVal.setText(mCurrentGeo.countryLong
                + (mCurrentGeo.cityName.isEmpty() ? "" : (" \u2022 " + mCurrentGeo.cityName))
                + prov);
        mDiagIspVal.setText(mCurrentGeo.ispName);

        if (!connected) {
            mDiagLeakBadge.setText("DIRECT ISP");
            stylePillButton(mDiagLeakBadge, false);
        } else if (mCurrentGeo.geoMismatch && !mCurrentGeo.publicIp.equals(mOriginGeo.publicIp)) {
            mDiagLeakBadge.setText("GEO MISMATCH");
            mDiagLeakBadge.setTextColor(Color.parseColor("#F59E0B"));
            mDiagLeakBadge.setBackground(roundRect(mLightTheme ? "#FEF3C7" : "#2D2411", "#F59E0B", 8));
        } else if (mCurrentGeo.leakDetected) {
            mDiagLeakBadge.setText("CHECK PROXY");
            mDiagLeakBadge.setTextColor(Color.parseColor("#EF4444"));
            mDiagLeakBadge.setBackground(roundRect(mLightTheme ? "#FEE2E2" : "#2D1518", "#EF4444", 8));
        } else {
            mDiagLeakBadge.setText("PROTECTED");
            mDiagLeakBadge.setTextColor(colAccentGreen());
            mDiagLeakBadge.setBackground(roundRect(mLightTheme ? "#ECFDF5" : "#102B23", "#10B981", 8));
        }
    }

    private void renderServerRows() {
        if (mServerRowsContainer == null) return;
        mServerRowsContainer.removeAllViews();

        boolean includeExtended = mPrefs.isShowExtendedCatalog();
        boolean streamingOnly = mPrefs.isStreamingOnly();
        List<ShihabRelayNode> privs = mPrefs.getPrivateRelays();

        List<ShihabRelayNode> combined = new ArrayList<ShihabRelayNode>();
        combined.addAll(privs);
        combined.addAll(mPublicRelays);

        List<ShihabCountryHub> hubs = ShihabModels.buildShihabCountryHubs(
                combined, includeExtended, streamingOnly, true);
        int catalogTotal = ShihabModels.getCatalogCountryCount(includeExtended);
        int liveCountryCount = 0;
        for (ShihabCountryHub hub : hubs) {
            if (hub.totalCount() > 0) liveCountryCount++;
        }

        mServerSummarySub.setText(hubs.size() + " of " + catalogTotal + " ISO shown ("
                + liveCountryCount + " live) \u2022 " + mPublicRelays.size()
                + " relays \u2022 " + privs.size() + " private");

        if ("COUNTRIES".equals(mServerViewMode)) {
            int shown = 0;
            for (final ShihabCountryHub hub : hubs) {
                if (!"ALL".equals(mRegionFilter) && !mRegionFilter.equals(hub.regionGroup)) continue;
                if (!mSearchQuery.isEmpty()
                        && !hub.countryLong.toLowerCase(Locale.US).contains(mSearchQuery)
                        && !hub.countryShort.toLowerCase(Locale.US).contains(mSearchQuery)
                        && !hub.cityName.toLowerCase(Locale.US).contains(mSearchQuery)) {
                    continue;
                }
                String title = hub.countryLong
                        + (hub.hasStreaming ? "  [4K]" : "")
                        + (!hub.official ? "  (ISO)" : "");
                String sub = hub.totalCount() > 0
                        ? (hub.cityName + " \u2022 " + hub.proxyCount + " proxy / " + hub.ovpnCount + " .ovpn")
                        : (hub.cityName + " \u2022 DNS Shield / Private Ready");
                String badge = hub.totalCount() > 0 && hub.bestPingMs > 0
                        ? (hub.bestPingMs + " ms")
                        : "SHIELD";
                mServerRowsContainer.addView(buildServerRowView(
                        hub.countryShort,
                        title,
                        sub,
                        badge,
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                mSelectedSpecificNode = null;
                                mPrefs.setSelectedCountry(hub.countryShort);
                                switchTab(0);
                                initiateShihabVpnConnect();
                            }
                        },
                        null));
                if (++shown >= 260) break;
            }
        } else if ("PROXIES".equals(mServerViewMode)) {
            int shown = 0;
            for (final ShihabRelayNode n : mPublicRelays) {
                if (!"OPEN_PROXY".equals(n.sourceType)) continue;
                if (streamingOnly && !n.streamingReady) continue;
                if (!"ALL".equals(mRegionFilter) && !mRegionFilter.equals(n.regionGroup)) continue;
                if (!mSearchQuery.isEmpty()
                        && !n.countryLong.toLowerCase(Locale.US).contains(mSearchQuery)
                        && !n.countryShort.toLowerCase(Locale.US).contains(mSearchQuery)
                        && !n.host.toLowerCase(Locale.US).contains(mSearchQuery)) {
                    continue;
                }
                mServerRowsContainer.addView(buildServerRowView(
                        n.countryShort,
                        n.countryLong + " \u2022 " + n.cityName + (n.streamingReady ? " [4K]" : ""),
                        n.protocol + " \u2022 " + n.host + ":" + n.port,
                        n.pingMs + " ms",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                mSelectedSpecificNode = n;
                                mPrefs.setSelectedCountry(n.countryShort);
                                switchTab(0);
                                initiateShihabVpnConnect();
                            }
                        },
                        null));
                if (++shown >= 100) break;
            }
        } else if ("OVPN".equals(mServerViewMode)) {
            int shown = 0;
            for (final ShihabRelayNode n : mPublicRelays) {
                if (n.ovpnConfigBase64 == null || n.ovpnConfigBase64.isEmpty()) continue;
                if (streamingOnly && !n.streamingReady) continue;
                if (!"ALL".equals(mRegionFilter) && !mRegionFilter.equals(n.regionGroup)) continue;
                if (!mSearchQuery.isEmpty()
                        && !n.countryLong.toLowerCase(Locale.US).contains(mSearchQuery)
                        && !n.countryShort.toLowerCase(Locale.US).contains(mSearchQuery)
                        && !n.host.toLowerCase(Locale.US).contains(mSearchQuery)) {
                    continue;
                }
                mServerRowsContainer.addView(buildServerRowView(
                        n.countryShort,
                        n.countryLong + " (.ovpn)",
                        n.host + " \u2022 " + n.speedMbps + " Mbps \u2022 Tap to Export/Open",
                        "EXPORT",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                shareOrCopyOvpnProfile(n);
                            }
                        },
                        null));
                if (++shown >= 100) break;
            }
        } else {
            if (privs.isEmpty()) {
                TextView empty = new TextView(this);
                empty.setText("No private servers added yet. Tap '+ Private' above to add an Authenticated HTTP/HTTPS Proxy (routed via 127.0.0.1 Local Relay) or Android 11+ IKEv2 VPN.");
                empty.setTextColor(colTextMuted());
                empty.setPadding(dp(10), dp(18), dp(10), dp(18));
                mServerRowsContainer.addView(empty);
            }
            for (final ShihabRelayNode p : privs) {
                String protoTag = p.protocol
                        + (p.useTls ? "+TLS" : "")
                        + (p.username != null && !p.username.isEmpty() ? "+AUTH" : "");
                mServerRowsContainer.addView(buildServerRowView(
                        p.countryShort,
                        p.title.isEmpty() ? (p.countryLong + " Private") : p.title,
                        protoTag + " \u2022 " + p.host + ":" + p.port + " (long-press to delete)",
                        "CONNECT",
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                if ("PRIVATE_IKEV2".equals(p.sourceType)) {
                                    try {
                                        Intent prov = ShihabShieldVpnService.provisionShihabPrivateIkev2(
                                                ShihabMainActivity.this,
                                                p.host,
                                                p.username.isEmpty() ? p.host : p.username,
                                                p.password);
                                        if (prov != null) {
                                            startActivityForResult(prov, REQ_IKEV2_PROVISION);
                                        } else {
                                            Toast.makeText(ShihabMainActivity.this,
                                                    "IKEv2 profile already provisioned in Android VPN settings.",
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    } catch (Exception ex) {
                                        Toast.makeText(ShihabMainActivity.this, ex.getMessage(), Toast.LENGTH_LONG).show();
                                    }
                                } else {
                                    mSelectedSpecificNode = p;
                                    mPrefs.setSelectedCountry(p.countryShort);
                                    switchTab(0);
                                    initiateShihabVpnConnect();
                                }
                            }
                        },
                        new View.OnLongClickListener() {
                            @Override
                            public boolean onLongClick(View v) {
                                confirmDeletePrivateServer(p);
                                return true;
                            }
                        }));
            }
        }
    }

    private void confirmDeletePrivateServer(final ShihabRelayNode node) {
        new AlertDialog.Builder(this)
                .setTitle("Remove Private Gateway?")
                .setMessage("Delete " + (node.title.isEmpty() ? node.host : node.title) + " (" + node.host + ":" + node.port + ")?")
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        List<ShihabRelayNode> list = mPrefs.getPrivateRelays();
                        List<ShihabRelayNode> kept = new ArrayList<ShihabRelayNode>();
                        for (ShihabRelayNode item : list) {
                            if (!node.id.equals(item.id)) {
                                kept.add(item);
                            }
                        }
                        mPrefs.savePrivateRelays(kept);
                        if (mSelectedSpecificNode != null && node.id.equals(mSelectedSpecificNode.id)) {
                            mSelectedSpecificNode = null;
                        }
                        renderServerRows();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void shareOrCopyOvpnProfile(ShihabRelayNode node) {
        String ovpn = ShihabRelayService.decodeShihabOvpnText(node);
        if (ovpn.isEmpty()) {
            Toast.makeText(this, "Unable to decode .ovpn payload.", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("MasterVpnPro.ovpn", ovpn));
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "MasterVpnPro_" + node.countryShort + "_" + node.host + ".ovpn");
        send.putExtra(Intent.EXTRA_TEXT, ovpn);
        startActivity(Intent.createChooser(send, "Export .ovpn Profile (Copied to Clipboard)"));
    }

    private void showAddPrivateServerDialog() {
        ScrollView formScroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(12), dp(18), dp(6));

        final Spinner typeSpin = new Spinner(this);
        final String[] types = new String[]{
                "Private HTTP/HTTPS Proxy (Local Auth Relay)",
                "Private IKEv2/IPsec PSK (Android 11+)"
        };
        typeSpin.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, types));
        form.addView(typeSpin);

        final EditText titleIn = new EditText(this);
        titleIn.setHint("Label (e.g. US Dedicated Auth Proxy)");
        form.addView(titleIn);

        final EditText ccIn = new EditText(this);
        ccIn.setHint("2-Letter ISO Country Code (e.g. US, GB, DE)");
        ccIn.setText("US");
        form.addView(ccIn);

        final EditText hostIn = new EditText(this);
        hostIn.setHint("Server Host / IP (e.g. proxy.example.com)");
        form.addView(hostIn);

        final EditText portIn = new EditText(this);
        portIn.setHint("Port (e.g. 8080, 443, or 500)");
        portIn.setInputType(InputType.TYPE_CLASS_NUMBER);
        portIn.setText("8080");
        form.addView(portIn);

        final EditText userIn = new EditText(this);
        userIn.setHint("Username or IKEv2 Identity (optional)");
        form.addView(userIn);

        final EditText passIn = new EditText(this);
        passIn.setHint("Password or IKEv2 PSK (optional)");
        passIn.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(passIn);

        final CheckBox tlsCheck = new CheckBox(this);
        tlsCheck.setText("Use HTTPS TLS connection to upstream proxy");
        tlsCheck.setChecked(false);
        form.addView(tlsCheck);

        typeSpin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                tlsCheck.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        formScroll.addView(form);

        new AlertDialog.Builder(this)
                .setTitle("Add Private VPN / Auth Proxy")
                .setView(formScroll)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String host = hostIn.getText().toString().trim();
                        if (host.isEmpty()) {
                            Toast.makeText(ShihabMainActivity.this, "Host is required.", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        int port = 8080;
                        try { port = Integer.parseInt(portIn.getText().toString().trim()); } catch (Exception ignored) {}
                        if (port <= 0 || port > 65535) port = 8080;

                        boolean isIkev2 = typeSpin.getSelectedItemPosition() == 1;
                        boolean useTls = !isIkev2 && tlsCheck.isChecked();
                        ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(ccIn.getText().toString(), "");

                        ShihabRelayNode node = new ShihabRelayNode();
                        node.id = "priv-" + UUID.randomUUID().toString();
                        node.sourceType = isIkev2 ? "PRIVATE_IKEV2" : "PRIVATE_PROXY";
                        node.protocol = isIkev2 ? "IKEv2" : (useTls ? "HTTPS" : "HTTP");
                        node.useTls = useTls;
                        node.title = titleIn.getText().toString().trim();
                        node.countryShort = meta.code;
                        node.countryLong = meta.name;
                        node.cityName = meta.city;
                        node.regionGroup = meta.region;
                        node.host = host;
                        node.port = port;
                        node.username = userIn.getText().toString().trim();
                        node.password = passIn.getText().toString();
                        node.streamingReady = meta.hasStreaming;
                        node.lat = meta.lat;
                        node.lon = meta.lon;

                        List<ShihabRelayNode> list = mPrefs.getPrivateRelays();
                        list.add(0, node);
                        mPrefs.savePrivateRelays(list);
                        mPrefs.appendLog("SYSTEM", "Saved private " + node.protocol + " gateway " + node.host + ":" + node.port);
                        mServerViewMode = "PRIVATE";
                        renderServerRows();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshLogsView() {
        if (mLogsBox == null) return;
        String raw = mPrefs.getLogsText();
        if (raw == null || raw.trim().isEmpty()) {
            mLogsBox.setText("No activity logs yet.");
            return;
        }

        String[] lines = raw.split("\n");
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        int matched = 0;

        int tsCol = colTextMuted();
        int tunnelCol = colAccentGreen();
        int verifyCol = colAccentBlue();
        int systemCol = Color.parseColor(mLightTheme ? "#D97706" : "#F59E0B");
        int warnCol = Color.parseColor(mLightTheme ? "#DC2626" : "#F87171");
        int bodyCol = colTextBody();

        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;

            if (!matchesLogFilter(line, mLogFilter)) continue;

            if (matched > 0) ssb.append('\n');
            matched++;

            int start = ssb.length();
            ssb.append(line);
            int end = ssb.length();

            // Colorize [HH:mm:ss] timestamp prefix
            int firstClose = line.indexOf(']');
            int catOpen = firstClose > 0 ? line.indexOf('[', firstClose + 1) : line.indexOf('[');
            int catClose = catOpen >= 0 ? line.indexOf(']', catOpen + 1) : -1;

            if (firstClose > 0 && catOpen > firstClose) {
                ssb.setSpan(new ForegroundColorSpan(tsCol), start, start + firstClose + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }

            if (catOpen >= 0 && catClose > catOpen) {
                String cat = line.substring(catOpen + 1, catClose).toUpperCase(Locale.US);
                int tagCol = systemCol;
                if ("TUNNEL".equals(cat)) tagCol = tunnelCol;
                else if ("VERIFY".equals(cat) || "SPEED".equals(cat)) tagCol = verifyCol;
                ssb.setSpan(new ForegroundColorSpan(tagCol), start + catOpen, start + catClose + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                String upperBody = line.substring(catClose + 1).toUpperCase(Locale.US);
                boolean isWarn = upperBody.contains("FAIL") || upperBody.contains("MIS-GEO")
                        || upperBody.contains("CHECK") || upperBody.contains("ERROR");
                ssb.setSpan(new ForegroundColorSpan(isWarn ? warnCol : bodyCol),
                        start + catClose + 1, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else {
                ssb.setSpan(new ForegroundColorSpan(bodyCol), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }

        if (matched == 0) {
            mLogsBox.setText("No [" + mLogFilter + "] events recorded yet.");
        } else {
            mLogsBox.setText(ssb);
        }
    }

    private static boolean matchesLogFilter(String line, String filter) {
        if ("ALL".equals(filter)) return true;
        String upper = line.toUpperCase(Locale.US);
        if ("VERIFY".equals(filter)) {
            return upper.contains("[VERIFY]") || upper.contains("[SPEED]");
        }
        return upper.contains("[" + filter + "]");
    }

    // =========================================================================
    // SMALL WIDGET HELPERS
    // =========================================================================
    private TextView makeRouteStripView() {
        TextView tv = new TextView(this);
        tv.setText("Origin: -- (\u2014)  \u2192  Exit: US  \u2022  --:--");
        tv.setTextColor(colAccentBlue());
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.6f);
        tv.setPadding(dp(10), dp(6), dp(10), dp(6));
        tv.setBackground(roundRect(colBgStrip(), colBorderStrip(), 8));
        return tv;
    }

    private ArrayAdapter<String> createThemedSpinnerAdapter(String[] items) {
        return new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(colTextPrimary());
                    ((TextView) v).setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                }
                return v;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(colTextPrimary());
                    v.setBackgroundColor(Color.parseColor(colBgCard()));
                }
                return v;
            }
        };
    }

    private LinearLayout makeBentoCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(roundRect(colBgCard(), colBorderCard(), 12));
        return card;
    }

    private TextView addMetricLine(LinearLayout parent, String label, String initialVal) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(3), 0, dp(3));

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(colTextMuted());
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
        row.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView v = new TextView(this);
        v.setText(initialVal);
        v.setTextColor(colTextPrimary());
        v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
        row.addView(v);

        parent.addView(row);
        return v;
    }

    private View buildServerRowView(
            String cc,
            String title,
            String sub,
            String rightBadge,
            View.OnClickListener onClick,
            View.OnLongClickListener onLongClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        row.setBackground(roundRect(colBgRow(), colBorderRow(), 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = dp(6);
        row.setLayoutParams(rlp);
        row.setOnClickListener(onClick);
        if (onLongClick != null) {
            row.setOnLongClickListener(onLongClick);
        }

        TextView badge = new TextView(this);
        badge.setText(cc);
        badge.setTextColor(Color.WHITE);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        badge.setBackground(roundRect(mLightTheme ? "#0284C7" : "#22324A", "#38BDF8", 17));
        row.addView(badge, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(10), 0, dp(8), 0);

        TextView t1 = new TextView(this);
        t1.setText(title);
        t1.setTextColor(colTextPrimary());
        t1.setTypeface(Typeface.DEFAULT_BOLD);
        t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.8f);
        texts.addView(t1);

        TextView t2 = new TextView(this);
        t2.setText(sub);
        t2.setTextColor(colTextMuted());
        t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.6f);
        texts.addView(t2);
        row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tag = makeSmallPillButton(rightBadge, false);
        row.addView(tag);
        return row;
    }

    private void addDeveloperLinkButton(LinearLayout parent, String label, final String url) {
        Button b = makeActionButton(label, colActionLinkBg());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openExternalUrl(url);
            }
        });
        parent.addView(b, lp);
    }

    private TextView makeSmallPillButton(String text, boolean active) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(9), dp(4), dp(9), dp(4));
        stylePillButton(tv, active);
        return tv;
    }

    private void stylePillButton(TextView tv, boolean active) {
        if (mLightTheme) {
            tv.setTextColor(active ? Color.parseColor("#0369A1") : Color.parseColor("#475569"));
            tv.setBackground(active
                    ? roundRect("#E0F2FE", "#0284C7", 8)
                    : roundRect("#F1F5F9", "#CBD5E1", 8));
        } else {
            tv.setTextColor(active ? Color.parseColor("#7DD3FC") : Color.parseColor("#A5AEBD"));
            tv.setBackground(active
                    ? roundRect("#182A3E", "#1DA1F2", 8)
                    : roundRect("#20242E", "#2E3442", 8));
        }
    }

    private Button makeActionButton(String text, String bgHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        b.setBackground(roundRect(bgHex, colActionBorder(), 8));
        return b;
    }

    private GradientDrawable roundRect(String fillHex, String strokeHex, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(fillHex));
        gd.setCornerRadius(dp(radiusDp));
        gd.setStroke(dp(1), Color.parseColor(strokeHex));
        return gd;
    }

    private View spaceV(int heightDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return v;
    }

    private View spaceH(int widthDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(widthDp), dp(1)));
        return v;
    }

    private int dp(int val) {
        return Math.round(val * getResources().getDisplayMetrics().density);
    }
}
