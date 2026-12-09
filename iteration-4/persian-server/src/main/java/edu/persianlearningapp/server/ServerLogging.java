package edu.persianlearningapp.server;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Iteration 4 (WP-02): sets up java.util.logging for the server - one short line per record, to the console
 * and to logs/server.log. Stack traces are written to the log only, never sent to a client.
 */
final class ServerLogging {

    private ServerLogging() {
    }

    static void install() {
        Logger root = Logger.getLogger("");
        for (Handler handler : root.getHandlers()) {
            root.removeHandler(handler);
        }
        Formatter oneLine = new OneLineFormatter();
        ConsoleHandler console = new ConsoleHandler();
        console.setFormatter(oneLine);
        console.setLevel(Level.INFO);
        root.addHandler(console);
        try {
            new File("logs").mkdirs();
            FileHandler file = new FileHandler("logs/server.log", 1000000, 3, true);
            file.setEncoding("UTF-8");
            file.setFormatter(oneLine);
            file.setLevel(Level.FINE);
            root.addHandler(file);
        } catch (IOException e) {
            root.warning("Could not open logs/server.log - logging to the console only (" + e.getMessage() + ")");
        }
        root.setLevel(Level.INFO);
        Logger.getLogger("edu.persianlearningapp").setLevel(Level.FINE);
    }

    private static final class OneLineFormatter extends Formatter {
        private final SimpleDateFormat time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        @Override
        public synchronized String format(LogRecord record) {
            StringBuilder line = new StringBuilder();
            line.append(time.format(new Date(record.getMillis()))).append(' ')
                    .append(record.getLevel().getName()).append(' ')
                    .append(formatMessage(record)).append(System.lineSeparator());
            if (record.getThrown() != null) {
                java.io.StringWriter trace = new java.io.StringWriter();
                record.getThrown().printStackTrace(new java.io.PrintWriter(trace));
                line.append(trace);
            }
            return line.toString();
        }
    }
}
