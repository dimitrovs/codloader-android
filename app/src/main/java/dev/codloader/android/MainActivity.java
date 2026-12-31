package dev.codloader.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import dev.codloader.runtime.Device;
import dev.codloader.runtime.InputMapper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Main entry point for CodLoader on Android.
 *
 * - Opens .cod files directly via Android's "Open with" (ACTION_VIEW) intent
 * - Provides a launcher to open single/multiple .cod files or a folder of .cods
 * - Saves opened apps so BrickBreaker can be relaunched with one tap
 * - Renders the 480x800 BlackBerry display with the Torch keys under it:
 *   call, menu, trackpad, back, and end
 */
public final class MainActivity extends Activity {
    private static final String TAG = "CodLoader";
    private static final int REQ_OPEN_CODS = 1001;
    private static final int REQ_OPEN_FOLDER = 1002;
    private static final int REQ_ADD_RESOURCE = 1003;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private FrameLayout rootLayout;
    private View launcherView;
    private LinearLayout recentList;

    private View runnerView;
    private CodDisplayView displayView;
    private View loadingOverlay;
    private TextView loadingText;

    private File currentAppDir;
    private boolean isRunning;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Device.get().applyConfiguration(this);

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(0xFF0E1014);
        setContentView(rootLayout);

        launcherView = buildLauncherView();
        runnerView = buildRunnerView();
        runnerView.setVisibility(View.GONE);

        rootLayout.addView(launcherView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootLayout.addView(runnerView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        Device.get().setFrameListener(() -> {
            if (displayView != null) displayView.postInvalidate();
        });

        refreshRecentApps();
        handleIntent(getIntent());
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Device.get().applyConfiguration(this);
        if (displayView != null) displayView.requestLayout();
        if (isRunning) setRunnerFullscreen(true);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && isRunning) setRunnerFullscreen(true);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Device.get().setFrameListener(null);
        CodRunner.stopActive();
    }

