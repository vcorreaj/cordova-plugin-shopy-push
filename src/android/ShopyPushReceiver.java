package sigmisa.com.shopy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

public class ShopyPushReceiver extends BroadcastReceiver {
    private static final String TAG = "ShopyPushReceiver";
    
    // ShopyPushReceiver.java
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Log.d(TAG, "Receiver triggered: " + action);

        if (Intent.ACTION_BOOT_COMPLETED.equals(action) ||
            "android.intent.action.QUICKBOOT_POWERON".equals(action)) {

            // ✅ Verificar permisos antes de iniciar
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                boolean hasNotifPerm = context.checkSelfPermission(
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED;
                if (!hasNotifPerm) {
                    Log.w(TAG, "Sin permiso de notificaciones, no se inicia servicio tras arranque");
                    return;
                }
            }

            // ✅ Verificar también si el usuario desactivó la optimización de batería
            // Si no la desactivó, el sistema puede bloquear el inicio desde segundo plano
            android.os.PowerManager pm = (android.os.PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null && !pm.isIgnoringBatteryOptimizations(context.getPackageName())) {
                Log.w(TAG, "Optimización de batería activa, no se inicia servicio tras arranque");
                return;
            }

            startService(context);
        }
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