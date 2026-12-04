package com.suisuisui.moboxnative;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.ParcelFileDescriptor;
import android.system.Os;
import android.system.OsConstants;
import android.system.UnixSocketAddress;

import io.github.mekhontsev.magicdesk.audio.AudioEngine;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketAddress;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * App-UID PipeWire/AAudio host for the Linux guest.
 * Guest clients connect through filesystem Unix sockets bind-mounted into PRoot.
 */
final class MoboxAudioSession implements AutoCloseable {
    static final String GUEST_RUNTIME = "/tmp/mobox-audio";

    static final class SessionInfo {
        final File directory;
        final String ownerId;

        SessionInfo(File directory, String ownerId) {
            this.directory = directory;
            this.ownerId = ownerId;
        }
    }

    private final File directory;
    private final String ownerId;
    private final FileDescriptor pipeWireServer;
    private final FileDescriptor pulseServer;
    private final AudioEngine engine;
    private final AudioManager audioManager;
    private final AudioFocusRequest focusRequest;
    private final ExecutorService acceptors = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "Mobox-Audio-Acceptor");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile boolean hasFocus;

    private MoboxAudioSession(File directory, String ownerId,
                              FileDescriptor pipeWireServer, FileDescriptor pulseServer,
                              AudioEngine engine, AudioManager audioManager,
                              AudioFocusRequest focusRequest) {
        this.directory = directory;
        this.ownerId = ownerId;
        this.pipeWireServer = pipeWireServer;
        this.pulseServer = pulseServer;
        this.engine = engine;
        this.audioManager = audioManager;
        this.focusRequest = focusRequest;
    }

    static MoboxAudioSession start(Context context) throws Exception {
        File root = new File(context.getFilesDir(), "audio");
        if (!root.isDirectory() && !root.mkdirs()) {
            throw new IOException("Cannot create private audio runtime directory");
        }
        File directory = new File(root, "session-" + UUID.randomUUID());
        if (!directory.mkdir()) throw new IOException("Cannot create audio session directory");
        Os.chmod(directory.getAbsolutePath(), 0700);

        FileDescriptor pipeWire = null;
        FileDescriptor pulse = null;
        AudioEngine engine = null;
        try {
            copyConfiguration(context, directory);
            String pipeWirePath = new File(directory, "pipewire-0").getAbsolutePath();
            String pulsePath = new File(directory, "pulse-native").getAbsolutePath();
            if (pipeWirePath.length() >= 104 || pulsePath.length() >= 104) {
                throw new IOException("Audio Unix socket path is too long");
            }

            pipeWire = createServerSocket(pipeWirePath);
            pulse = createServerSocket(pulsePath);
            engine = new AudioEngine(directory.getAbsolutePath(),
                    context.getApplicationInfo().nativeLibraryDir);

            AudioManager manager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            if (manager == null) throw new IOException("Android AudioManager is unavailable");
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_GAME)
                    .build();
            final MoboxAudioSession[] holder = new MoboxAudioSession[1];
            AudioFocusRequest request = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes)
                    .setOnAudioFocusChangeListener(change -> {
                        MoboxAudioSession session = holder[0];
                        if (session == null || session.closed.get()) return;
                        if (change == AudioManager.AUDIOFOCUS_GAIN) {
                            session.setPlayback(true, false);
                        } else if (change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                            session.setPlayback(true, true);
                        } else if (change == AudioManager.AUDIOFOCUS_LOSS
                                || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                            session.setPlayback(false, false);
                        }
                    })
                    .build();

            MoboxAudioSession session = new MoboxAudioSession(directory,
                    "mobox-" + UUID.randomUUID(), pipeWire, pulse, engine, manager, request);
            holder[0] = session;
            FileDescriptor pipeWireSocket = pipeWire;
            FileDescriptor pulseSocket = pulse;
            session.acceptors.execute(() -> session.acceptLoop(pipeWireSocket, 0));
            session.acceptors.execute(() -> session.acceptLoop(pulseSocket, 1));
            session.resume();
            return session;
        } catch (Exception error) {
            if (engine != null) {
                try { engine.close(); } catch (Exception ignored) { }
            }
            closeQuietly(pipeWire);
            closeQuietly(pulse);
            deleteTree(directory);
            throw error;
        }
    }

    SessionInfo sessionInfo() {
        return new SessionInfo(directory, ownerId);
    }

    void pause() {
        if (closed.get() || !hasFocus) return;
        audioManager.abandonAudioFocusRequest(focusRequest);
        hasFocus = false;
        engine.playback(false, false);
    }

    void resume() {
        if (closed.get() || hasFocus) return;
        int result = audioManager.requestAudioFocus(focusRequest);
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        engine.playback(hasFocus, false);
    }

    private void setPlayback(boolean allowed, boolean duck) {
        if (closed.get()) return;
        if (!allowed) hasFocus = false;
        engine.playback(allowed, duck);
    }

    private void acceptLoop(FileDescriptor server, int protocol) {
        while (!closed.get()) {
            FileDescriptor accepted = null;
            int detached = -1;
            try {
                accepted = Os.accept(server, (SocketAddress) null);
                ParcelFileDescriptor duplicate = ParcelFileDescriptor.dup(accepted);
                detached = duplicate.detachFd();
                Os.close(accepted);
                accepted = null;
                engine.accept(protocol, detached, ownerId);
                detached = -1; // AudioEngine consumes the descriptor in all result paths.
            } catch (Exception error) {
                if (detached >= 0) {
                    try { ParcelFileDescriptor.adoptFd(detached).close(); }
                    catch (Exception ignored) { }
                }
                closeQuietly(accepted);
                if (!closed.get() && error instanceof android.system.ErrnoException) {
                    int errno = ((android.system.ErrnoException) error).errno;
                    if (errno == OsConstants.EINTR || errno == OsConstants.EAGAIN) continue;
                }
                if (closed.get()) return;
                // A failed client handshake is isolated to that connection.
            }
        }
    }

    private static FileDescriptor createServerSocket(String path) throws Exception {
        FileDescriptor descriptor = Os.socket(OsConstants.AF_UNIX,
                OsConstants.SOCK_STREAM | OsConstants.SOCK_CLOEXEC, 0);
        boolean success = false;
        try {
            Os.bind(descriptor, new UnixSocketAddress(path));
            Os.listen(descriptor, 8);
            success = true;
            return descriptor;
        } finally {
            if (!success) closeQuietly(descriptor);
        }
    }

    private static void copyConfiguration(Context context, File directory) throws IOException {
        File config = new File(directory, "pipewire.conf");
        try (InputStream input = context.getAssets().open("audio/pipewire.conf");
             FileOutputStream output = new FileOutputStream(config, false)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            output.getFD().sync();
        }
        Os.chmod(config.getAbsolutePath(), 0600);
    }

    private static void closeQuietly(FileDescriptor descriptor) {
        if (descriptor == null) return;
        try { Os.close(descriptor); } catch (Exception ignored) { }
    }

    private static void deleteTree(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) for (File child : children) deleteTree(child);
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    @Override public void close() {
        if (!closed.compareAndSet(false, true)) return;
        if (hasFocus) {
            try { audioManager.abandonAudioFocusRequest(focusRequest); } catch (Exception ignored) { }
            hasFocus = false;
        }
        closeQuietly(pipeWireServer);
        closeQuietly(pulseServer);
        acceptors.shutdownNow();
        try { engine.revoke(ownerId); } catch (Exception ignored) { }
        try { engine.close(); } catch (Exception ignored) { }
        deleteTree(directory);
    }
}
