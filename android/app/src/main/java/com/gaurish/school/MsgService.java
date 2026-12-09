package com.gaurish.school;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.app.Notification;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class MsgService extends FirebaseMessagingService {
  @Override public void onMessageReceived(RemoteMessage m) {
    RemoteMessage.Notification n = m.getNotification();
    if (n == null) return;
    MainActivity.makeChannel(this);
    PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "notices") : new Notification.Builder(this);
    b.setSmallIcon(R.mipmap.ic_launcher).setContentTitle(n.getTitle()).setContentText(n.getBody())
     .setStyle(new Notification.BigTextStyle().bigText(n.getBody())).setAutoCancel(true).setContentIntent(pi);
    ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify((int) System.currentTimeMillis(), b.build());
  }
}
