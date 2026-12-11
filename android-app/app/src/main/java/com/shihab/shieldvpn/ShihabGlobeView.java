package com.shihab.shieldvpn;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

/**
 * Shihab Shield VPN — Interactive Touch-Rotatable 3D Fibonacci Globe & Cyber Shield View (v1.4.0).
 * Supports 3D, Shield (3 counter-rotating tilted orbital rings + geodesic glow aura), Orbit,
 * and 2D Equirectangular camera modes, Dark/Light theme palettes, and multi-packet animated
 * Origin -> Exit great-circle arcs.
 * Engineered by Mehedi Hasan Shihab (sshihabb007).
 */
public class ShihabGlobeView extends View {

    private static final int NUM_POINTS = 720;
    private final float[] mBaseLat = new float[NUM_POINTS];
    private final float[] mBaseLon = new float[NUM_POINTS];
    private final boolean[] mIsLand = new boolean[NUM_POINTS];

    private float mRotYaw = -0.55f;
    private float mRotPitch = 0.28f;
    private float mLastTouchX;
    private float mLastTouchY;
    private boolean mDragging = false;
    private float mAnimPhase = 0f;

    private String mCameraMode = "3D"; // 3D | Shield | Orbit | 2D
    private boolean mConnected = false;
    private boolean mLightTheme = false;
    private double mOriginLat = 23.81;
    private double mOriginLon = 90.41;
    private double mTargetLat = 40.71;
    private double mTargetLon = -74.01;

    private final Paint mSpherePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mAuraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mArcGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mArcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mMarkerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mReusablePath = new Path();

    private final Runnable mTicker = new Runnable() {
        @Override
        public void run() {
            if (!isAttachedToWindow()) return;
            mAnimPhase += 0.045f;
            if (!mDragging && !"2D".equals(mCameraMode)) {
                float speed = "Orbit".equals(mCameraMode) ? 0.018f
                        : ("Shield".equals(mCameraMode) ? 0.008f : 0.005f);
                mRotYaw += speed;
            }
            invalidate();
            postDelayed(this, 36L);
        }
    };

    public ShihabGlobeView(Context context) {
        super(context);
        initFibonacciSphere();

        mSpherePaint.setStyle(Paint.Style.FILL);
        mAuraPaint.setStyle(Paint.Style.FILL);

        mRimPaint.setStyle(Paint.Style.STROKE);
        mRimPaint.setStrokeWidth(2.4f);

        mRingPaint.setStyle(Paint.Style.STROKE);
        mRingPaint.setStrokeWidth(2.1f);

        mGridPaint.setStyle(Paint.Style.STROKE);
        mGridPaint.setStrokeWidth(1.2f);

        mArcGlowPaint.setStyle(Paint.Style.STROKE);
        mArcGlowPaint.setStrokeWidth(7.5f);
        mArcGlowPaint.setStrokeCap(Paint.Cap.ROUND);

        mArcPaint.setStyle(Paint.Style.STROKE);
        mArcPaint.setStrokeWidth(3.2f);
        mArcPaint.setStrokeCap(Paint.Cap.ROUND);

        applyThemeColors();
    }

    private void initFibonacciSphere() {
        final double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        for (int i = 0; i < NUM_POINTS; i++) {
            double y = 1.0 - (i / (double) (NUM_POINTS - 1)) * 2.0;
            double latDeg = Math.toDegrees(Math.asin(y));
            double theta = goldenAngle * i;
            double lonDeg = ((Math.toDegrees(theta) % 360.0) + 540.0) % 360.0 - 180.0;
            mBaseLat[i] = (float) latDeg;
            mBaseLon[i] = (float) lonDeg;
            mIsLand[i] = approxContinentalLand(latDeg, lonDeg);
        }
    }

