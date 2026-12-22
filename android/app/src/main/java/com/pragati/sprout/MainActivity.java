package com.pragati.sprout;

import android.content.Intent;
import android.os.Bundle;
import com.getcapacitor.BridgeActivity;
import com.pragati.sprout.widget.SproutWidgetPlugin;
import com.pragati.sprout.widget.SproutWidgets;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(SproutWidgetPlugin.class);
        super.onCreate(savedInstanceState);
        takeWidgetOpen(getIntent());
    }

    @Override
    public void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        takeWidgetOpen(intent);
    }

    // A tapped home screen widget says which screen to open; the web app reads it on resume.
    private void takeWidgetOpen(Intent intent) {
        if (intent == null) return;
        String target = intent.getStringExtra(SproutWidgets.EXTRA_OPEN);
        if (target != null) {
            SproutWidgets.addOpen(this, target);
            intent.removeExtra(SproutWidgets.EXTRA_OPEN);
        }
    }
}
