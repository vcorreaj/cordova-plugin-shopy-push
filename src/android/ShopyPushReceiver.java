package sigmisa.com.shopy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;

public class ShopyPushReceiver extends BroadcastReceiver {
    private static final String TAG = "ShopyPushReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Log.d(TAG, "Receiver triggered: " + action);

        if (Intent.ACTION_BOOT_COMPLETED.equals(action) ||
            "android.intent.action.QUICKBOOT_POWERON".equals(action)) {

            Log.d(TAG, "BOOT_COMPLETED recibido.");

            // ✅ Android 15+ (API 35+) prohíbe iniciar servicios en primer plano
            // de tipo dataSync desde BOOT_COMPLETED.
            // Aunque el usuario tenga permisos y batería optimizada, el sistema
            // lanzará ForegroundServiceStartNotAllowedException.
            //
            // Por eso NO iniciamos el servicio aquí.
            // El servicio se iniciará cuando el usuario abra la app
            // (interacción directa del usuario), lo cual sí está permitido.
            //
            // FCM seguirá recibiendo mensajes push a través de
            // ShopyPushFirebaseService sin necesidad de este servicio.

            if (Build.VERSION.SDK_INT >= 35) {
                Log.d(TAG, "Android 15+: no se inicia ShopyPushService desde BOOT_COMPLETED (restricción del sistema)");
                return;
            }

            // ⚠️ Para Android 14 y anteriores, sí se permite iniciar el servicio
            // desde BOOT_COMPLETED, pero solo si el usuario concedió permisos
            // y desactivó la optimización de batería.

            if (!hasNotificationPermission(context)) {
                Log.w(TAG, "Sin POST_NOTIFICATIONS, no se inicia servicio tras boot");
                return;
            }

            if (!isIgnoringBatteryOptimizations(context)) {
                Log.w(TAG, "Optimización de batería activa, no se inicia servicio tras boot");
                return;
            }

            startService(context);
        }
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

    private void startService(Context context) {
        Intent serviceIntent = new Intent(context, ShopyPushService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent);
        } else {
            context.startService(serviceIntent);
        }
    }
}