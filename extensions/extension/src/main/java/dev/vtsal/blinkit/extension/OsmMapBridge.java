package dev.vtsal.blinkit.extension;

import android.annotation.SuppressLint;
import android.app.Fragment;
import android.graphics.Color;
import android.graphics.Point;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.view.Gravity;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * OSM basemap adapter for the verified Blinkit 18.44.0 map-ready callbacks.
 * Stock map remains the source of truth for gestures, projection, selection,
 * native camera callbacks and application data. Never synthesize an address,
 * order position or success callback.
 */
public final class OsmMapBridge {
    private static final String TAG = "VtsalOsmMap";
    private static final String ORIGIN = "https://blinkit-map.invalid/";
    private static final String TILE_HOST = "tiles.openfreemap.org";
    private static final String MAP_VIEW = "com.google.android.gms.maps.MapView";
    private static final String ADDRESS_VIEW = "com.blinkit.commons.ui.ui.customviews.AddressMapView";
    private static final String LAT_LNG = "com.google.android.gms.maps.model.LatLng";
    private static final String MARKER_DATA = "com.blinkit.commons.ui.base.data.MarkerData";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    // Main-thread only. Weak references and detach listeners prevent retaining activities.
    private static final Map<FrameLayout, WeakReference<Session>> SESSIONS = new WeakHashMap<>();
    private OsmMapBridge() {}

    public static void attachView(Object owner, Object map) {
        schedule(owner, map, 0, 0);
    }

    public static void attachFragment(Object owner, Object map) {
        schedule(owner, map, 1, 0);
    }

    public static void attachLegacy(Object owner, Object map) {
        schedule(owner, map, 2, 0);
    }

    public static void observeLegacy(Object owner) {
        schedule(owner, null, 2, 0);
    }

    private static void schedule(Object owner, Object map, int kind, int attempt) {
        if (owner == null || (map == null && kind != 2)) return;
        MAIN.postDelayed(() -> {
            try {
                Object current = kind == 2 ? optionalField(owner, "T1") : map;
                Object container = kind == 1 ? ((Fragment) owner).getView() :
                    optionalField(owner, kind == 2 ? "b2" : "d");
                if (current == null) {
                    if (attempt < 40) schedule(owner, map, kind, attempt + 1);
                    else Log.w(TAG, "Native map-ready callback not available");
                    return;
                }
                if (!(container instanceof FrameLayout)) {
                    if (attempt < 40) schedule(owner, map, kind, attempt + 1);
                    else Log.w(TAG, "Native map container unavailable");
                    return;
                }
                FrameLayout frame = (FrameLayout) container;
                if (kind != 1 && !MAP_VIEW.equals(frame.getClass().getName())) return;
                if (!frame.isAttachedToWindow() || frame.getWidth() == 0 || frame.getHeight() == 0) {
                    if (attempt < 40) schedule(owner, map, kind, attempt + 1);
                    else Log.w(TAG, "Native map container unavailable");
                    return;
                }
                WeakReference<Session> ref = SESSIONS.get(frame);
                Session previous = ref == null ? null : ref.get();
                if (previous != null) {
                    if (previous.map == current && !previous.closed) return;
                    previous.close();
                }
                Session session = new Session(frame, owner, current, kind);
                SESSIONS.put(frame, new WeakReference<>(session));
                session.start();
                Log.i(TAG, "Renderer attached to map kind " + kind);
            } catch (Exception | LinkageError ignored) {
                Log.w(TAG, "Could not attach map renderer");
            }
        }, attempt == 0 ? 0 : 250);
    }

