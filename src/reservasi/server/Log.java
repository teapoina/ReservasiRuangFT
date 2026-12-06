package reservasi.server;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Logger sederhana yang mencetak nama thread, berguna untuk menunjukkan multithreading saat presentasi. */
public final class Log {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private Log() {
    }

    public static synchronized void info(String msg) {
        System.out.println("[" + LocalTime.now().format(FMT) + "][" + Thread.currentThread().getName() + "] " + msg);
    }

    public static synchronized void error(String msg, Throwable t) {
        System.err.println("[" + LocalTime.now().format(FMT) + "][" + Thread.currentThread().getName() + "] ERROR " + msg
                + (t != null ? " -> " + t.getMessage() : ""));
    }
}
