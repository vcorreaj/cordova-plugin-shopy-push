package sigmisa.com.shopy;

import android.util.Log;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.HashMap;
import java.util.Map;

public class ShopyPushFirebaseService extends FirebaseMessagingService {
    private static final String TAG = "ShopyPushFirebase";

    @Override
    public void onMessageReceived(RemoteMessage message) {
        Log.d(TAG, "FCM recibido. Data size: " + message.getData().size());

        Map<String, String> data = new HashMap<>(message.getData());
        String title = data.get("title");
        String body = data.get("body");

        RemoteMessage.Notification notif = message.getNotification();
        if (notif != null) {
            if (title == null && notif.getTitle() != null) {
                title = notif.getTitle();
                data.put("title", title);
            }
            if (body == null && notif.getBody() != null) {
                body = notif.getBody();
                data.put("body", body);
            }
        }

        if (data.isEmpty() && notif == null) {
            return;
        }

        if (title == null) title = "Nueva notificación";
        if (body == null) body = "";

        ShopyPushService service = ShopyPushService.getInstance();
        if (service != null) {
            service.processFcmMessage(title, body, data);
        } else {
            ShopyPushPlugin.notifyMessageReceived(title, body, data, false);
            ShopyPushNotification.showNotification(getApplicationContext(), title, body, data);
        }
    }

    @Override
    public void onNewToken(String token) {
        Log.d(TAG, "FCM Token actualizado");
        ShopyPushPlugin.notifyTokenRefresh(token);
    }
}