    private static Object field(Object object, String name) throws ReflectiveOperationException {
        if (object == null) return null;
        Field f = object.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(object);
    }
    private static Object optionalField(Object o, String name) {
        try { return field(o, name); } catch (Exception ignored) { return null; }
    }
    private static Object call(Object o, String name) throws ReflectiveOperationException {
        return o.getClass().getMethod(name).invoke(o);
    }
    private static double number(Object n) {
        return n instanceof Number ? ((Number)n).doubleValue() : Double.NaN;
    }
    private static JSONArray coordinate(Object ll) {
        if (ll == null || !LAT_LNG.equals(ll.getClass().getName())) return null;
        return coordinate(number(optionalField(ll, "a")), number(optionalField(ll, "b")));
    }
    private static JSONArray coordinate(double lat, double lon) {
        if (!OsmGeometry.valid(lat, lon)) return null;
        try { return new JSONArray().put(lon).put(lat); }
        catch (Exception ignored) { return null; }
    }
    private static JSONArray marker(Object data) {
        if (data == null || !MARKER_DATA.equals(data.getClass().getName())) return null;
        return coordinate(number(optionalField(data, "latitude")), number(optionalField(data, "longitude")));
    }
    private static boolean addressScreen(View view) {
        for (ViewParent p = view.getParent(); p instanceof View; p = p.getParent()) {
            if (ADDRESS_VIEW.equals(p.getClass().getName())) return true;
        }
        return false;
    }
    private static void append(JSONArray list, JSONArray point) {
        if (point != null && list.length() < 128) list.put(point);
    }
    private static JSONArray nativeLine(Object line) {
        if (line == null) return null;
        try {
            Object value = call(line, "a");
            if (!(value instanceof List<?>)) return null;
            JSONArray out = new JSONArray();
            for (Object point : (List<?>)value) {
                JSONArray coord = coordinate(point);
                if (coord == null || out.length() >= 10000) return null;
                out.put(coord);
            }
            return out.length() >= 2 ? out : null;
        } catch (Exception ignored) { return null; }
    }
    private static JSONArray modelLine(Object path) {
        if (path == null) return null;
        Object raw = optionalField(path, "polyline");
        if (!(raw instanceof String)) return null;
        double[][] points = OsmGeometry.decodePolyline((String)raw);
        if (points == null) return null;
        JSONArray result = new JSONArray();
        for (double[] point : points) {
            JSONArray c = coordinate(point[0], point[1]);
            if (c == null) return null;
            result.put(c);
        }
        return result;
    }

    private static final class PassiveWebView extends WebView {
        PassiveWebView(FrameLayout frame) { super(frame.getContext()); }
        // The underlying native map receives the original touch stream.
        @Override public boolean dispatchTouchEvent(MotionEvent event) { return false; }
    }

    private static final class Session implements View.OnAttachStateChangeListener, Runnable {
        final FrameLayout frame;
        final Object owner, map;
        final int kind;
        final PassiveWebView web;
        final TextView status;
        final long started = android.os.SystemClock.uptimeMillis();
        String phase = "OSM-01";
        final Method getCamera, getProjection;
        boolean closed, loaded, pending, warned, visible;
        String lastCamera = "", lastFeatures = "";
        long featureTime;
        Session(FrameLayout f, Object o, Object m, int type) throws ReflectiveOperationException {
            frame = f; owner = o; map = m; kind = type;
            getCamera = map.getClass().getMethod("h");
            getProjection = map.getClass().getMethod("i");
            web = new PassiveWebView(frame);
            status = new TextView(frame.getContext());
            status.setTextColor(Color.WHITE);
            status.setTextSize(11);
            status.setBackgroundColor(0xE8333333);
            status.setPadding(10, 5, 10, 5);
            status.setVisibility(View.GONE);
            status.setClickable(false);
            status.setFocusable(false);
        }

