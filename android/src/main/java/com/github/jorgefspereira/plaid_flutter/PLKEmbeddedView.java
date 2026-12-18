package com.github.jorgefspereira.plaid_flutter;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

import io.flutter.plugin.common.StandardMessageCodec;
import io.flutter.plugin.platform.PlatformView;
import io.flutter.plugin.platform.PlatformViewFactory;

import com.plaid.link.Plaid;
import com.plaid.link.configuration.EmbeddedLinkTokenConfiguration;

// Factory class
public class PLKEmbeddedView extends PlatformViewFactory {

    private final PlaidFlutterPlugin plugin;

    public PLKEmbeddedView(@NonNull PlaidFlutterPlugin plugin) {
        super(StandardMessageCodec.INSTANCE);
        this.plugin = plugin;
    }

    @NonNull
    @Override
    public PlatformView create(Context context, int viewId, @Nullable Object args) {
        Object token = args instanceof Map ? ((Map<?, ?>) args).get("token") : null;

        return new PLKEmbeddedPlatformView(context, plugin, token instanceof String ? (String) token : null);
    }
}

// PlatformView implementation
class PLKEmbeddedPlatformView implements PlatformView {

    private final PlaidFlutterPlugin plugin;
    private FrameLayout containerView;

    PLKEmbeddedPlatformView(Context context, PlaidFlutterPlugin plugin, String token) {
        this.plugin = plugin;
        this.containerView = new FrameLayout(context);
        this.containerView.setLayoutParams(new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ));

        if (token == null || token.isEmpty()) {
            plugin.sendEvent(plugin.creationFailureEvent("INVALID_TOKEN", "A non-empty link token is required for Embedded Link."));
            return;
        }

        createEmbeddedView(context, token);
    }

    private void createEmbeddedView(Context context, String token) {
        plugin.registerLinkEventListener();

        EmbeddedLinkTokenConfiguration config = new EmbeddedLinkTokenConfiguration.Builder()
            .token(token)
            .onEmbeddedViewExit(exit -> plugin.sendEvent(plugin.mapFromExit(exit)))
            .build();

        try {
            // Selecting an institution hands off to a full Link session, whose
            // result is delivered to the plugin's activity result listener.
            View embeddedView = Plaid.createPlaidEmbeddedLinkView(context, config, plugin::openEmbeddedContinuation);

            containerView.addView(embeddedView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ));

            Map<String, Object> data = new HashMap<>();
            data.put("type", "onload");
            plugin.sendEvent(data);
        } catch (Throwable error) {
            plugin.sendEvent(plugin.creationFailureEvent("EMBEDDED_SESSION_CREATE_ERROR", PlaidFlutterPlugin.errorMessage(error)));
        }
    }

    @Override
    public View getView() {
        return containerView;
    }

    @Override
    public void dispose() {
        if (containerView != null) {
            containerView.removeAllViews();
            containerView = null;
        }
    }
}
