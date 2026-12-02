package com.goner.app.notification;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.goner.app.R;
import com.goner.app.auth.SplashActivity;
import com.goner.app.data.repo.FcmTokenRepo;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

// 서버가 보내는 푸시 (초대, 콕 찌르기, 미루기 요청 등)
public class PushService extends FirebaseMessagingService {

    private static final String CHANNEL_ID = "push";

    @Override
    public void onNewToken(@NonNull String token) {
        // 로그인 전이면 나중에 MainActivity 들어갈 때 등록됨
        if (FirebaseAuth.getInstance().getUid() != null) FcmTokenRepo.register(token);
    }

    // 앱이 켜져 있을 땐 시스템이 알림을 안 띄워줘서 직접 띄움 (꺼져 있을 땐 시스템이 띄움)
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Map<String, String> data = message.getData();
        RemoteMessage.Notification n = message.getNotification();
        String title = n != null && n.getTitle() != null ? n.getTitle() : data.get("title");
        String body = n != null && n.getBody() != null ? n.getBody() : data.get("body");
        if (title == null && body == null) return;

        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                getString(R.string.push_channel_name), NotificationManager.IMPORTANCE_HIGH));

        Intent intent = new Intent(this, SplashActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        manager.notify((int) System.currentTimeMillis(), new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_noti_bell)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build());
    }
}
