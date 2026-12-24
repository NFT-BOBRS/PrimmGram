/* PrimmGram, GPL v2 or later. */
package com.primmgram.plugins;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.os.Build;
import android.util.SparseArray;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * Runs plugin code in an invisible WebView without network, files or storage; each plugin has its own
 * worker there (assets/primm_plugins/host.html). It starts on the first call and is released when idle.
 * Main thread only.
 */
final class PluginEngine {
    interface Reply {
        /** @param error null on success; then {@code text} is the new text, or null to keep the old one */
        void done(String text, String error);
    }

    private static final long CALL_MS = 1500, START_MS = 8000, IDLE_MS = 3 * 60_000;
    static final PluginEngine INSTANCE = new PluginEngine();

    private static final class Call {
        final String plugin;
        final Reply reply;
        Runnable timeout;

        Call(String plugin, Reply reply) {
            this.plugin = plugin;
            this.reply = reply;
        }
    }

    private final SparseArray<Call> calls = new SparseArray<>();
    private final ArrayList<Runnable> queue = new ArrayList<>();
    private final Set<String> started = new HashSet<>();
    private final Runnable release = this::release;
    private final Runnable startTimeout = () -> shutdown("WebView did not start");
    private WebView view;
    private boolean ready;
    private int sequence;

    private PluginEngine() {}

    void warm(String plugin, String source) {
        if (open()) whenReady(() -> start(plugin, source));
    }

    void call(String plugin, String source, String hook, String text, JSONObject settings, Reply reply) {
        if (!open()) {
            reply.done(null, "WebView is not available");
            return;
        }
        final int id = ++sequence;
        final Call call = new Call(plugin, reply);
        calls.put(id, call);
        whenReady(() -> {
            if (calls.get(id) == null) return;
            start(plugin, source);
            call.timeout = () -> {
                // The worker may be in an endless loop: stopping it is the only way to end the call.
                stop(plugin);
                finish(id, null, "no answer");
            };
            AndroidUtilities.runOnUIThread(call.timeout, CALL_MS);
            js("call(" + id + "," + quote(plugin) + "," + quote(hook) + "," + quote(text) + "," + settings + ")");
        });
    }

    void stop(String plugin) {
        if (started.remove(plugin)) js("stop(" + quote(plugin) + ")");
    }

    private void start(String plugin, String source) {
        if (started.add(plugin)) js("start(" + quote(plugin) + "," + quote(source) + ")");
    }

    private void whenReady(Runnable action) {
        if (ready) action.run();
        else queue.add(action);
    }

    private void finish(int id, String text, String error) {
        Call call = calls.get(id);
        if (call == null) return;
        calls.remove(id);
        if (call.timeout != null) AndroidUtilities.cancelRunOnUIThread(call.timeout);
        if (error != null) stop(call.plugin); // the next call starts from a clean state
        call.reply.done(text, error);
    }

    private void js(String code) {
        if (view != null) view.evaluateJavascript(code, null);
    }

    /** JSON strings are also valid in old JavaScript engines once the two line separators are escaped. */
    private static String quote(String s) {
        return JSONObject.quote(s).replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private boolean open() {
        AndroidUtilities.cancelRunOnUIThread(release);
        AndroidUtilities.runOnUIThread(release, IDLE_MS);
        if (view != null) return true;
        try {
            String host = Plugins.asset("host.html");
            view = new WebView(ApplicationLoader.applicationContext);
            WebSettings settings = view.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setBlockNetworkLoads(true);
            settings.setAllowFileAccess(false);
            settings.setAllowContentAccess(false);
            settings.setGeolocationEnabled(false);
            settings.setDomStorageEnabled(false);
            settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
            view.addJavascriptInterface(new Bridge(view), "PrimmHost");
            view.setWebViewClient(Build.VERSION.SDK_INT >= 26 ? new GuardedClient() : new Client());
            view.loadDataWithBaseURL(null, host, "text/html", "utf-8", null);
            AndroidUtilities.runOnUIThread(startTimeout, START_MS);
            return true;
        } catch (Throwable e) {
            // No WebView on the phone, or it is being updated.
            FileLog.e(e);
            shutdown("WebView is not available");
            return false;
        }
    }

    private void release() {
        if (calls.size() == 0) shutdown(null);
        else AndroidUtilities.runOnUIThread(release, IDLE_MS);
    }

    private void shutdown(String error) {
        AndroidUtilities.cancelRunOnUIThread(release);
        AndroidUtilities.cancelRunOnUIThread(startTimeout);
        WebView old = view;
        view = null;
        ready = false;
        queue.clear();
        started.clear();
        if (old != null) {
            try {
                old.destroy();
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
        while (calls.size() > 0) finish(calls.keyAt(0), null, error == null ? "stopped" : error);
    }

    private final class Bridge {
        private final WebView owner;

        Bridge(WebView owner) {
            this.owner = owner;
        }

        @JavascriptInterface
        public void result(int id, boolean ok, String text) {
            AndroidUtilities.runOnUIThread(() -> {
                if (owner == view) finish(id, ok ? text : null, ok ? null : text == null ? "error" : text);
            });
        }
    }

    private class Client extends WebViewClient {
        @Override public void onPageFinished(WebView page, String url) {
            if (page != view || ready) return;
            ready = true;
            AndroidUtilities.cancelRunOnUIThread(startTimeout);
            ArrayList<Runnable> waiting = new ArrayList<>(queue);
            queue.clear();
            for (Runnable action : waiting) action.run();
        }

        @Override public boolean shouldOverrideUrlLoading(WebView page, String url) {
            return true;
        }

        @Override public WebResourceResponse shouldInterceptRequest(WebView page, WebResourceRequest request) {
            String scheme = request.getUrl().getScheme();
            if ("data".equals(scheme) || "blob".equals(scheme) || "about".equals(scheme)) return null;
            return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
        }
    }

    /** Without this callback Android would close the whole app when a plugin uses up the renderer's memory. */
    @TargetApi(26)
    private final class GuardedClient extends Client {
        @Override public boolean onRenderProcessGone(WebView page, RenderProcessGoneDetail detail) {
            if (page == view) shutdown("out of memory");
            return true;
        }
    }
}
