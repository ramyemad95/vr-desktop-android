package com.limelight.vr;

import com.limelight.LimeLog;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * AI 3D: keeps a connection to the VR Desktop Host app's depth stream (docs/PROTOCOL.md, v3) during a stream and
 * holds the newest depth map for the renderer. The host works out depth only while this is connected.
 */
public final class DepthClient {
    public interface Listener {
        /** Any thread. Something worth a line in the log: the first map, a refusal, a lost connection. */
        void onDepthEvent(String text);
    }

    /** How long to wait before trying a host that failed again (the protocol's 5 s). */
    static final int RETRY_DELAY_MS = 5_000;
    /** A host that sends nothing for this long is taken for gone. */
    private static final int READ_TIMEOUT_MS = 5_000;

    private final String host;
    private final Listener listener;
    private volatile boolean stopped;
    private volatile Socket activeSocket;
    private volatile DepthStream.Map latest;
    private volatile long latestNanos;
    private Thread thread;

    /** @param host the address the stream connects to (an IPv6 literal may be bracketed or not) */
    public DepthClient(String host, Listener listener) {
        this.host = host;
        this.listener = listener;
    }

    /** The newest map, or null before the first one. */
    DepthStream.Map latest() {
        return latest;
    }

    /** {@link System#nanoTime()} when the newest map arrived. */
    long latestNanos() {
        return latestNanos;
    }

    public synchronized void start() {
        if (thread != null) {
            return;
        }
        thread = new Thread("VR depth stream") {
            @Override
            public void run() {
                while (!stopped) {
                    try {
                        if (!receive()) {
                            return;
                        }
                    } catch (IOException e) {
                        if (stopped) {
                            return;
                        }
                        report("AI 3D: no depth from the PC (" + e.getMessage() + "); trying again in " +
                                RETRY_DELAY_MS / 1000 + " s");
                    }
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ignored) {
                        // stop() interrupts; the loop checks the flag
                    }
                }
            }
        };
        thread.setDaemon(true);
        thread.start();
    }

    /** Any thread. Closes the connection, which also tells the host to stop working out depth. */
    public void stop() {
        stopped = true;
        Socket s = activeSocket;
        if (s != null) {
            try {
                s.close();
            } catch (IOException ignored) {
            }
        }
        Thread t;
        synchronized (this) {
            t = thread;
        }
        if (t != null) {
            t.interrupt();
        }
    }

    /**
     * One connection: reads maps until it ends.
     *
     * @return false if the host has no depth endpoint (an older host app), so there is no point in trying again
     */
    private boolean receive() throws IOException {
        String bare = host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
        try (Socket socket = new Socket()) {
            activeSocket = socket;
            if (stopped) {
                return false;
            }
            socket.connect(new InetSocketAddress(bare, PcDisplayMode.PORT), 1000);
            socket.setSoTimeout(READ_TIMEOUT_MS);
            socket.setTcpNoDelay(true);
            String hostHeader = bare.contains(":") ? "[" + bare + "]" : bare;
            OutputStream out = socket.getOutputStream();
            out.write(PcDisplayMode.httpGet(hostHeader, DepthStream.PATH).getBytes(StandardCharsets.US_ASCII));
            out.flush();
            InputStream in = new BufferedInputStream(socket.getInputStream(), 64 * 1024);
            DepthStream.Head head = DepthStream.readHead(in);
            if (head.status == 404) {
                report("AI 3D: the PC's host app has no depth stream (it needs a newer version), so the picture stays flat");
                return false;
            }
            if (head.status != 200) {
                throw new IOException("the host app answered " + head.status);
            }
            InputStream body = DepthStream.body(in, head);
            boolean first = true;
            long[] skipped = {0};
            long skippedReported = 0;
            for (DepthStream.Map map; !stopped && (map = DepthStream.readMapResync(body, skipped)) != null; ) {
                if (skipped[0] != skippedReported) {
                    skippedReported = skipped[0];
                    LimeLog.info("VR: AI 3D: skipped a broken depth record (" + skippedReported + " bytes so far)");
                }
                latest = map;
                latestNanos = System.nanoTime();
                if (first) {
                    first = false;
                    report("AI 3D: depth from the PC, " + map.width + "x" + map.height);
                }
            }
            throw new IOException("the host app closed the depth stream");
        } finally {
            activeSocket = null;
        }
    }

    private void report(String text) {
        LimeLog.info("VR: " + text);
        if (listener != null) {
            listener.onDepthEvent(text);
        }
    }
}
