package lircom;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class WsBridge {
    private static native boolean open(String url);
    private static native String recv();      // null when closed
    private static native void send(String text);

    private final PipedInputStream in = new PipedInputStream(1 << 16);
    private final PipedOutputStream inFeed;
    private final StringBuilder pending = new StringBuilder();

    public final OutputStream out = new OutputStream() {
        private final ByteArrayOutputStream buf = new ByteArrayOutputStream();
        @Override public void write(int b) {
            buf.write(b);
            if (b == '\n') flush();
        }
        @Override public synchronized void flush() {
            if (buf.size() > 0) {
                send(new String(buf.toByteArray(), StandardCharsets.UTF_8));
                buf.reset();
            }
        }
    };

    public WsBridge(String url) throws IOException {
        if (!open(url)) throw new IOException("WebSocket connect failed: " + url);
        inFeed = new PipedOutputStream(in);
        Thread t = new Thread(() -> {
            try {
                String s;
                while ((s = recv()) != null) {
                    inFeed.write(s.getBytes(StandardCharsets.UTF_8));
                    inFeed.flush();
                }
                inFeed.close();
            } catch (IOException e) { /* closed */ }
        }, "ws-reader");
        t.setDaemon(true);
        t.start();
    }

    public InputStream in() { return in; }
}
