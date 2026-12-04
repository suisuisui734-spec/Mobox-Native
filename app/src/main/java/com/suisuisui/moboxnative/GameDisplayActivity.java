package com.suisuisui.moboxnative;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Experimental direct-game screen backed by the embedded X11 server. */
public final class GameDisplayActivity extends Activity {
    static final String EXTRA_CONTAINER_ID = "mobox.container.id";
    static final String EXTRA_GAME_PATH = "mobox.game.path";

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r ->
            new Thread(r, "Mobox-Game-Launch"));
    private TextView status;
    private SurfaceView surface;
    private EmbeddedX11Display display;
    private Process gameProcess;
    private File gameLog;
    private ContainerConfig container;
    private File executable;
    private boolean launchStarted;
    private boolean closing;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xFF080D16);
        getWindow().setNavigationBarColor(0xFF080D16);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF080D16);
        status = new TextView(this);
        status.setTextColor(0xFFEAF1FF);
        status.setTextSize(12);
        status.setPadding(16, 10, 16, 10);
        status.setText("Preparing Windows game session…");
        root.addView(status, new LinearLayout.LayoutParams(-1, -2));
        surface = new SurfaceView(this);
        surface.setFocusable(true);
        surface.setFocusableInTouchMode(true);
        root.addView(surface, new LinearLayout.LayoutParams(-1, 0, 1f));
        surface.setOnTouchListener(this::onGameTouch);
        setContentView(root);

        String containerId = getIntent().getStringExtra(EXTRA_CONTAINER_ID);
        String relativePath = getIntent().getStringExtra(EXTRA_GAME_PATH);
        if (containerId == null || relativePath == null || !safeRelativeGamePath(relativePath)) {
            failAndClose("Invalid container or game path.");
            return;
        }

        worker.execute(() -> {
            try {
                ContainerConfig selected = ContainerManager.open(this, containerId);
                File rootDirectory = new File(new File(getFilesDir(), "containers"), selected.id)
                        .getCanonicalFile();
                File selectedGame = new File(rootDirectory, relativePath).getCanonicalFile();
                if (!selectedGame.toPath().startsWith(rootDirectory.toPath()) || !selectedGame.isFile()) {
                    throw new SecurityException("The selected game is outside this container or no longer exists.");
                }
                WindowsGameLauncher.validateLaunch(this, selected, selectedGame);
                File logs = new File(rootDirectory, "logs");
                if (!logs.isDirectory() && !logs.mkdirs()) {
                    throw new IllegalStateException("Cannot create game log directory.");
                }
                EmbeddedKeyboardData.ensure(this);
                main.post(() -> prepareDisplay(selected, selectedGame, logs));
            } catch (Exception error) {
                main.post(() -> failAndClose(useful(error)));
            }
        });
    }

    private void prepareDisplay(ContainerConfig selected, File selectedGame, File logs) {
        if (isFinishing() || closing) return;
        container = selected;
        executable = selectedGame;
        try {
            display = new EmbeddedX11Display(this, surface, main, new EmbeddedX11Display.Listener() {
                @Override public void onReady(EmbeddedX11Display.DisplayInfo info) {
                    status.setText("Embedded X11 is ready. Starting Wine 11…");
                    launchGame(info);
                }

                @Override public void onError(String message) {
                    failAndClose(message);
                }

                @Override public void onServerExit(int exitCode, String logPath) {
                    if (!closing && !isFinishing()) {
                        status.setText("X11 server exited (" + exitCode + "). Log: " + logPath);
                    }
                }
            }, logs, selected.width, selected.height);
            display.start();
            status.setText("Starting embedded X11 display…");
        } catch (Exception error) {
            failAndClose("Cannot prepare embedded X11 display: " + useful(error));
        }
    }

    private void launchGame(EmbeddedX11Display.DisplayInfo info) {
        if (launchStarted || closing) return;
        launchStarted = true;
        worker.execute(() -> {
            try {
                WindowsGameLauncher.LaunchResult result =
                        WindowsGameLauncher.launch(this, container, executable, info);
                gameProcess = result.process;
                gameLog = result.logFile;
                main.post(() -> {
                    if (!closing) status.setText("Wine process started. Game display is experimental.\nLog: "
                            + gameLog.getAbsolutePath());
                });
                int exit = result.process.waitFor();
                main.post(() -> {
                    if (!closing) status.setText("Windows process ended (exit " + exit + ").\nLog: "
                            + result.logFile.getAbsolutePath());
                });
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            } catch (Exception error) {
                main.post(() -> failAndClose("Game launch failed: " + useful(error)));
            }
        });
    }

    private boolean onGameTouch(View view, MotionEvent event) {
        EmbeddedX11Display current = display;
        if (current == null) return false;
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                current.touch(event.getX(index), event.getY(index), event.getPointerId(index),
                        0, event.getPressure(index));
                return true;
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < event.getPointerCount(); i++) {
                    current.touch(event.getX(i), event.getY(i), event.getPointerId(i),
                            1, event.getPressure(i));
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                current.touch(event.getX(index), event.getY(index), event.getPointerId(index),
                        2, event.getPressure(index));
                return true;
            case MotionEvent.ACTION_CANCEL:
                for (int i = 0; i < event.getPointerCount(); i++) {
                    current.touch(event.getX(i), event.getY(i), event.getPointerId(i), 2, 0f);
                }
                return true;
            default:
                return false;
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        EmbeddedX11Display current = display;
        if (current != null && event.getKeyCode() != KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                current.key(event.getKeyCode(), event.getScanCode(), true);
                return true;
            }
            if (event.getAction() == KeyEvent.ACTION_UP) {
                current.key(event.getKeyCode(), event.getScanCode(), false);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private static boolean safeRelativeGamePath(String path) {
        if (path.isEmpty() || path.startsWith("/") || path.indexOf('\\') >= 0
                || path.indexOf('\0') >= 0 || path.contains(":")) return false;
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) return false;
        }
        return path.toLowerCase(java.util.Locale.ROOT).endsWith(".exe");
    }

    private void failAndClose(String message) {
        if (isFinishing() || closing) return;
        status.setText(message);
        new AlertDialog.Builder(this)
                .setTitle("Mobox Native — Game session")
                .setMessage(message)
                .setPositiveButton("Close", (dialog, which) -> finish())
                .setOnCancelListener(dialog -> finish())
                .show();
    }

    @Override protected void onDestroy() {
        closing = true;
        Process running = gameProcess;
        EmbeddedX11Display current = display;
        if (running != null || current != null) {
            Thread cleanup = new Thread(() -> {
                if (running != null && running.isAlive()) {
                    running.destroy();
                    try {
                        if (!running.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
                            running.destroyForcibly();
                            running.waitFor(1, java.util.concurrent.TimeUnit.SECONDS);
                        }
                    } catch (InterruptedException interrupted) {
                        running.destroyForcibly();
                        Thread.currentThread().interrupt();
                    }
                }
                if (current != null) current.close();
            }, "Mobox-Game-Session-Shutdown");
            cleanup.setDaemon(true);
            cleanup.start();
        }
        worker.shutdownNow();
        super.onDestroy();
    }

    private static String useful(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? error.getClass().getSimpleName() : message;
    }
}
