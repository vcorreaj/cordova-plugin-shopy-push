package sigmisa.com.shopy;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;

import androidx.core.app.NotificationManagerCompat;

import com.google.firebase.messaging.FirebaseMessaging;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaInterface;
import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.CordovaWebView;
import org.apache.cordova.PluginResult;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;

public class ShopyPushPlugin extends CordovaPlugin {
    private static final String TAG = "ShopyPushPlugin";
    private static final String PERM_POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS";
    private static final int REQ_POST_NOTIFICATIONS = 5051;

    private static volatile ShopyPushPlugin instance;

    private CallbackContext messageCallback;
    private CallbackContext tokenCallback;
    private CallbackContext permissionCallback;

    private JSONObject pendingTappedMessage;
    private String pendingToken;

    @Override
    public void initialize(CordovaInterface cordova, CordovaWebView webView) {
        super.initialize(cordova, webView);
        instance = this;
        Log.d(TAG, "ShopyPushPlugin inicializado");

        Activity activity = cordova.getActivity();
        if (activity != null && activity.getIntent() != null) {
            handleNotificationIntent(activity.getIntent());
        }
    }

    @Override
    public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Activity activity = cordova.getActivity();
        if (activity != null) {
            activity.setIntent(intent);
        }
        handleNotificationIntent(intent);
    }

    @Override
    public void onDestroy() {
        if (instance == this) {
            instance = null;
        }
        super.onDestroy();
    }

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        switch (action) {
            case "checkPermissions":
                checkPermissions(callbackContext);
                return true;
            case "requestNotificationPermission":
                requestNotificationPermission(callbackContext);
                return true;
            case "startService":
                startServiceSafely(callbackContext);
                return true;
            case "stopService":
                stopServiceSafely(callbackContext);
                return true;
            case "getToken":
                getToken(callbackContext);
                return true;
            case "onMessageReceived":
                registerMessageCallback(callbackContext);
                return true;
            case "onTokenRefresh":
                registerTokenCallback(callbackContext);
                return true;
            case "isServiceRunning":
                isServiceRunning(callbackContext);
                return true;
            case "clearNotifications":
                clearNotifications(callbackContext);
                return true;
            case "openAppSettings":
                openAppSettings(callbackContext);
                return true;
            case "openNotificationSettings":
                openNotificationSettings(callbackContext);
                return true;
            case "openBatterySettings":
                openBatterySettings(callbackContext);
                return true;
            default:
                return false;
        }
    }

    private boolean hasNotificationPermission(Context context) {
        boolean systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled();
        if (Build.VERSION.SDK_INT >= 33) {
            boolean runtimeGranted = context.checkSelfPermission(PERM_POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
            return runtimeGranted && systemEnabled;
        }
        return systemEnabled;
    }

    private boolean isIgnoringBatteryOptimizations(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(context.getPackageName());
        }
        return true;
    }

    private void checkPermissions(CallbackContext callbackContext) {
        Context context = cordova.getActivity().getApplicationContext();
        try {
            JSONObject status = new JSONObject();
            status.put("notifications", hasNotificationPermission(context));
            status.put("batteryUnrestricted", isIgnoringBatteryOptimizations(context));
            status.put("serviceRunning", ShopyPushService.getInstance() != null);
            status.put("sdkInt", Build.VERSION.SDK_INT);
            callbackContext.success(status);
        } catch (JSONException e) {
            callbackContext.error(e.getMessage());
        }
    }

    private void requestNotificationPermission(CallbackContext callbackContext) {
        Activity activity = cordova.getActivity();
        Context context = activity.getApplicationContext();

        if (hasNotificationPermission(context)) {
            sendPermissionResult(callbackContext, true, false);
            return;
        }

        if (Build.VERSION.SDK_INT >= 33) {
            boolean runtimeGranted = context.checkSelfPermission(PERM_POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
            if (!runtimeGranted) {
                this.permissionCallback = callbackContext;
                cordova.requestPermission(this, REQ_POST_NOTIFICATIONS, PERM_POST_NOTIFICATIONS);
                return;
            }
        }

        // Si en Android <= 12 (o con permiso concedido pero canal bloqueado) están apagadas en Ajustes
        sendPermissionResult(callbackContext, false, true);
    }

    // Compatibilidad con cordova-android 11, 12, 13 y 14+
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) throws JSONException {
        handlePermissionResult(requestCode, grantResults);
    }

    // Compatibilidad con cordova-android 9 y 10
    public void onRequestPermissionResult(int requestCode, String[] permissions, int[] grantResults) throws JSONException {
        handlePermissionResult(requestCode, grantResults);
    }

    private void handlePermissionResult(int requestCode, int[] grantResults) {
        if (requestCode != REQ_POST_NOTIFICATIONS) {
            return;
        }

        CallbackContext cb = this.permissionCallback;
        this.permissionCallback = null;
        if (cb == null) {
            return;
        }

        Activity activity = cordova.getActivity();
        Context context = activity != null ? activity.getApplicationContext() : null;

        boolean granted = grantResults != null
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED
                && (context == null || NotificationManagerCompat.from(context).areNotificationsEnabled());

        boolean shouldOpenSettings = false;
        if (!granted) {
            if (Build.VERSION.SDK_INT >= 33 && activity != null) {
                shouldOpenSettings = !activity.shouldShowRequestPermissionRationale(PERM_POST_NOTIFICATIONS);
            } else {
                shouldOpenSettings = true;
            }
        }

        sendPermissionResult(cb, granted, shouldOpenSettings);
    }

    private void sendPermissionResult(CallbackContext cb, boolean granted, boolean shouldOpenSettings) {
        try {
            JSONObject res = new JSONObject();
            res.put("granted", granted);
            res.put("shouldOpenSettings", shouldOpenSettings);
            cb.success(res);
        } catch (JSONException e) {
            cb.error(e.getMessage());
        }
    }

    private void startServiceSafely(CallbackContext callbackContext) {
        Context context = cordova.getActivity().getApplicationContext();

        if (!hasNotificationPermission(context)) {
            callbackContext.error("POST_NOTIFICATIONS_DENIED");
            return;
        }

        if (ShopyPushService.getInstance() != null) {
            sendServiceStartSuccess(callbackContext, context, "Servicio ya activo");
            return;
        }

        if (!ShopyPushNotification.isAppInForeground(context)) {
            callbackContext.error("APP_NOT_IN_FOREGROUND");
            return;
        }

        try {
            Intent serviceIntent = new Intent(context, ShopyPushService.class);
            // Al estar la app en primer plano, startService() permite que ShopyPushService
            // llame a startForeground() y, si Android 15+ agotó las 6h de dataSync,
            // pueda cerrarse con stopSelf() sin disparar ForegroundServiceDidNotStartInTimeException.
            context.startService(serviceIntent);
            sendServiceStartSuccess(callbackContext, context, "Servicio iniciado");
        } catch (Exception e) {
            Log.e(TAG, "Error iniciando ShopyPushService: " + e.getMessage(), e);
            callbackContext.error("SERVICE_START_ERROR: " + e.getMessage());
        }
    }

    private void sendServiceStartSuccess(CallbackContext callbackContext, Context context, String message) {
        try {
            JSONObject res = new JSONObject();
            res.put("started", true);
            res.put("message", message);
            res.put("batteryUnrestricted", isIgnoringBatteryOptimizations(context));
            callbackContext.success(res);
        } catch (JSONException e) {
            callbackContext.success(message);
        }
    }

    private void stopServiceSafely(CallbackContext callbackContext) {
        try {
            Context context = cordova.getActivity().getApplicationContext();
            Intent serviceIntent = new Intent(context, ShopyPushService.class);
            context.stopService(serviceIntent);
            callbackContext.success("Servicio detenido");
        } catch (Exception e) {
            callbackContext.error(e.getMessage());
        }
    }

    private void getToken(CallbackContext callbackContext) {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                callbackContext.success(task.getResult());
            } else {
                String msg = (task.getException() != null) ? task.getException().getMessage() : "Failed to get token";
                callbackContext.error(msg);
                Log.e(TAG, "Error obteniendo token FCM", task.getException());
            }
        });
    }

    private void registerMessageCallback(CallbackContext callbackContext) {
        this.messageCallback = callbackContext;

        PluginResult keepAlive = new PluginResult(PluginResult.Status.NO_RESULT);
        keepAlive.setKeepCallback(true);
        callbackContext.sendPluginResult(keepAlive);

        if (pendingTappedMessage != null) {
            JSONObject toSend = pendingTappedMessage;
            pendingTappedMessage = null;
            sendMessageToJs(toSend);
        }
    }

    private void registerTokenCallback(CallbackContext callbackContext) {
        this.tokenCallback = callbackContext;

        PluginResult keepAlive = new PluginResult(PluginResult.Status.NO_RESULT);
        keepAlive.setKeepCallback(true);
        callbackContext.sendPluginResult(keepAlive);

        if (pendingToken != null) {
            String token = pendingToken;
            pendingToken = null;
            sendTokenToJs(token);
        }
    }

    private void isServiceRunning(CallbackContext callbackContext) {
        boolean running = (ShopyPushService.getInstance() != null);
        callbackContext.success(running ? 1 : 0);
    }

    private void clearNotifications(CallbackContext callbackContext) {
        Context context = cordova.getActivity().getApplicationContext();
        ShopyPushNotification.clearAlertNotifications(context);
        callbackContext.success("Notificaciones limpiadas");
    }

    private void openAppSettings(CallbackContext callbackContext) {
        try {
            Activity activity = cordova.getActivity();
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
            callbackContext.success("App settings opened");
        } catch (Exception e) {
            callbackContext.error(e.getMessage());
        }
    }

    private void openNotificationSettings(CallbackContext callbackContext) {
        Activity activity = cordova.getActivity();
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                intent.putExtra(Settings.EXTRA_APP_PACKAGE, activity.getPackageName());
            } else {
                intent = new Intent("android.settings.APP_NOTIFICATION_SETTINGS");
                intent.putExtra("app_package", activity.getPackageName());
                intent.putExtra("app_uid", activity.getApplicationInfo().uid);
            }
            activity.startActivity(intent);
            callbackContext.success("Notification settings opened");
        } catch (Exception e) {
            openAppSettings(callbackContext);
        }
    }

    private void openBatterySettings(CallbackContext callbackContext) {
        Activity activity = cordova.getActivity();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                activity.startActivity(intent);
                callbackContext.success("Battery optimization settings opened");
            } else {
                openAppSettings(callbackContext);
            }
        } catch (Exception e) {
            openAppSettings(callbackContext);
        }
    }

    private void handleNotificationIntent(Intent intent) {
        if (intent == null || intent.getExtras() == null) {
            return;
        }

        Bundle extras = intent.getExtras();
        boolean fromLocalNotif = extras.getBoolean("fromNotification", false);
        boolean fromFcmTray = extras.containsKey("google.message_id") || extras.containsKey("gcm.message_id");

        if (!fromLocalNotif && !fromFcmTray) {
            return;
        }

        try {
            JSONObject data = new JSONObject();
            for (String key : extras.keySet()) {
                Object val = extras.get(key);
                if (val != null) {
                    data.put(key, String.valueOf(val));
                }
            }
            data.put("wasTapped", true);
            data.put("fromBackground", true);

            String rawScreen = data.optString("screen", "");
            if (rawScreen.isEmpty() || "/tabs/notifications".equals(rawScreen)) {
                data.put("screen", "/tabs/notificaciones");
            }

            intent.removeExtra("fromNotification");
            intent.removeExtra("google.message_id");
            intent.removeExtra("gcm.message_id");

            if (messageCallback != null) {
                sendMessageToJs(data);
            } else {
                pendingTappedMessage = data;
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error leyendo extras de notificación", e);
        }
    }

    private void sendMessageToJs(JSONObject data) {
        if (messageCallback != null) {
            PluginResult result = new PluginResult(PluginResult.Status.OK, data);
            result.setKeepCallback(true);
            messageCallback.sendPluginResult(result);
        }
    }

    private void sendTokenToJs(String token) {
        if (tokenCallback != null) {
            PluginResult result = new PluginResult(PluginResult.Status.OK, token);
            result.setKeepCallback(true);
            tokenCallback.sendPluginResult(result);
        }
    }

    public static void notifyMessageReceived(String title, String body, Map<String, String> dataMap, boolean wasTapped) {
        ShopyPushPlugin plugin = instance;
        if (plugin == null) {
            return;
        }

        try {
            JSONObject json = new JSONObject();
            if (dataMap != null) {
                for (Map.Entry<String, String> entry : dataMap.entrySet()) {
                    json.put(entry.getKey(), entry.getValue());
                }
            }
            if (title != null && !json.has("title")) {
                json.put("title", title);
            }
            if (body != null && !json.has("body")) {
                json.put("body", body);
            }
            String rawScreen = json.optString("screen", "");
            if (rawScreen.isEmpty() || "/tabs/notifications".equals(rawScreen)) {
                json.put("screen", "/tabs/notificaciones");
            }
            json.put("wasTapped", wasTapped);
            json.put("sentTime", System.currentTimeMillis());

            plugin.sendMessageToJs(json);
        } catch (JSONException e) {
            Log.e(TAG, "Error enviando mensaje a JS", e);
        }
    }

    public static void notifyTokenRefresh(String token) {
        ShopyPushPlugin plugin = instance;
        if (plugin != null) {
            if (plugin.tokenCallback != null) {
                plugin.sendTokenToJs(token);
            } else {
                plugin.pendingToken = token;
            }
        }
    }
}