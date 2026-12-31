package dev.codloader.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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
 * - Renders the 480x800 BlackBerry display with an optical trackpad + BB controls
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
    private TextView topBarTitle;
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

    // ---------------- Runner UI (480x800 screen + BlackBerry controls) ----------------

    private View buildRunnerView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF080A0D);

        // Slim top bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(0xFF12161E);
        topBar.setPadding(dp(12), dp(8), dp(8), dp(8));

        topBarTitle = new TextView(this);
        topBarTitle.setText("CodLoader");
        topBarTitle.setTextColor(0xFFE2E8F0);
        topBarTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        topBarTitle.setTypeface(Typeface.DEFAULT_BOLD);
        topBar.addView(topBarTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button addResBtn = makeSmallButton("+ Res .cod", 0xFF1E293B, v -> pickExtraResourceCod());
        topBar.addView(addResBtn, lpWrapWrap(dp(6), 0, 0, 0));

        Button closeBtn = makeSmallButton("Close", 0xFF7F1D1D, v -> closeRunningApp());
        topBar.addView(closeBtn, lpWrapWrap(dp(6), 0, 0, 0));

        root.addView(topBar, lpMatchWrap(0, 0, 0, 0));

        // Display area + loading overlay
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

        // Bottom BlackBerry control deck
        root.addView(buildControlDeck(), lpMatchWrap(0, 0, 0, 0));
        return root;
    }

    private View buildControlDeck() {
        LinearLayout deck = new LinearLayout(this);
        deck.setOrientation(LinearLayout.VERTICAL);
        deck.setBackgroundColor(0xFF12161E);
        deck.setPadding(dp(12), dp(10), dp(12), dp(14));

        // Row 1: BlackBerry function row (MENU | Optical Trackpad | BACK)
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        View menuBtn = makeKeyButton("MENU", 0xFF1E293B,
                () -> InputMapper.injectKey(InputMapper.KEY_MENU, true),
                () -> InputMapper.injectKey(InputMapper.KEY_MENU, false));
        topRow.addView(menuBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));

        View trackpad = buildTrackpadView();
        LinearLayout.LayoutParams tpLp = new LinearLayout.LayoutParams(0, dp(64), 1.4f);
        tpLp.setMargins(dp(10), 0, dp(10), 0);
        topRow.addView(trackpad, tpLp);

        View backBtn = makeKeyButton("BACK", 0xFF1E293B,
                () -> InputMapper.injectChar((char) 27), null);
        topRow.addView(backBtn, new LinearLayout.LayoutParams(0, dp(48), 1f));

        deck.addView(topRow, lpMatchWrap(0, 0, 0, dp(10)));

        // Row 2: Directional controls + SPACE (Launch ball)
        LinearLayout bottomRow = new LinearLayout(this);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER_VERTICAL);

        View leftBtn = makeRepeatNavButton("◀", -1, 0);
        View rightBtn = makeRepeatNavButton("▶", 1, 0);
        View upBtn = makeRepeatNavButton("▲", 0, -1);
        View downBtn = makeRepeatNavButton("▼", 0, 1);

        LinearLayout.LayoutParams dirLp = new LinearLayout.LayoutParams(0, dp(52), 1f);
        dirLp.setMargins(dp(3), 0, dp(3), 0);
        bottomRow.addView(leftBtn, dirLp);
        bottomRow.addView(upBtn, dirLp);
        bottomRow.addView(downBtn, dirLp);
        bottomRow.addView(rightBtn, dirLp);

        View spaceBtn = makeKeyButton("SPACE", 0xFF0284C7, () -> {
            InputMapper.injectKey(' ', true);
            InputMapper.injectChar(' ');
        }, () -> InputMapper.injectKey(' ', false));
        LinearLayout.LayoutParams spLp = new LinearLayout.LayoutParams(0, dp(52), 1.5f);
        spLp.setMargins(dp(8), 0, 0, 0);
        bottomRow.addView(spaceBtn, spLp);

        deck.addView(bottomRow, lpMatchWrap(0, 0, 0, 0));
        return deck;
    }

    /**
     * Simulated BlackBerry optical trackpad: drag smoothly to steer the paddle
     * or navigate menus, tap to click.
     */
    private View buildTrackpadView() {
        TextView pad = new TextView(this);
        pad.setText("TRACKPAD\n(drag / tap)");
        pad.setTextColor(0xFF94A3B8);
        pad.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        pad.setGravity(Gravity.CENTER);
        pad.setBackground(roundedBg(0xFF0A0D12, 0xFF38BDF8, dp(14)));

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
                        v.setPressed(true);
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
                        v.setPressed(false);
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

    private View makeRepeatNavButton(String label, int dx, int dy) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(roundedBg(0xFF1E293B, 0xFF334155, dp(10)));

        Runnable repeater = new Runnable() {
            @Override
            public void run() {
                if (btn.isPressed()) {
                    InputMapper.injectNavigationMovement(dx, dy);
                    mainHandler.postDelayed(this, 45);
                }
            }
        };
        btn.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    v.setPressed(true);
                    v.setAlpha(0.7f);
                    InputMapper.injectNavigationMovement(dx, dy);
                    mainHandler.postDelayed(repeater, 140);
                    return true;
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.setPressed(false);
                    v.setAlpha(1f);
                    mainHandler.removeCallbacks(repeater);
                    return true;
                }
            }
            return false;
        });
        return btn;
    }

    private View makeKeyButton(String label, int bgColor, Runnable onDown, Runnable onUp) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(roundedBg(bgColor, 0xFF334155, dp(10)));
        btn.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    v.setAlpha(0.7f);
                    if (onDown != null) onDown.run();
                    return true;
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.setAlpha(1f);
                    if (onUp != null) onUp.run();
                    return true;
                }
            }
            return false;
        });
        return btn;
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
        topBarTitle.setText(prettyAppName(appDir.getName()));
        launcherView.setVisibility(View.GONE);
        runnerView.setVisibility(View.VISIBLE);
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