    private static boolean approxContinentalLand(double lat, double lon) {
        if (lat >= 15 && lat <= 70 && lon >= -165 && lon <= -55) return true;
        if (lat >= -55 && lat <= 14 && lon >= -82 && lon <= -35) return true;
        if (lat >= 36 && lat <= 70 && lon >= -10 && lon <= 45) return true;
        if (lat >= -35 && lat <= 36 && lon >= -17 && lon <= 51) return true;
        if (lat >= 8 && lat <= 72 && lon >= 45 && lon <= 146) return true;
        if (lat >= -10 && lat <= 22 && lon >= 95 && lon <= 140) return true;
        if (lat >= -42 && lat <= -11 && lon >= 113 && lon <= 154) return true;
        return false;
    }

    private void applyThemeColors() {
        mSpherePaint.setColor(mLightTheme
                ? Color.parseColor("#E6F0FA")
                : Color.parseColor("#111722"));
    }

    public void setLightTheme(boolean light) {
        if (mLightTheme != light) {
            mLightTheme = light;
            applyThemeColors();
            invalidate();
        }
    }

    public boolean isLightTheme() {
        return mLightTheme;
    }

    public void setCameraMode(String mode) {
        mCameraMode = mode == null ? "3D" : mode;
        invalidate();
    }

    public String getCameraMode() {
        return mCameraMode;
    }

