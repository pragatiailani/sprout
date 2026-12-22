package com.pragati.sprout.widget;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Bridge between the web app and the home screen widgets. */
@CapacitorPlugin(name = "SproutWidget")
public class SproutWidgetPlugin extends Plugin {

    /** Saves the latest widget data (a JSON string) and redraws every widget. */
    @PluginMethod
    public void update(PluginCall call) {
        String data = call.getString("data");
        if (data == null) {
            call.reject("Missing data");
            return;
        }
        SproutWidgets.saveData(getContext(), data);
        call.resolve();
    }

    /** Returns and clears what the user did on widgets while the app was closed. */
    @PluginMethod
    public void takeActions(PluginCall call) {
        JSObject result = new JSObject();
        result.put("actions", SproutWidgets.takeActions(getContext()).toString());
        call.resolve(result);
    }
}
