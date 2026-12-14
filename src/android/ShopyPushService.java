package sigmisa.com.shopy;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import com.google.firebase.messaging.FirebaseMessaging;

import java.util.Map;

public class ShopyPushService extends Service {
    private static final String TAG = "ShopyPushService";
    private static final int NOTIFICATION_ID = 9999;

    private static volatile ShopyPushService instance;
    private Handler mainHandler;

    public static ShopyPushService getInstance() {
        return instance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        mainHandler = new Handler(Looper.getMainLooper());

        Notification notification = ShopyPushNotification.createForegroundNotification(
                this,
                "Shopy",
                "Recibiendo notificaciones..."
        );

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                );
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
            Log.d(TAG, "ShopyPushService activo en primer plano");
            initFCM();
        } catch (Exception e) {
            Log.e(TAG, "Error iniciando foreground service: " + e.getMessage(), e);
            instance = null;
            stopSelf();
        }
    }

    private void initFCM() {
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                ShopyPushPlugin.notifyTokenRefresh(task.getResult());
            } else {
                Log.e(TAG, "Error obteniendo token FCM en servicio", task.getException());
            }
        });
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    public void onTimeout(int startId) {
        Log.w(TAG, "Timeout de servicio alcanzado, deteniendo limpiamente");
        stopForegroundSafe();
        stopSelf(startId);
    }

    public void onTimeout(int startId, int fgsType) {
        Log.w(TAG, "Timeout Android 15 (dataSync) alcanzado, deteniendo limpiamente");
        stopForegroundSafe();
        stopSelf(startId);
    }

    private void stopForegroundSafe() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE);
            } else {
                stopForeground(true);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "ShopyPushService destruido");
        instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public void processFcmMessage(final String title, final String body, final Map<String, String> data) {
        mainHandler.post(() -> {
            ShopyPushPlugin.notifyMessageReceived(title, body, data, false);
            ShopyPushNotification.showNotification(ShopyPushService.this, title, body, data);
        });
    }
}