    public void setRouteEndpoints(double originLat, double originLon, double targetLat, double targetLon, boolean connected) {
        boolean targetChanged = Math.abs(mTargetLat - targetLat) > 0.01 || Math.abs(mTargetLon - targetLon) > 0.01;
        mOriginLat = originLat;
        mOriginLon = originLon;
        mTargetLat = targetLat;
        mTargetLon = targetLon;
        mConnected = connected;
        if (targetChanged) {
            mRotYaw = (float) (-Math.toRadians(targetLon) + Math.PI * 0.5);
        }
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(mTicker);
        post(mTicker);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(mTicker);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDragging = true;
                mLastTouchX = event.getX();
                mLastTouchY = event.getY();
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                float dx = event.getX() - mLastTouchX;
                float dy = event.getY() - mLastTouchY;
                mLastTouchX = event.getX();
                mLastTouchY = event.getY();
                mRotYaw += dx * 0.008f;
                mRotPitch = Math.max(-1.1f, Math.min(1.1f, mRotPitch + dy * 0.008f));
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mDragging = false;
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                return true;
        }
        return super.onTouchEvent(event);
    }

    private int accentColor() {
        if (mLightTheme) {
            return mConnected ? Color.parseColor("#059669") : Color.parseColor("#0284C7");
        }
        return mConnected ? Color.parseColor("#10B981") : Color.parseColor("#38BDF8");
    }

    private int secondaryRingColor() {
        if (mLightTheme) {
            return mConnected ? Color.parseColor("#0EA5E9") : Color.parseColor("#6366F1");
        }
        return mConnected ? Color.parseColor("#38BDF8") : Color.parseColor("#818CF8");
    }

    private int landDotColor() {
        if (mLightTheme) {
            return mConnected ? Color.parseColor("#059669") : Color.parseColor("#0284C7");
        }
        return mConnected ? Color.parseColor("#34D399") : Color.parseColor("#60C5FA");
    }

    private int oceanDotColor() {
        return mLightTheme ? Color.parseColor("#B8CCE0") : Color.parseColor("#2A3649");
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 10 || h <= 10) return;

        float cx = w * 0.5f;
        float cy = h * 0.5f;

        if ("2D".equals(mCameraMode)) {
            drawFlat2dProjection(canvas, w, h);
            return;
        }

        boolean shieldMode = "Shield".equals(mCameraMode);
        float radius = Math.min(w, h) * (shieldMode ? 0.37f : 0.42f);
        int accent = accentColor();

        // Soft geodesic glow aura behind the globe
        if (shieldMode) {
            float breathe = (float) (1.0 + Math.sin(mAnimPhase * 1.4) * 0.045);
            mAuraPaint.setColor(accent);
            mAuraPaint.setAlpha(mLightTheme ? 22 : 28);
            canvas.drawCircle(cx, cy, radius * 1.32f * breathe, mAuraPaint);
            mAuraPaint.setAlpha(mLightTheme ? 32 : 42);
            canvas.drawCircle(cx, cy, radius * 1.15f * breathe, mAuraPaint);
        }

        // Core sphere
        canvas.drawCircle(cx, cy, radius, mSpherePaint);

        // Subtle geodesic wireframe grid inside the sphere in Shield mode
        if (shieldMode) {
            drawGeodesicWireframe(canvas, cx, cy, radius, accent);
        }

        // Rim glow
        mRimPaint.setColor(accent);
        mRimPaint.setAlpha(mLightTheme ? 185 : 150);
        canvas.drawCircle(cx, cy, radius, mRimPaint);

        // Fibonacci continental & ocean points
        int landCol = landDotColor();
        int oceanCol = oceanDotColor();
        for (int i = 0; i < NUM_POINTS; i++) {
            float[] proj = projectPoint3D(mBaseLat[i], mBaseLon[i], cx, cy, radius);
            if (proj[2] < -0.15f) continue;
            boolean front = proj[2] >= 0f;
            if (mIsLand[i]) {
                mDotPaint.setColor(landCol);
                mDotPaint.setAlpha(front ? 220 : 50);
                canvas.drawCircle(proj[0], proj[1], front ? 3.1f : 1.7f, mDotPaint);
            } else if (front && (i % 3 == 0)) {
                mDotPaint.setColor(oceanCol);
                mDotPaint.setAlpha(mLightTheme ? 120 : 95);
                canvas.drawCircle(proj[0], proj[1], 1.5f, mDotPaint);
            }
        }

        // 3 counter-rotating tilted Cyber Shield orbital rings with orbital beacons
        if (shieldMode) {
            drawCyberShieldRings(canvas, cx, cy, radius, accent, secondaryRingColor());
        }

        // Great-circle shortest-longitude arc Origin -> Target
        double dLon = mTargetLon - mOriginLon;
        if (dLon > 180.0) dLon -= 360.0;
        else if (dLon < -180.0) dLon += 360.0;

        mReusablePath.reset();
        boolean started = false;
        int steps = 32;
        for (int s = 0; s <= steps; s++) {
            double t = s / (double) steps;
            double iLat = mOriginLat + (mTargetLat - mOriginLat) * t;
            double iLon = mOriginLon + dLon * t;
            float lift = (float) (1.0 + Math.sin(Math.PI * t) * 0.18);
            float[] p = projectPoint3D(iLat, iLon, cx, cy, radius * lift);
            if (p[2] >= -0.25f) {
                if (!started) {
                    mReusablePath.moveTo(p[0], p[1]);
                    started = true;
                } else {
                    mReusablePath.lineTo(p[0], p[1]);
                }
            }
        }
        mArcGlowPaint.setColor(accent);
        mArcGlowPaint.setAlpha(mLightTheme ? 55 : 70);
        canvas.drawPath(mReusablePath, mArcGlowPaint);

        mArcPaint.setColor(accent);
        mArcPaint.setAlpha(225);
        canvas.drawPath(mReusablePath, mArcPaint);

        // Multi-packet animated pulses streaming along the great-circle route
        int packetCount = 3;
        for (int k = 0; k < packetCount; k++) {
            float pT = (mAnimPhase * 0.18f + (k / (float) packetCount)) % 1.0f;
            double pLat = mOriginLat + (mTargetLat - mOriginLat) * pT;
            double pLon = mOriginLon + dLon * pT;
            float pLift = (float) (1.0 + Math.sin(Math.PI * pT) * 0.18);
            float[] pp = projectPoint3D(pLat, pLon, cx, cy, radius * pLift);
            if (pp[2] >= -0.15f) {
                mMarkerPaint.setColor(accent);
                mMarkerPaint.setAlpha(95);
                canvas.drawCircle(pp[0], pp[1], 7.0f, mMarkerPaint);
                mMarkerPaint.setColor(mLightTheme ? Color.parseColor("#0F172A") : Color.WHITE);
                mMarkerPaint.setAlpha(245);
                canvas.drawCircle(pp[0], pp[1], 3.0f, mMarkerPaint);
            }
        }

        // Origin marker (amber)
        float[] origP = projectPoint3D(mOriginLat, mOriginLon, cx, cy, radius);
        if (origP[2] >= -0.05f) {
            mMarkerPaint.setColor(Color.parseColor("#F59E0B"));
            mMarkerPaint.setAlpha(90);
            canvas.drawCircle(origP[0], origP[1], 9.0f, mMarkerPaint);
            mMarkerPaint.setAlpha(255);
            canvas.drawCircle(origP[0], origP[1], 5.2f, mMarkerPaint);
        }

        // Target / Exit pulsing marker
        float[] dstP = projectPoint3D(mTargetLat, mTargetLon, cx, cy, radius);
        if (dstP[2] >= -0.08f) {
            float pulse = (float) (8.0 + Math.sin(mAnimPhase * 2.2) * 4.8);
            mMarkerPaint.setColor(accent);
            mMarkerPaint.setAlpha(85);
            canvas.drawCircle(dstP[0], dstP[1], pulse, mMarkerPaint);
            mMarkerPaint.setAlpha(255);
            canvas.drawCircle(dstP[0], dstP[1], 6.0f, mMarkerPaint);
        }
    }

    private void drawGeodesicWireframe(Canvas canvas, float cx, float cy, float radius, int accent) {
        mGridPaint.setColor(accent);
        mGridPaint.setAlpha(mLightTheme ? 48 : 38);

        // Latitude rings (-40, 0, +40)
        int[] lats = new int[]{-40, 0, 40};
        for (int lat : lats) {
            mReusablePath.reset();
            boolean started = false;
            for (int deg = -180; deg <= 180; deg += 15) {
                float[] p = projectPoint3D(lat, deg, cx, cy, radius);
                if (p[2] >= 0f) {
                    if (!started) {
                        mReusablePath.moveTo(p[0], p[1]);
                        started = true;
                    } else {
                        mReusablePath.lineTo(p[0], p[1]);
                    }
                } else {
                    started = false;
                }
            }
            canvas.drawPath(mReusablePath, mGridPaint);
        }

        // Longitude meridians
        for (int lon = -180; lon < 180; lon += 45) {
            mReusablePath.reset();
            boolean started = false;
            for (int lat = -85; lat <= 85; lat += 10) {
                float[] p = projectPoint3D(lat, lon, cx, cy, radius);
                if (p[2] >= 0f) {
                    if (!started) {
                        mReusablePath.moveTo(p[0], p[1]);
                        started = true;
                    } else {
                        mReusablePath.lineTo(p[0], p[1]);
                    }
                } else {
                    started = false;
                }
            }
            canvas.drawPath(mReusablePath, mGridPaint);
        }
    }

    private void drawCyberShieldRings(Canvas canvas, float cx, float cy, float radius, int primaryCol, int secondaryCol) {
        // Ring 1: primary clockwise tilted equatorial shield ring
        drawOrbitalRing(canvas, cx, cy,
                radius * 1.24f, radius * 0.36f,
                26f + mAnimPhase * 16f,
                mAnimPhase * 1.7f,
                primaryCol, mLightTheme ? 155 : 140);

        // Ring 2: counter-rotating secondary orbital ring
        drawOrbitalRing(canvas, cx, cy,
                radius * 1.18f, radius * 0.42f,
                -32f - mAnimPhase * 22f,
                -mAnimPhase * 2.1f + 1.8f,
                secondaryCol, mLightTheme ? 140 : 125);

        // Ring 3: slow counter-tilted polar cyber shield ring
        drawOrbitalRing(canvas, cx, cy,
                radius * 1.12f, radius * 0.30f,
                78f + mAnimPhase * 11f,
                mAnimPhase * 1.3f + 3.5f,
                primaryCol, mLightTheme ? 115 : 100);
    }

    private void drawOrbitalRing(
            Canvas canvas,
            float cx,
            float cy,
            float rx,
            float ry,
            float tiltDeg,
            float nodeAngleRad,
            int color,
            int alpha) {
        canvas.save();
        canvas.rotate(tiltDeg, cx, cy);

        mRingPaint.setColor(color);
        mRingPaint.setAlpha(alpha);
        canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, mRingPaint);

        // Animated shield beacon riding along the tilted orbital ring
        float bx = cx + (float) (Math.cos(nodeAngleRad) * rx);
        float by = cy + (float) (Math.sin(nodeAngleRad) * ry);
        mMarkerPaint.setColor(color);
        mMarkerPaint.setAlpha(90);
        canvas.drawCircle(bx, by, 6.2f, mMarkerPaint);
        mMarkerPaint.setColor(mLightTheme ? color : Color.WHITE);
        mMarkerPaint.setAlpha(240);
        canvas.drawCircle(bx, by, 2.8f, mMarkerPaint);

        canvas.restore();
    }

    private void drawFlat2dProjection(Canvas canvas, int w, int h) {
        float pad = 18f;
        float mapW = w - pad * 2f;
        float mapH = h - pad * 2f;
        int accent = accentColor();
        int landCol = landDotColor();

        for (int i = 0; i < NUM_POINTS; i++) {
            if (!mIsLand[i]) continue;
            float x = pad + ((mBaseLon[i] + 180f) / 360f) * mapW;
            float y = pad + ((90f - mBaseLat[i]) / 180f) * mapH;
            mDotPaint.setColor(landCol);
            mDotPaint.setAlpha(185);
            canvas.drawCircle(x, y, 2.8f, mDotPaint);
        }

        float ox = (float) (pad + ((mOriginLon + 180.0) / 360.0) * mapW);
        float oy = (float) (pad + ((90.0 - mOriginLat) / 180.0) * mapH);
        float tx = (float) (pad + ((mTargetLon + 180.0) / 360.0) * mapW);
        float ty = (float) (pad + ((90.0 - mTargetLat) / 180.0) * mapH);
        float ctrlX = (ox + tx) * 0.5f;
        float ctrlY = Math.min(oy, ty) - 30f;

        mReusablePath.reset();
        mReusablePath.moveTo(ox, oy);
        mReusablePath.quadTo(ctrlX, ctrlY, tx, ty);

        mArcGlowPaint.setColor(accent);
        mArcGlowPaint.setAlpha(60);
        canvas.drawPath(mReusablePath, mArcGlowPaint);

        mArcPaint.setColor(accent);
        mArcPaint.setAlpha(230);
        canvas.drawPath(mReusablePath, mArcPaint);

        // 3 animated packets along quadratic Bezier curve
        for (int k = 0; k < 3; k++) {
            float t = (mAnimPhase * 0.18f + (k / 3.0f)) % 1.0f;
            float u = 1.0f - t;
            float px = u * u * ox + 2f * u * t * ctrlX + t * t * tx;
            float py = u * u * oy + 2f * u * t * ctrlY + t * t * ty;
            mMarkerPaint.setColor(accent);
            mMarkerPaint.setAlpha(95);
            canvas.drawCircle(px, py, 6.5f, mMarkerPaint);
            mMarkerPaint.setColor(mLightTheme ? Color.parseColor("#0F172A") : Color.WHITE);
            mMarkerPaint.setAlpha(245);
            canvas.drawCircle(px, py, 2.8f, mMarkerPaint);
        }

        mMarkerPaint.setColor(Color.parseColor("#F59E0B"));
        mMarkerPaint.setAlpha(255);
        canvas.drawCircle(ox, oy, 5.5f, mMarkerPaint);
        mMarkerPaint.setColor(accent);
        mMarkerPaint.setAlpha(255);
        canvas.drawCircle(tx, ty, 6.5f, mMarkerPaint);
    }

    private float[] projectPoint3D(double latDeg, double lonDeg, float cx, float cy, float radius) {
        double lat = Math.toRadians(latDeg);
        double lon = Math.toRadians(lonDeg) + mRotYaw;

        double x = Math.cos(lat) * Math.cos(lon);
        double z = Math.cos(lat) * Math.sin(lon);
        double y = Math.sin(lat);

        double cosP = Math.cos(mRotPitch);
        double sinP = Math.sin(mRotPitch);
        double y2 = y * cosP - z * sinP;
        double z2 = y * sinP + z * cosP;

        float sx = (float) (cx + x * radius);
        float sy = (float) (cy - y2 * radius);
        return new float[]{sx, sy, (float) z2};
    }
}
