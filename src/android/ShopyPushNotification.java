package sigmisa.com.shopy;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import java.util.List;
import java.util.Map;

public class ShopyPushNotification {
    private static final String TAG = "ShopyPushNotification";
    private static final int BRAND_COLOR = Color.parseColor("#e72b3b");

    public static final String ALERTS_CHANNEL_ID = "shopy_notifications_channel";
    public static final String SERVICE_CHANNEL_ID = "shopy_push_channel";

    public static void createAlertsChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    ALERTS_CHANNEL_ID,
                    "Shopy Notificaciones",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Alertas y notificaciones de Shopy");
            channel.enableLights(true);
            channel.enableVibration(true);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void createServiceChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    SERVICE_CHANNEL_ID,
                    "Shopy Servicio Activo",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Mantiene activa la recepción de notificaciones");
            channel.setSound(null, null);
            channel.enableVibration(false);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static void showNotification(Context context, String title, String body, Map<String, String> data) {
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;

            createAlertsChannel(context);

            int notificationId = (int) (System.currentTimeMillis() & 0x7FFFFFFF);
            if (notificationId == 9999) {
                notificationId = 10000;
            }

            Intent intent = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
            if (intent != null) {
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                intent.putExtra("fromNotification", true);

                if (data != null) {
                    for (Map.Entry<String, String> entry : data.entrySet()) {
                        if (entry.getValue() != null) {
                            intent.putExtra(entry.getKey(), entry.getValue());
                        }
                    }
                }

                String screen = (data != null) ? data.get("screen") : null;
                if (screen == null || screen.isEmpty() || "/tabs/notifications".equals(screen)) {
                    intent.putExtra("screen", "/tabs/notificaciones");
                }
            }

            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }

            PendingIntent pendingIntent = PendingIntent.getActivity(context, notificationId, intent, flags);

            String safeTitle = (title != null && !title.isEmpty()) ? title : "Nueva notificación";
            String safeBody = (body != null) ? body : "";

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, ALERTS_CHANNEL_ID)
                    .setContentTitle(safeTitle)
                    .setContentText(safeBody)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(safeBody))
                    .setSmallIcon(getNotificationIcon(context))
                    .setColor(BRAND_COLOR)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(Notification.DEFAULT_ALL)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setCategory(NotificationCompat.CATEGORY_MESSAGE);

            manager.notify(notificationId, builder.build());
        } catch (Exception e) {
            Log.e(TAG, "Error mostrando notificación: " + e.getMessage(), e);
        }
    }

    public static Notification createForegroundNotification(Context context, String title, String text) {
        createServiceChannel(context);

        Intent intent = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (intent != null) {
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        }

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(context, 9999, intent, flags);

        return new NotificationCompat.Builder(context, SERVICE_CHANNEL_ID)
                .setContentTitle(title != null ? title : "Shopy")
                .setContentText(text != null ? text : "Recibiendo notificaciones...")
                .setSmallIcon(getNotificationIcon(context))
                .setColor(BRAND_COLOR)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(pendingIntent)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build();
    }

    public static void clearAlertNotifications(Context context) {
        try {
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager == null) return;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                StatusBarNotification[] active = manager.getActiveNotifications();
                if (active != null) {
                    for (StatusBarNotification sbn : active) {
                        if (sbn.getId() != 9999) {
                            manager.cancel(sbn.getId());
                        }
                    }
                }
            } else {
                manager.cancelAll();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error limpiando notificaciones: " + e.getMessage());
        }
    }

    private static int getNotificationIcon(Context context) {
        // 1. Usar res/drawable/ic_notificacion.png definido en config.xml
        int iconId = context.getResources().getIdentifier(
                "ic_notificacion",
                "drawable",
                context.getPackageName()
        );
        if (iconId != 0) {
            return iconId;
        }

        // 2. Respaldo en mipmap
        iconId = context.getResources().getIdentifier(
                "ic_notificacion",
                "mipmap",
                context.getPackageName()
        );
        if (iconId != 0) {
            return iconId;
        }

        // 3. Respaldo del sistema con transparencia válida (evita el cuadro sólido de ic_launcher)
        return android.R.drawable.ic_popup_reminder;
    }

    public static boolean isAppInForeground(Context context) {
        try {
            ActivityManager activityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (activityManager == null) return false;

            List<ActivityManager.RunningAppProcessInfo> processes = activityManager.getRunningAppProcesses();
            if (processes != null) {
                for (ActivityManager.RunningAppProcessInfo process : processes) {
                    if (process.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) {
                        for (String pkg : process.pkgList) {
                            if (pkg.equals(context.getPackageName())) {
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error comprobando foreground: " + e.getMessage());
        }
        return false;
    }
}