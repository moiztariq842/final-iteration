package edu.persianlearningapp.client;

import javax.swing.JOptionPane;
import java.awt.KeyboardFocusManager;

/**
 * Iteration 4 (WP-03): the dialog shown when the server cannot be reached. Bilingual like every message.
 * A read offers "Retry"; a change offers only "Reconnect", because its outcome is unknown.
 */
public class TransportFailureDialog implements BackgroundCallProxy.FailureHandler {

    @Override
    public BackgroundCallProxy.Choice onFailure(String operation, boolean safeToRepeat, RemoteAccessException failure) {
        String text = safeToRepeat
                ? "سرور سے رابطہ نہیں ہو سکا۔ نیٹ ورک اور سرور چیک کر کے دوبارہ کوشش کریں۔\n"
                  + "(The server could not be reached. Check the network and that the server is running, then retry.)"
                : "سرور سے رابطہ ٹوٹ گیا۔ معلوم نہیں کہ آپ کی تبدیلی محفوظ ہوئی یا نہیں - اسے خود بخود دوبارہ نہیں بھیجا گیا۔\n"
                  + "آپ کا لکھا ہوا متن اسکرین پر موجود ہے۔ دوبارہ جڑیں، پھر 'تازہ کریں' دبا کر دیکھیں اور ضرورت ہو تو دوبارہ محفوظ کریں۔\n"
                  + "(The connection to the server was lost. It is NOT known whether your change was saved, and it was\n"
                  + "NOT sent again automatically. Your input is still on the screen. Reconnect, press Refresh to check,\n"
                  + "and save again only if needed.)";
        String detail = "\n\n" + failure.getMessage();
        Object[] options = safeToRepeat
                ? new Object[] {"دوبارہ کوشش — Retry", "منسوخ — Cancel"}
                : new Object[] {"دوبارہ جڑیں — Reconnect", "بند کریں — Close"};
        int answer = JOptionPane.showOptionDialog(KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow(),
                text + detail, "سرور دستیاب نہیں — Server not reachable", JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[0]);
        if (answer != 0) {
            return BackgroundCallProxy.Choice.CANCEL;
        }
        return safeToRepeat ? BackgroundCallProxy.Choice.RETRY : BackgroundCallProxy.Choice.RECONNECT;
    }

    @Override
    public void reconnectResult(boolean connected, String message) {
        if (!connected) {
            JOptionPane.showMessageDialog(KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow(),
                    "سرور سے ابھی بھی رابطہ نہیں ہو سکا۔\n(The server is still not reachable.)\n\n" + message,
                    "سرور دستیاب نہیں — Server not reachable", JOptionPane.ERROR_MESSAGE);
        }
    }
}
