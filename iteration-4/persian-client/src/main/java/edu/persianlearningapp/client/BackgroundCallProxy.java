package edu.persianlearningapp.client;

import edu.persianlearningapp.businesslayer.BusinessException;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;

/**
 * Iteration 4 (WP-03, Haroon Noor): a PROXY (dynamic proxy, java.lang.reflect.Proxy) in front of the business
 * facade on the client. It implements the same interface, so the screens cannot tell it is there.
 *
 * 1. Threading - when a screen calls the facade on the Event Dispatch Thread (EDT), the remote call is run by
 *    a SwingWorker on a background thread. Meanwhile the EDT keeps running (a SecondaryLoop): the window
 *    repaints, and a busy overlay blocks clicks and says "Contacting the server...". When the reply comes,
 *    the screen continues ON THE EDT with the result, so all Swing updates stay on the EDT.
 * 2. Transport failures - a RemoteAccessException opens one dialog:
 *    - for a READ (get..., open..., start..., build...): "Retry" reconnects and asks again - safe, reading twice
 *      changes nothing;
 *    - for a CHANGE (save, add, delete, ...): "Reconnect" only. The change is NOT sent again automatically,
 *      because it may already have been saved. The screen keeps what the user typed; the user decides.
 *    submitExercise is not reported here: the exercise screen shows its own "outcome unknown" state.
 * Other exceptions (BusinessException etc.) pass through unchanged, exactly as before.
 */
public final class BackgroundCallProxy implements InvocationHandler {

    /** What the user chose after a transport failure. */
    public enum Choice { RETRY, RECONNECT, CANCEL }

    /** Asks the user what to do; replaceable in tests. */
    public interface FailureHandler {
        Choice onFailure(String operation, boolean safeToRepeat, RemoteAccessException failure);

        /** Tells the user whether reconnecting worked. */
        void reconnectResult(boolean connected, String message);
    }

    /** Operations whose callers handle the transport failure themselves. */
    private static final Set<String> SELF_HANDLED = new HashSet<String>(Arrays.asList("submitExercise"));

    private final Object target;
    private final IServerConnection connection;
    private final FailureHandler failures;

    private BackgroundCallProxy(Object target, IServerConnection connection, FailureHandler failures) {
        this.target = target;
        this.connection = connection;
        this.failures = failures;
    }

    /** Wraps the target so every call of the interface goes through this proxy. */
    public static <T> T wrap(Class<T> type, T target, IServerConnection connection, FailureHandler failures) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                new BackgroundCallProxy(target, connection, failures)));
    }

    /** Reads can be repeated without changing anything; everything else is a change. */
    static boolean isRead(String operation) {
        return operation.startsWith("get") || operation.startsWith("is") || operation.startsWith("open")
                || operation.startsWith("start") || operation.startsWith("build")
                || operation.equals("moveComponentUp") || operation.equals("moveComponentDown");
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if (method.getDeclaringClass() == Object.class) {
            switch (method.getName()) {
                case "equals":
                    return proxy == args[0];
                case "hashCode":
                    return System.identityHashCode(proxy);
                default:
                    return "BackgroundCallProxy for " + target;
            }
        }
        String operation = method.getName();
        boolean read = isRead(operation);
        while (true) {
            try {
                return inBackground(() -> callTarget(method, args));
            } catch (RemoteAccessException e) {
                if (SELF_HANDLED.contains(operation) || e.isReported()) {
                    throw e;
                }
                Choice choice = failures.onFailure(operation, read, e);
                if (choice != Choice.CANCEL && reconnect() && choice == Choice.RETRY && read) {
                    continue;                                                  // reading again is safe
                }
                e.markReported();
                throw e;                                                       // the screen's action stops here
            }
        }
    }

    private boolean reconnect() {
        try {
            inBackground(() -> {
                connection.reconnect();
                return null;
            });
            failures.reconnectResult(true, connection.describeServer());
            return true;
        } catch (RemoteAccessException | BusinessException e) {
            failures.reconnectResult(false, e.getMessage());
            return false;
        } catch (Exception e) {
            failures.reconnectResult(false, String.valueOf(e));
            return false;
        }
    }

    private Object callTarget(Method method, Object[] args) throws Exception {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw (Error) cause;
        }
    }

    /**
     * Runs the work on a SwingWorker thread when called on the EDT (and directly otherwise). The EDT waits in
     * a SecondaryLoop, which keeps handling paint and other events, until the worker is done.
     */
    static <T> T inBackground(Callable<T> work) throws Exception {
        if (!SwingUtilities.isEventDispatchThread()) {
            return work.call();
        }
        final SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        SwingWorker<T, Void> worker = new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                loop.exit();                                                   // done() runs on the EDT
            }
        };
        Runnable uncover = BusyOverlay.cover();
        try {
            worker.execute();
            loop.enter();                                                      // returns after done()
        } finally {
            uncover.run();
        }
        try {
            return worker.get();
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw (Error) cause;
        }
    }
}
