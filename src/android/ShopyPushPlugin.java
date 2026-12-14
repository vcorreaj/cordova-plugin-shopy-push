package sigmisa.com.shopy;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.RemoteMessage;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaInterface;
import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.CordovaWebView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class ShopyPushPlugin extends CordovaPlugin implements ShopyPushService.NotificationListener {
    private static final String TAG = "ShopyPushPlugin";
    private static ShopyPushPlugin instance;
    private CallbackContext messageCallback;
    private CallbackContext tokenCallback;

    @Override
    public void initialize(CordovaInterface cordova, CordovaWebView webView) {
        super.initialize(cordova, webView);
        instance = this;
        // ✅ NO iniciar el servicio aquí. Solo registrar listener.
        ShopyPushService.setNotificationListener(this);
        Log.d(TAG, "ShopyPushPlugin initialized (servicio NO iniciado aún)");
    }

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        switch (action) {
            case "startService":
                startServiceIfPermitted(callbackContext);
                return true;
            case "getToken":
                getToken(callbackContext);
                return true;
            case "onMessageReceived":
                messageCallback = callbackContext;
                return true;
            case "onTokenRefresh":
                tokenCallback = callbackContext;
                return true;
            case "isServiceRunning":
                isServiceRunning(callbackContext);
                return true;
            case "openAppSettings":
                openAppSettings(callbackContext);
                return true;
        }
        return false;
    }

    private boolean hasNotificationPermission(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            return context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private boolean isIgnoringBatteryOptimizations(Context context) {
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(context.getPackageName());
    }

    private void startServiceIfPermitted(CallbackContext callbackContext) {
        Context context = cordova.getActivity().getApplicationContext();

        if (!hasNotificationPermission(context)) {
            callbackContext.error("POST_NOTIFICATIONS no concedido");
            return;
        }

        if (!isIgnoringBatteryOptimizations(context)) {
            callbackContext.error("Optimización de batería activa");
            return;
        }

        Intent serviceIntent = new Intent(context, ShopyPushService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }
        callbackContext.success("Servicio iniciado");
    }

    private void getToken(CallbackContext callbackContext) {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                callbackContext.success(task.getResult());
                Log.d(TAG, "Token obtenido: " + task.getResult());
            } else {
                callbackContext.error("Failed to get token");
                Log.e(TAG, "Error getting token", task.getException());
            }
        });
    }

    private void isServiceRunning(CallbackContext callbackContext) {
        boolean running = (ShopyPushService.getInstance() != null);
        callbackContext.success(running ? 1 : 0);
    }

    private void openAppSettings(CallbackContext callbackContext) {
        try {
            Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(android.net.Uri.parse("package:" + cordova.getActivity().getPackageName()));
            cordova.getActivity().startActivity(intent);
            callbackContext.success("Settings opened");
            Log.d(TAG, "App settings opened");
        } catch (Exception e) {
            callbackContext.error(e.getMessage());
            Log.e(TAG, "Error opening app settings", e);
        }
    }

    @Override
    public void onMessageReceived(RemoteMessage message) {
        if (messageCallback != null) {
            try {
                JSONObject data = new JSONObject();
                for (String key : message.getData().keySet()) {
                    data.put(key, message.getData().get(key));
                }
                data.put("wasTapped", false);
                data.put("fromBackground", true);
                data.put("sentTime", System.currentTimeMillis());
                messageCallback.success(data);
                Log.d(TAG, "Message forwarded to JS: " + data.toString());
            } catch (JSONException e) {
                Log.e(TAG, "Error creating JSON response", e);
                messageCallback.error(e.getMessage());
            }
        } else {
            Log.w(TAG, "No message callback registered");
        }
    }

    @Override
    public void onTokenRefreshed(String token) {
        if (tokenCallback != null) {
            tokenCallback.success(token);
            Log.d(TAG, "Token refresh forwarded to JS: " + token);
        } else {
            Log.w(TAG, "No token callback registered");
        }
    }
}