    // ---------------- Intent handling ("Open with CodLoader") ----------------

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_VIEW.equals(action)) return;
        Uri uri = intent.getData();
        if (uri == null) return;

        List<Uri> uris = new ArrayList<>();
        uris.add(uri);
        importAndLaunchUris(uris, null);
    }

    // ---------------- Launcher UI ----------------

    private View buildLauncherView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        col.setPadding(pad, dp(36), pad, pad);

        TextView title = new TextView(this);
        title.setText("CodLoader");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText("BlackBerry OS 7 .cod runtime for Android");
        sub.setTextColor(0xFF94A3B8);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        sub.setPadding(0, dp(4), 0, dp(24));
        col.addView(sub);

        Button openFilesBtn = makeActionButton("Open .cod file(s)", 0xFF0EA5E9, v -> pickCodFiles());
        col.addView(openFilesBtn, lpMatchWrap(0, 0, 0, dp(10)));

        Button openFolderBtn = makeActionButton("Open folder of .cod files", 0xFF1E293B, v -> pickCodFolder());
        col.addView(openFolderBtn, lpMatchWrap(0, 0, 0, dp(8)));

        TextView tip = new TextView(this);
        tip.setText("Tip: For BrickBreaker, select both brickbreaker.cod and its 480x800Resources .cod "
                + "(or put them in one folder and tap 'Open folder').");
        tip.setTextColor(0xFF64748B);
        tip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tip.setPadding(0, dp(4), 0, dp(24));
        col.addView(tip);

        TextView recentHeader = new TextView(this);
        recentHeader.setText("LIBRARY");
        recentHeader.setTextColor(0xFF64748B);
        recentHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        recentHeader.setTypeface(Typeface.DEFAULT_BOLD);
        recentHeader.setPadding(0, 0, 0, dp(8));
        col.addView(recentHeader);

        recentList = new LinearLayout(this);
        recentList.setOrientation(LinearLayout.VERTICAL);
        col.addView(recentList, lpMatchWrap(0, 0, 0, 0));

        scroll.addView(col);
        return scroll;
    }

    private void refreshRecentApps() {
        recentList.removeAllViews();
        File appsRoot = appsRootDir();
        File[] dirs = appsRoot.listFiles(File::isDirectory);
        if (dirs == null || dirs.length == 0) {
            TextView empty = new TextView(this);
            empty.setText("No .cod apps opened yet.");
            empty.setTextColor(0xFF475569);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            empty.setPadding(0, dp(8), 0, 0);
            recentList.addView(empty);
            return;
        }
        Arrays.sort(dirs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File dir : dirs) {
            File[] cods = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".cod"));
            if (cods == null || cods.length == 0) continue;
            recentList.addView(buildAppCard(dir, cods), lpMatchWrap(0, 0, 0, dp(10)));
        }
    }

    private View buildAppCard(File appDir, File[] cods) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(10), dp(12));
        card.setBackground(roundedBg(0xFF181C24, 0xFF2A3140, dp(12)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);

        TextView name = new TextView(this);
        name.setText(prettyAppName(appDir.getName()));
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(name);

        TextView meta = new TextView(this);
        meta.setText(cods.length + (cods.length == 1 ? " .cod file" : " .cod files"));
        meta.setTextColor(0xFF94A3B8);
        meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        info.addView(meta);

        card.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button addRes = makeSmallButton("+ .cod", 0xFF263042, v -> {
            currentAppDir = appDir;
            pickExtraResourceCod();
        });
        card.addView(addRes, lpWrapWrap(dp(6), 0, 0, 0));

        Button del = makeSmallButton("✕", 0xFF3B1D24, v -> new AlertDialog.Builder(this)
                .setTitle("Remove " + prettyAppName(appDir.getName()) + "?")
                .setPositiveButton("Remove", (d, w) -> {
                    deleteRecursive(appDir);
                    refreshRecentApps();
                })
                .setNegativeButton("Cancel", null)
                .show());
        card.addView(del, lpWrapWrap(dp(6), 0, 0, 0));

        card.setOnClickListener(v -> launchAppDir(appDir));
        return card;
    }

    // ---------------- Runner UI (COD picture + the five Torch keys) ----------------

    private View buildRunnerView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        FrameLayout displayFrame = new FrameLayout(this);
        displayFrame.setBackgroundColor(Color.BLACK);

        displayView = new CodDisplayView(this);
        displayFrame.addView(displayView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout overlay = new LinearLayout(this);
        overlay.setOrientation(LinearLayout.VERTICAL);
        overlay.setGravity(Gravity.CENTER);
        overlay.setBackgroundColor(0xDD0A0D12);
        ProgressBar pb = new ProgressBar(this);
        overlay.addView(pb);
        loadingText = new TextView(this);
        loadingText.setTextColor(Color.WHITE);
        loadingText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        loadingText.setPadding(dp(24), dp(14), dp(24), 0);
        loadingText.setGravity(Gravity.CENTER);
        overlay.addView(loadingText);
        loadingOverlay = overlay;
        displayFrame.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(displayFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(buildChin(), lpMatchWrap(0, 0, 0, 0));
        return root;
    }

    /** Call, menu, trackpad, back, and end, in Torch order, in one short row. */
    private View buildChin() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundColor(0xFF0B0D11);
        row.setPadding(dp(6), dp(4), dp(6), dp(4));

        int key = dp(48);
        LinearLayout.LayoutParams padLp = new LinearLayout.LayoutParams(0, key, 1f);
        padLp.setMargins(dp(3), 0, dp(3), 0);

        row.addView(chinButton(ChinGlyph.CALL,
                () -> InputMapper.injectKey(InputMapper.KEY_SEND, true),
                () -> InputMapper.injectKey(InputMapper.KEY_SEND, false),
                true), keySlot(key));
        row.addView(chinButton(ChinGlyph.MENU,
                () -> InputMapper.injectKey(InputMapper.KEY_MENU, true),
                () -> InputMapper.injectKey(InputMapper.KEY_MENU, false),
                true), keySlot(key));
        row.addView(buildTrackpadView(), padLp);
        row.addView(chinButton(ChinGlyph.BACK,
                () -> InputMapper.injectChar((char) 27), null, false), keySlot(key));
        // End leaves the COD, the way the red key returns to the home screen.
        row.addView(chinButton(ChinGlyph.END, null, this::closeRunningApp, false), keySlot(key));
        // A drag on the trackpad must not be taken as a system back or home gesture.
        if (Build.VERSION.SDK_INT >= 29) {
            row.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) ->
                    v.setSystemGestureExclusionRects(java.util.Collections.singletonList(
                            new android.graphics.Rect(0, 0, Math.max(0, r - l), Math.max(0, b - t)))));
        }
        return row;
    }

    private LinearLayout.LayoutParams keySlot(int size) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.setMargins(dp(3), 0, dp(3), 0);
        return lp;
    }

    private enum ChinGlyph { CALL, MENU, BACK, END }

    private View chinButton(ChinGlyph glyph, Runnable onDown, Runnable onUp, boolean upOnCancel) {
        int fill = switch (glyph) {
            case CALL -> 0xFF1B7F34;
            case END -> 0xFFB42318;
            default -> 0xFF2A2E36;
        };
        View btn = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
                paint.setColor(Color.WHITE);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeJoin(Paint.Join.ROUND);
                paint.setStrokeWidth(Math.max(2f, dp(2)));
                drawChinGlyph(canvas, paint, glyph, getWidth(), getHeight());
            }
        };
        btn.setContentDescription(switch (glyph) {
            case CALL -> "Call";
            case MENU -> "Menu";
            case BACK -> "Back";
            case END -> "End";
        });
        btn.setBackground(roundedBg(fill, 0xFF000000, dp(8)));
        bindPress(btn, onDown, onUp, upOnCancel);
        return btn;
    }

    /** 24px handset, the green key upright and the red key turned to hang up. */
    private static final android.graphics.Path HANDSET = new android.graphics.Path();
    static {
        HANDSET.moveTo(6.62f, 10.79f);
        HANDSET.cubicTo(8.06f, 13.62f, 10.38f, 15.94f, 13.21f, 17.38f);
        HANDSET.lineTo(15.41f, 15.18f);
        HANDSET.cubicTo(15.69f, 14.9f, 16.08f, 14.82f, 16.43f, 14.93f);
        HANDSET.cubicTo(17.55f, 15.3f, 18.75f, 15.5f, 20f, 15.5f);
        HANDSET.cubicTo(20.55f, 15.5f, 21f, 15.95f, 21f, 16.5f);
        HANDSET.lineTo(21f, 20f);
        HANDSET.cubicTo(21f, 20.55f, 20.55f, 21f, 20f, 21f);
        HANDSET.cubicTo(10.61f, 21f, 3f, 13.39f, 3f, 4f);
        HANDSET.cubicTo(3f, 3.45f, 3.45f, 3f, 4f, 3f);
        HANDSET.lineTo(7.5f, 3f);
        HANDSET.cubicTo(8.05f, 3f, 8.5f, 3.45f, 8.5f, 4f);
        HANDSET.cubicTo(8.5f, 5.25f, 8.7f, 6.45f, 9.07f, 7.57f);
        HANDSET.cubicTo(9.18f, 7.92f, 9.1f, 8.31f, 8.82f, 8.59f);
        HANDSET.close();
    }

    private static void drawChinGlyph(Canvas canvas, Paint paint, ChinGlyph glyph, int w, int h) {
        float cx = w / 2f, cy = h / 2f;
        switch (glyph) {
            case CALL, END -> {
                paint.setStyle(Paint.Style.FILL);
                float pad = Math.min(w, h) * 0.24f;
                float size = Math.min(w, h) - 2 * pad;
                Matrix m = new Matrix();
                m.setScale(size / 24f, size / 24f);
                m.postTranslate((w - size) / 2f, (h - size) / 2f);
                if (glyph == ChinGlyph.END) m.postRotate(135f, cx, cy);
                android.graphics.Path scaled = new android.graphics.Path();
                HANDSET.transform(m, scaled);
                canvas.drawPath(scaled, paint);
            }
            case MENU -> {
                float left = w * 0.28f, right = w * 0.72f, gap = h * 0.16f;
                canvas.drawLine(left, cy - gap, right, cy - gap, paint);
                canvas.drawLine(left, cy, right, cy, paint);
                canvas.drawLine(left, cy + gap, right, cy + gap, paint);
            }
            case BACK -> {
                float left = w * 0.32f, right = w * 0.70f, wing = h * 0.16f;
                canvas.drawLine(right, cy, left, cy, paint);
                canvas.drawLine(left, cy, left + w * 0.16f, cy - wing, paint);
                canvas.drawLine(left, cy, left + w * 0.16f, cy + wing, paint);
            }
        }
    }

    /**
     * Optical trackpad. A drag moves the highlight, a tap clicks. The finger
     * can slide past the pad; the gesture stays with it until the finger lifts.
     */
    private View buildTrackpadView() {
        View pad = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(0xFF5C6574);
                canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, Math.max(2f, dp(3)), paint);
            }
        };
        pad.setContentDescription("Trackpad");
        pad.setBackground(roundedBg(0xFF141820, 0xFF3A4150, dp(10)));

        final float stepPx = getResources().getDisplayMetrics().density * 11f;
        pad.setOnTouchListener(new View.OnTouchListener() {
            float lastX, lastY, accumX, accumY;
            boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN -> {
                        lastX = e.getX();
                        lastY = e.getY();
                        accumX = 0f;
                        accumY = 0f;
                        moved = false;
                        v.setAlpha(0.85f);
                        return true;
                    }
                    case MotionEvent.ACTION_MOVE -> {
                        float dx = e.getX() - lastX;
                        float dy = e.getY() - lastY;
                        lastX = e.getX();
                        lastY = e.getY();
                        accumX += dx;
                        accumY += dy;
                        int sx = (int) (accumX / stepPx);
                        int sy = (int) (accumY / stepPx);
                        if (sx != 0 || sy != 0) {
                            accumX -= sx * stepPx;
                            accumY -= sy * stepPx;
                            moved = true;
                            InputMapper.injectNavigationMovement(sx, sy);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.setAlpha(1f);
                        if (!moved && e.getActionMasked() == MotionEvent.ACTION_UP) {
                            InputMapper.injectNavigationClick(true);
                            InputMapper.injectNavigationClick(false);
                        }
                        return true;
                    }
                }
                return false;
            }
        });
        return pad;
    }

    private void bindPress(View v, Runnable onDown, Runnable onUp, boolean upOnCancel) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    view.setAlpha(0.7f);
                    if (onDown != null) onDown.run();
                    return true;
                }
                case MotionEvent.ACTION_UP -> {
                    view.setAlpha(1f);
                    if (onUp != null) onUp.run();
                    return true;
                }
                case MotionEvent.ACTION_CANCEL -> {
                    view.setAlpha(1f);
                    if (upOnCancel && onUp != null) onUp.run();
                    return true;
                }
            }
            return false;
        });
    }

    /** Hide the status and navigation bars while a COD is on screen. */
    private void setRunnerFullscreen(boolean on) {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c == null) return;
            int bars = WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars();
            if (on) {
                c.hide(bars);
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            } else {
                c.show(bars);
            }
            return;
        }
        View decor = getWindow().getDecorView();
        if (on) {
            decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        } else {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        }
    }

    // ---------------- Hardware keyboard & Android back button ----------------

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (!isRunning) return super.onKeyDown(keyCode, event);
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT -> { InputMapper.injectNavigationMovement(-1, 0); return true; }
            case KeyEvent.KEYCODE_DPAD_RIGHT -> { InputMapper.injectNavigationMovement(1, 0); return true; }
            case KeyEvent.KEYCODE_DPAD_UP -> { InputMapper.injectNavigationMovement(0, -1); return true; }
            case KeyEvent.KEYCODE_DPAD_DOWN -> { InputMapper.injectNavigationMovement(0, 1); return true; }
            case KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                InputMapper.injectNavigationClick(true);
                return true;
            }
            case KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                InputMapper.injectChar((char) 27);
                return true;
            }
            case KeyEvent.KEYCODE_MENU -> {
                InputMapper.injectKey(InputMapper.KEY_MENU, true);
                return true;
            }
            case KeyEvent.KEYCODE_SPACE -> {
                InputMapper.injectKey(' ', true);
                InputMapper.injectChar(' ');
                return true;
            }
            default -> {
                int uni = event.getUnicodeChar();
                if (uni > 0 && uni < 128) {
                    InputMapper.injectChar((char) uni);
                    return true;
                }
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (!isRunning) return super.onKeyUp(keyCode, event);
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                InputMapper.injectNavigationClick(false);
                return true;
            }
            case KeyEvent.KEYCODE_MENU -> {
                InputMapper.injectKey(InputMapper.KEY_MENU, false);
                return true;
            }
            case KeyEvent.KEYCODE_SPACE -> {
                InputMapper.injectKey(' ', false);
                return true;
            }
        }
        return super.onKeyUp(keyCode, event);
    }

    // ---------------- File picking & importing ----------------

    private void pickCodFiles() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(i, REQ_OPEN_CODS);
    }

    private void pickCodFolder() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        startActivityForResult(i, REQ_OPEN_FOLDER);
    }

    private void pickExtraResourceCod() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(i, REQ_ADD_RESOURCE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == REQ_OPEN_CODS || requestCode == REQ_ADD_RESOURCE) {
            List<Uri> uris = extractUris(data);
            if (uris.isEmpty()) return;
            File targetDir = (requestCode == REQ_ADD_RESOURCE) ? currentAppDir : null;
            importAndLaunchUris(uris, targetDir);
        } else if (requestCode == REQ_OPEN_FOLDER) {
            Uri treeUri = data.getData();
            if (treeUri != null) importAndLaunchFolder(treeUri);
        }
    }

    private static List<Uri> extractUris(Intent data) {
        List<Uri> out = new ArrayList<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                Uri u = clip.getItemAt(i).getUri();
                if (u != null) out.add(u);
            }
        } else if (data.getData() != null) {
            out.add(data.getData());
        }
        return out;
    }

    private void importAndLaunchFolder(Uri treeUri) {
        List<Uri> codUris = new ArrayList<>();
        String docId = DocumentsContract.getTreeDocumentId(treeUri);
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId);
        try (Cursor c = getContentResolver().query(childrenUri, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME
        }, null, null, null)) {
            if (c != null) {
                while (c.moveToNext()) {
                    String childId = c.getString(0);
                    String name = c.getString(1);
                    if (name != null && name.toLowerCase().endsWith(".cod")) {
                        codUris.add(DocumentsContract.buildDocumentUriUsingTree(treeUri, childId));
                    }
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Could not read folder: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        if (codUris.isEmpty()) {
            Toast.makeText(this, "No .cod files found in that folder", Toast.LENGTH_SHORT).show();
            return;
        }
        importAndLaunchUris(codUris, null);
    }

    private void importAndLaunchUris(List<Uri> uris, File existingDir) {
        try {
            // Determine app folder name from the shortest / primary .cod name
            List<String> names = new ArrayList<>();
            for (Uri u : uris) names.add(queryDisplayName(u));

            File appDir = existingDir;
            if (appDir == null) {
                String primary = pickPrimaryName(names);
                String folderKey = primary.replaceFirst("(?i)\\.cod$", "")
                        .replaceAll("[^a-zA-Z0-9._-]", "_");
                appDir = new File(appsRootDir(), folderKey);
                if (!appDir.exists() && !appDir.mkdirs()) {
                    throw new IOException("Cannot create app dir: " + appDir);
                }
            }

            for (int i = 0; i < uris.size(); i++) {
                Uri u = uris.get(i);
                String name = names.get(i);
                if (!name.toLowerCase().endsWith(".cod")) name = name + ".cod";
                final String finalName = name;
                File dest = new File(appDir, finalName);
                copyUriToFile(u, dest);

                // If opened from a real file:// path, also auto-copy sibling *Resources*.cod files!
                if ("file".equals(u.getScheme()) && u.getPath() != null) {
                    File srcFile = new File(u.getPath());
                    File parent = srcFile.getParentFile();
                    String base = finalName.replaceFirst("(?i)\\.cod$", "");
                    if (parent != null && parent.isDirectory()) {
                        File[] siblings = parent.listFiles((d, fn) ->
                                fn.toLowerCase().endsWith(".cod") && fn.startsWith(base) && !fn.equals(finalName));
                        if (siblings != null) {
                            for (File sib : siblings) {
                                copyUriToFile(Uri.fromFile(sib), new File(appDir, sib.getName()));
                            }
                        }
                    }
                }
            }
            appDir.setLastModified(System.currentTimeMillis());
            refreshRecentApps();
            launchAppDir(appDir);
        } catch (Exception e) {
            Log.e(TAG, "Failed to import .cod files", e);
            Toast.makeText(this, "Import failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void launchAppDir(File appDir) {
        File[] files = appDir.listFiles((d, name) -> name.toLowerCase().endsWith(".cod"));
        if (files == null || files.length == 0) {
            Toast.makeText(this, "No .cod files in " + appDir.getName(), Toast.LENGTH_SHORT).show();
            return;
        }
        // Load main app cod before resource cods (shorter name first)
        Arrays.sort(files, (a, b) -> Integer.compare(a.getName().length(), b.getName().length()));
        List<Path> paths = new ArrayList<>();
        for (File f : files) paths.add(f.toPath());

        currentAppDir = appDir;
        isRunning = true;
        launcherView.setVisibility(View.GONE);
        runnerView.setVisibility(View.VISIBLE);
        setRunnerFullscreen(true);
        loadingOverlay.setVisibility(View.VISIBLE);
        loadingText.setText("Starting...");

        CodRunner.launch(this, paths, new CodRunner.Callback() {
            @Override
            public void onStatus(String message) {
                mainHandler.post(() -> loadingText.setText(message));
            }

            @Override
            public void onStarted(String entryClass) {
                mainHandler.post(() -> loadingOverlay.setVisibility(View.GONE));
            }

            @Override
            public void onExited(int code) {
                mainHandler.post(() -> closeRunningApp());
            }

            @Override
            public void onError(String message, Throwable error) {
                mainHandler.post(() -> {
                    loadingOverlay.setVisibility(View.GONE);
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("CodLoader")
                            .setMessage(message)
                            .setPositiveButton("OK", (d, w) -> closeRunningApp())
                            .show();
                });
            }
        });
    }

    private void closeRunningApp() {
        CodRunner.stopActive();
        isRunning = false;
        runnerView.setVisibility(View.GONE);
        launcherView.setVisibility(View.VISIBLE);
        setRunnerFullscreen(false);
        refreshRecentApps();
    }

    // ---------------- Helpers ----------------

    private File appsRootDir() {
        File dir = new File(getFilesDir(), "apps");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private String queryDisplayName(Uri uri) {
        if ("content".equals(uri.getScheme())) {
            try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    String n = c.getString(0);
                    if (n != null && !n.isEmpty()) return n;
                }
            } catch (Exception ignored) {}
        }
        String last = uri.getLastPathSegment();
        if (last != null) {
            int slash = last.lastIndexOf('/');
            if (slash >= 0) last = last.substring(slash + 1);
            int colon = last.lastIndexOf(':');
            if (colon >= 0) last = last.substring(colon + 1);
            if (!last.isEmpty()) return last;
        }
        return "app.cod";
    }

    private static String pickPrimaryName(List<String> names) {
        List<String> sorted = new ArrayList<>(names);
        Collections.sort(sorted, (a, b) -> {
            boolean aRes = a.toLowerCase().contains("resource");
            boolean bRes = b.toLowerCase().contains("resource");
            if (aRes != bRes) return aRes ? 1 : -1;
            return Integer.compare(a.length(), b.length());
        });
        return sorted.get(0);
    }

    private static String prettyAppName(String raw) {
        String s = raw.replaceFirst("^net_rim_device_apps_games_", "")
                .replaceFirst("^net_rim_device_apps_", "")
                .replaceFirst("^net_rim_", "")
                .replace('_', ' ').trim();
        if (s.isEmpty()) return raw;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void copyUriToFile(Uri uri, File dest) throws IOException {
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dest)) {
            if (in == null) throw new IOException("Cannot open " + uri);
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private static void deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File c : children) deleteRecursive(c);
        }
        f.delete();
    }

    private Button makeActionButton(String text, int bgColor, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(roundedBg(bgColor, 0xFF334155, dp(12)));
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.setOnClickListener(click);
        return b;
    }

    private Button makeSmallButton(String text, int bgColor, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setBackground(roundedBg(bgColor, 0xFF334155, dp(8)));
        b.setMinimumWidth(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(10), dp(6), dp(10), dp(6));
        b.setOnClickListener(click);
        return b;
    }

    private GradientDrawable roundedBg(int fill, int stroke, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusPx);
        d.setStroke(dp(1), stroke);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private static LinearLayout.LayoutParams lpMatchWrap(int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(l, t, r, b);
        return lp;
    }

    private static LinearLayout.LayoutParams lpWrapWrap(int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(l, t, r, b);
        return lp;
    }
}
