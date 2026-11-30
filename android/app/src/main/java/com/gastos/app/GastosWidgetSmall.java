package com.gastos.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** Widget pequeño: lo gastado hoy y un botón grande para añadir un gasto. */
public class GastosWidgetSmall extends AppWidgetProvider {
    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) WidgetData.render(ctx, mgr, id, false);
    }
}