        @SuppressLint("SetJavaScriptEnabled")
        void start() {
            try {
                web.setBackgroundColor(Color.TRANSPARENT);
                web.setAlpha(0f);
                web.setClickable(false);
                web.setFocusable(false);
                web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
                WebSettings s = web.getSettings();
                s.setJavaScriptEnabled(true);
                s.setAllowFileAccess(false);
                s.setAllowContentAccess(false);
                s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
                s.setJavaScriptCanOpenWindowsAutomatically(false);
                s.setSupportMultipleWindows(false);
                s.setGeolocationEnabled(false);
                s.setDomStorageEnabled(false);
                s.setCacheMode(WebSettings.LOAD_DEFAULT);
                s.setUserAgentString(s.getUserAgentString() + " VtsalBlinkitMap/1.0");
                android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
                web.setWebViewClient(new WebViewClient() {
                    @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                        return true;
                    }
                    @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest request) {
                        Uri u = request.getUrl();
                        if (!"https".equals(u.getScheme())) return blocked();
                        if (TILE_HOST.equals(u.getHost())) return null;
                        if (!"blinkit-map.invalid".equals(u.getHost())) return blocked();
                        String path = u.getPath();
                        String mime;
                        if ("/index.html".equals(path)) mime = "text/html";
                        else if ("/map.js".equals(path) || "/maplibre-gl.js".equals(path)) mime = "application/javascript";
                        else if ("/maplibre-gl.css".equals(path)) mime = "text/css";
                        else return blocked();
                        try {
                            return new WebResourceResponse(mime, "UTF-8",
                                frame.getContext().getAssets().open("vtsal_osm" + path));
                        } catch (Exception e) { return blocked(); }
                    }
                    @Override public void onPageFinished(WebView v, String url) {
                        if (!closed && (ORIGIN + "index.html").equals(url)) {
                            loaded = true;
                            phase = "OSM-02";
                            Log.i(TAG, "Local map document loaded");
                        }
                    }
                    @Override public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail detail) {
                        close();
                        return true;
                    }
                });
                frame.addView(web, new FrameLayout.LayoutParams(-1, -1));
                FrameLayout.LayoutParams badge = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
                badge.setMargins(4, 4, 4, 4);
                frame.addView(status, badge);
                frame.addOnAttachStateChangeListener(this);
                web.loadUrl(ORIGIN + "index.html");
                frame.post(this);
            } catch (RuntimeException | LinkageError e) {
                close();
            }
        }
        private WebResourceResponse blocked() {
            return new WebResourceResponse("text/plain", "UTF-8", 403, "Blocked", java.util.Collections.emptyMap(),
                new ByteArrayInputStream(new byte[0]));
        }

        private JSONObject camera() throws Exception {
            Object cam = getCamera.invoke(map);
            Object ll = field(cam, "a");
            JSONArray coord = coordinate(ll);
            if (coord == null) return null;
            double lon = coord.getDouble(0), lat = coord.getDouble(1);
            double zoom = number(field(cam, "b"));
            double tilt = number(field(cam, "c")), bearing = number(field(cam, "d"));
            // Mercator alignment is reliable only for the stock flat camera.
            if (Math.abs(tilt) > 1 || !Double.isFinite(bearing) || !Double.isFinite(zoom)
                    || zoom < 2 || zoom > 24 || (lat == 0 && lon == 0)) return null;
            Object projection = getProjection.invoke(map);
            Method screen = projection.getClass().getMethod("A", ll.getClass());
            Point center = (Point)screen.invoke(projection, ll);
            // Calibrate the MapLibre 512px world scale to Google's actual projection
            // rather than assuming a particular density or Google zoom offset.
            double density = web.getResources().getDisplayMetrics().density;
            double delta = Math.min(2, 360.0 * 64 / (256 * Math.pow(2, zoom)));
            double nextLon = OsmGeometry.wrapLongitude(lon + delta);
            Object test = ll.getClass().getConstructor(double.class, double.class).newInstance(lat, nextLon);
            Point east = (Point)screen.invoke(projection, test);
            double distance = Math.hypot(east.x - center.x, east.y - center.y);
            double mapZoom = OsmGeometry.mapLibreZoom(distance, density, delta);
            if (!Double.isFinite(mapZoom) || mapZoom < 0 || mapZoom > 24
                    || center.x < 0 || center.y < 0 || center.x > frame.getWidth() || center.y > frame.getHeight())
                return null;
            return new JSONObject().put("center", coord).put("zoom", mapZoom).put("bearing", bearing)
                .put("x", (double)center.x / frame.getWidth())
                .put("y", (double)center.y / frame.getHeight())
                .put("width", frame.getWidth()).put("height", frame.getHeight());
        }

        private JSONObject features() throws Exception {
            JSONArray markers = new JSONArray(), lines = new JSONArray();
            if (kind == 1) {
                for (String name : new String[]{"Z","Q0","R0","S0","T0"}) {
                    append(markers, marker(optionalField(owner, name)));
                }
                for (String name : new String[]{"x","y","X","Y"}) {
                    Object m = optionalField(owner, name);
                    if (m != null) try { append(markers, coordinate(call(m, "a"))); } catch (Exception ignored) {}
                }
                for (String name : new String[]{"X0","Y0","Z0"}) {
                    JSONArray line = nativeLine(optionalField(owner, name));
                    if (line != null) lines.put(line);
                }
                if (lines.length() == 0) {
                    JSONArray line = modelLine(optionalField(owner, "a1"));
                    if (line != null) lines.put(line);
                }
            } else if (kind == 0 && !addressScreen(frame)) {
                Object data = optionalField(owner, "X0");
                Object list = optionalField(data, "markers");
                if (list instanceof List<?>) {
                    for (Object m : (List<?>) list) append(markers, marker(m));
                }
                Object paths = optionalField(data, "paths");
                if (paths instanceof List<?>) for (Object path : (List<?>)paths) {
                    if (lines.length() >= 32) break;
                    JSONArray line = modelLine(path);
                    if (line != null) lines.put(line);
                }
            }
            return new JSONObject().put("markers", markers).put("lines", lines);
        }

        @Override public void run() {
            if (closed) return;
            if (!frame.isAttachedToWindow()) { close(); return; }
            if (loaded && !pending && frame.isShown() && frame.getWidth() > 0 && frame.getHeight() > 0
                    && frame.getWindowVisibility() == View.VISIBLE) {
                try {
                    JSONObject c = camera();
                    if (c == null) {
                        phase = "OSM-02";
                        visible = false;
                        web.setAlpha(0f);
                        lastCamera = "";
                    } else {
                        String cameraJson = c.toString();
                        long now = android.os.SystemClock.uptimeMillis();
                        String featureJson = "";
                        if (now - featureTime >= 500) {
                            featureTime = now;
                            String next = features().toString();
                            if (!next.equals(lastFeatures)) { featureJson = next; }
                        }
                        String command = "(function(){if(!window.vtsMap)return 0;";
                        if (!cameraJson.equals(lastCamera)) {
                            command += "window.vtsMap.camera(" + cameraJson + ");";

                        }
                        if (!featureJson.isEmpty()) command += "window.vtsMap.features(" + featureJson + ");";
                        command += "return window.vtsMap.ready()?2:1;})()";
                        final String sentFeatures = featureJson;
                        pending = true;
                        web.evaluateJavascript(command, result -> {
                            pending = false;
                            if (!closed) {
                                boolean ready = "2".equals(result);
                                if (ready || "1".equals(result)) {
                                    lastCamera = cameraJson;
                                    if (!sentFeatures.isEmpty()) lastFeatures = sentFeatures;
                                    phase = "OSM-04";
                                } else {
                                    lastCamera = "";
                                    lastFeatures = "";
                                    phase = "OSM-03";
                                }
                                web.setAlpha(ready ? 1f : 0f);
                                if (ready && !visible) Log.i(TAG, "Independent map visible");
                                visible = ready;
                            }
                        });
                    }
                } catch (Exception | LinkageError e) {
                    pending = false;
                    visible = false;
                    phase = "OSM-02";
                    web.setAlpha(0f);
                    lastCamera = "";
                    if (!warned) { warned = true; Log.w(TAG, "Stock camera unavailable; native map retained"); }
                }
            } else if (!frame.isShown()) {
                web.setAlpha(0f);
            }
            // Visible, non-sensitive test diagnostic only after a prolonged failure.
            boolean showFailure = !visible && frame.isShown() &&
                android.os.SystemClock.uptimeMillis() - started >= 10000;
            status.setText("Map unavailable · " + phase);
            status.setVisibility(showFailure ? View.VISIBLE : View.GONE);
            frame.postDelayed(this, 180);
        }
        @Override public void onViewAttachedToWindow(View v) {}
        @Override public void onViewDetachedFromWindow(View v) { close(); }
        void close() {
            if (closed) return;
            closed = true;
            frame.removeCallbacks(this);
            frame.removeOnAttachStateChangeListener(this);
            WeakReference<Session> ref = SESSIONS.get(frame);
            if (ref != null && ref.get() == this) SESSIONS.remove(frame);
            try {
                web.stopLoading();
                if (status.getParent() == frame) frame.removeView(status);
                if (web.getParent() == frame) frame.removeView(web);
                web.destroy();
            } catch (RuntimeException ignored) {}
        }
    }
}
