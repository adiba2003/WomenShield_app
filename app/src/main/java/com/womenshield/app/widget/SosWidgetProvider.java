package com.womenshield.app.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.womenshield.app.R;
import com.womenshield.app.service.ShieldForegroundService;

public class SosWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_WIDGET_SOS = "com.womenshield.app.ACTION_WIDGET_SOS";

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            Intent intent = new Intent(context, SosWidgetProvider.class);
            intent.setAction(ACTION_WIDGET_SOS);
            PendingIntent pi = PendingIntent.getBroadcast(context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_sos);
            views.setOnClickPendingIntent(R.id.widgetRoot, pi);
            appWidgetManager.updateAppWidget(id, views);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_WIDGET_SOS.equals(intent.getAction())) {
            ShieldForegroundService.triggerSos(context, "WIDGET");
        }
    }
}
