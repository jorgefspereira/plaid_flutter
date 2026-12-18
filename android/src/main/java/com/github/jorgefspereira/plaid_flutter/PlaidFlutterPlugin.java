package com.github.jorgefspereira.plaid_flutter;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.embedding.engine.plugins.activity.ActivityAware;
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding;
import io.flutter.plugin.common.EventChannel;
import io.flutter.plugin.common.EventChannel.EventSink;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;
import io.flutter.plugin.common.MethodChannel.MethodCallHandler;
import io.flutter.plugin.common.MethodChannel.Result;
import io.flutter.plugin.common.PluginRegistry.ActivityResultListener;

import com.plaid.link.OnLoadCallback;
import com.plaid.link.Plaid;
import com.plaid.link.PlaidLayerSession;
import com.plaid.link.PlaidLinkSession;
import com.plaid.link.PlaidSession;
import com.plaid.link.SubmissionData;
import com.plaid.link.configuration.LayerTokenConfiguration;
import com.plaid.link.configuration.LinkTokenConfiguration;
import com.plaid.link.event.LinkEvent;
import com.plaid.link.event.LinkEventMetadata;
import com.plaid.link.event.LinkEventName;
import com.plaid.link.result.LinkAccount;
import com.plaid.link.result.LinkError;
import com.plaid.link.result.LinkExit;
import com.plaid.link.result.LinkExitMetadata;
import com.plaid.link.result.LinkInstitution;
import com.plaid.link.result.LinkResult;
import com.plaid.link.result.LinkSuccess;
import com.plaid.link.result.LinkSuccessMetadata;

/** PlaidFlutterPlugin */
public class PlaidFlutterPlugin implements FlutterPlugin, MethodCallHandler, EventChannel.StreamHandler, ActivityAware, ActivityResultListener {

  private static final String METHOD_CHANNEL_NAME = "plugins.flutter.io/plaid_flutter";
  private static final String EVENT_CHANNEL_NAME = "plugins.flutter.io/plaid_flutter/events";
  private static final String EMBEDDED_VIEW_TYPE = "plaid/embedded-view";

  /// LinkTokenConfiguration
  private static final String TOKEN = "token";
  private static final String SESSION_TYPE = "sessionType";

  /// SubmissionData
  private static final String PHONE_NUMBER = "phoneNumber";
  private static final String DATE_OF_BIRTH = "dateOfBirth";
  private static final String PARAMS = "params";

  /// Events
  private static final String EVENT_ON_SUCCESS = "success";
  private static final String EVENT_ON_EXIT = "exit";
  private static final String EVENT_ON_EVENT = "event";
  private static final String EVENT_ON_LOAD = "onload";
  private static final String KEY_ERROR = "error";
  private static final String KEY_METADATA = "metadata";
  private static final String KEY_PUBLIC_TOKEN = "publicToken";
  private static final String KEY_NAME = "name";
  private static final String KEY_TYPE = "type";

  /// The native Link session created for a link token.
  private enum SessionType {
    STANDARD("standard"),
    LAYER("layer"),
    HEADLESS("headless");

    final String value;

    SessionType(String value) {
      this.value = value;
    }

    @Nullable
    static SessionType fromValue(String value) {
      for (SessionType type : values()) {
        if (type.value.equals(value)) {
          return type;
        }
      }
      return null;
    }
  }

  /// The Plaid event listener is global, so only the plugin instance that registered it may clear it.
  private static PlaidFlutterPlugin linkEventListenerOwner;

  private final Handler mainHandler = new Handler(Looper.getMainLooper());

  private ActivityPluginBinding binding;
  private Context context;
  private MethodChannel methodChannel;
  private EventChannel eventChannel;
  private EventSink eventSink;

  private PlaidSession session;
  private SessionType sessionType;
  private Throwable sessionCreationError;
  private boolean sessionIsReady;
  private boolean sessionIsOpen;
  private Result pendingCreateResult;
  private int sessionGeneration;

  /// FlutterPlugin

  @Override
  public void onAttachedToEngine(@NonNull FlutterPluginBinding binding) {
    this.context = binding.getApplicationContext();
    this.methodChannel = new MethodChannel(binding.getBinaryMessenger(), METHOD_CHANNEL_NAME);
    this.methodChannel.setMethodCallHandler(this);
    this.eventChannel = new EventChannel(binding.getBinaryMessenger(), EVENT_CHANNEL_NAME);
    this.eventChannel.setStreamHandler(this);

    // Register the embedded view factory
    binding.getPlatformViewRegistry().registerViewFactory(EMBEDDED_VIEW_TYPE, new PLKEmbeddedView(this));
  }

  @Override
  public void onDetachedFromEngine(@NonNull FlutterPluginBinding binding) {
    resetSession();

    if (linkEventListenerOwner == this) {
      Plaid.clearLinkEventListener();
      linkEventListenerOwner = null;
    }

    this.context = null;
    this.methodChannel.setMethodCallHandler(null);
    this.methodChannel = null;
    this.eventChannel.setStreamHandler(null);
    this.eventChannel = null;
  }

  /// MethodCallHandler

  @Override
  public void onMethodCall(MethodCall call, @NonNull Result result) {
      switch (call.method) {
          case "create":
              this.create(call.arguments(), result);
              break;
          case "open":
              this.open(result);
              break;
          case "close":
              this.close(result);
              break;
          case "submit":
              this.submit(call.arguments(), result);
              break;
          default:
              result.notImplemented();
              break;
      }
  }

  /// ActivityAware

  @Override
  public void onAttachedToActivity(@NonNull ActivityPluginBinding binding) {
    this.binding = binding;
    this.binding.addActivityResultListener(this);
  }

  @Override
  public void onDetachedFromActivity() {
    this.binding.removeActivityResultListener(this);
    this.binding = null;
  }

  @Override
  public void onReattachedToActivityForConfigChanges(@NonNull ActivityPluginBinding binding) {
    onAttachedToActivity(binding);
  }

  @Override
  public void onDetachedFromActivityForConfigChanges() {
    onDetachedFromActivity();
  }

  /// ActivityResultListener

  @Override
  public boolean onActivityResult(int requestCode, int resultCode, Intent intent) {
    if (requestCode != Plaid.LINK_REQUEST_CODE) {
      return false;
    }

    LinkResult result = Plaid.parseResult(requestCode, resultCode, intent);

    if (result instanceof LinkSuccess) {
      sendEvent(mapFromSuccess((LinkSuccess) result));
    } else if (result instanceof LinkExit) {
      sendEvent(mapFromExit((LinkExit) result));
    } else {
      return false;
    }

    // Sessions are single-use. Results of an Embedded Link continuation do not
    // belong to the session created with PlaidLink.create().
    if (sessionIsOpen) {
      clearSession();
    }

    return true;
  }

  /// EventChannel.StreamHandler

  @Override
  public void onListen(Object arguments, EventChannel.EventSink events) {
    eventSink = events;
  }

  @Override
  public void onCancel(Object arguments) {
    eventSink = null;
  }

  public void sendEvent(Object argument) {
    runOnMain(() -> {
      if (eventSink != null) {
        eventSink.success(argument);
      }
    });
  }

  public Activity getActivity() {
    return binding != null ? binding.getActivity() : null;
  }

  /// Exposed methods

  private void create(Map<String, Object> arguments, Result reply) {
    Object tokenValue = arguments != null ? arguments.get(TOKEN) : null;

    if (!(tokenValue instanceof String) || ((String) tokenValue).isEmpty()) {
      reply.error("INVALID_TOKEN", "A non-empty link token is required.", null);
      return;
    }

    String token = (String) tokenValue;
    Object sessionTypeValue = arguments.get(SESSION_TYPE);
    String rawSessionType = sessionTypeValue instanceof String ? (String) sessionTypeValue : SessionType.STANDARD.value;
    SessionType requestedSessionType = SessionType.fromValue(rawSessionType);

    if (requestedSessionType == null) {
      reply.error("INVALID_SESSION_TYPE", "Unsupported Plaid Link session type: " + rawSessionType + ".", null);
      return;
    }

    Context sessionContext = getActivity() != null ? getActivity() : context;

    if (sessionContext == null) {
      reply.error("PLAID_NO_ACTIVITY", "Could not find an activity to create the Plaid Link session.", null);
      return;
    }

    sessionGeneration++;
    final int generation = sessionGeneration;
    resetSession();
    sessionType = requestedSessionType;
    pendingCreateResult = reply;
    registerLinkEventListener();

    // Posted so that a synchronous callback still runs after the session is stored.
    OnLoadCallback onLoad = () -> mainHandler.post(() -> sessionDidBecomeReady(generation));

    try {
      switch (requestedSessionType) {
        case STANDARD:
          session = Plaid.createPlaidLinkSession(sessionContext, linkTokenConfiguration(token, onLoad));
          break;
        case HEADLESS:
          session = Plaid.createPlaidHeadlessSession(sessionContext, linkTokenConfiguration(token, onLoad));
          break;
        case LAYER:
          LayerTokenConfiguration configuration = new LayerTokenConfiguration.Builder()
              .token(token)
              .build();
          session = Plaid.createPlaidLayerSession(sessionContext, configuration);
          // Layer can accept Extended Autofill submissions before it becomes
          // ready to present, so return the session to Dart immediately. The
          // LAYER_READY event separately controls whether open() is allowed.
          finishCreate();
          break;
      }
    } catch (Throwable error) {
      sessionCreationError = error;
      session = null;
      sessionType = null;
      finishCreate("SESSION_CREATE_ERROR", errorMessage(error));
    }
  }

  private void open(Result reply) {
    if (session == null) {
      String code = sessionCreationError != null ? "SESSION_CREATE_ERROR" : "-1";
      String message = sessionCreationError != null ? errorMessage(sessionCreationError) : "PlaidLink.create() was not called.";
      sendEvent(creationFailureEvent(code, message));
      reply.error(code, message, null);
      return;
    }

    if (!sessionIsReady) {
      reply.error("SESSION_NOT_READY", "The Plaid Link session is still loading. Await PlaidLink.create() before opening it.", null);
      return;
    }

    Activity activity = getActivity();

    if (activity == null) {
      reply.error("PLAID_NO_ACTIVITY", "Could not find a foreground activity for Plaid Link.", null);
      return;
    }

    try {
      session.open(activity);
      sessionIsOpen = true;
      reply.success(null);
    } catch (Throwable error) {
      reply.error("PLAID_OPEN_ERROR", errorMessage(error), null);
    }
  }

  private void close(Result reply) {
    Activity activity = getActivity();

    if (activity != null) {
      Intent intent = new Intent(context.getApplicationContext(), activity.getClass());
      intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
      activity.startActivity(intent);
    }

    reply.success(null);
  }

  private void submit(Map<String, Object> arguments, Result reply) {
    if (!(session instanceof PlaidLayerSession)) {
      reply.error("PLAID_NO_LAYER_SESSION", "Create a Layer session before submitting Layer data.", null);
      return;
    }

    Map<String, Object> data = arguments != null ? arguments : new HashMap<>();
    Object phoneNumber = data.get(PHONE_NUMBER);
    Object dateOfBirth = data.get(DATE_OF_BIRTH);

    SubmissionData submissionData = new SubmissionData(
        phoneNumber instanceof String ? (String) phoneNumber : null,
        dateOfBirth instanceof String ? (String) dateOfBirth : null,
        getStringMap(data.get(PARAMS))
    );

    ((PlaidLayerSession) session).submit(submissionData);
    reply.success(null);
  }

  /// Embedded Link

  void openEmbeddedContinuation(PlaidLinkSession continuation) {
    runOnMain(() -> {
      Activity activity = getActivity();

      if (activity == null) {
        sendEvent(creationFailureEvent("PLAID_NO_ACTIVITY", "Could not find a foreground activity for Plaid Link."));
        return;
      }

      continuation.open(activity);
    });
  }

  /// Session lifecycle

  void registerLinkEventListener() {
    linkEventListenerOwner = this;
    Plaid.setLinkEventListener(event -> runOnMain(() -> handleEvent(event)));
  }

  private void handleEvent(LinkEvent event) {
    sendEvent(mapFromEvent(event));

    if (sessionType == SessionType.LAYER && event.getEventName() instanceof LinkEventName.LAYER_READY) {
      sessionDidBecomeReady(sessionGeneration);
    }
  }

  private void sessionDidBecomeReady(int generation) {
    if (generation != sessionGeneration || session == null || sessionIsReady) {
      return;
    }

    sessionIsReady = true;

    Map<String, Object> data = new HashMap<>();
    data.put(KEY_TYPE, EVENT_ON_LOAD);
    sendEvent(data);

    finishCreate();
  }

  private void finishCreate() {
    if (pendingCreateResult != null) {
      Result result = pendingCreateResult;
      pendingCreateResult = null;
      result.success(null);
    }
  }

  private void finishCreate(String code, String message) {
    if (pendingCreateResult != null) {
      Result result = pendingCreateResult;
      pendingCreateResult = null;
      result.error(code, message, null);
    }
  }

  private void resetSession() {
    finishCreate("SESSION_REPLACED", "The pending Plaid Link session was replaced by a new create call.");

    if (session != null && !sessionIsOpen) {
      try {
        session.destroy();
      } catch (Throwable ignored) {
        // The session is discarded either way.
      }
    }

    clearSession();
    sessionCreationError = null;
  }

  private void clearSession() {
    session = null;
    sessionType = null;
    sessionIsReady = false;
    sessionIsOpen = false;
  }

  /// Configuration Parsing

  private LinkTokenConfiguration linkTokenConfiguration(String token, OnLoadCallback onLoad) {
    return new LinkTokenConfiguration.Builder()
        .token(token)
        .onLoad(onLoad)
        .build();
  }

  @Nullable
  private Map<String, String> getStringMap(Object object) {
    if (!(object instanceof Map)) {
      return null;
    }

    Map<?, ?> rawMap = (Map<?, ?>) object;
    Map<String, String> result = new HashMap<>();

    for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
      Object key = entry.getKey();
      Object value = entry.getValue();

      if (key instanceof String && value instanceof String) {
        result.put((String) key, (String) value);
      }
    }

    return result;
  }

  /// Metadata Parsing

  Map<String, Object> mapFromSuccess(LinkSuccess success) {
    Map<String, Object> data = new HashMap<>();
    data.put(KEY_TYPE, EVENT_ON_SUCCESS);
    data.put(KEY_PUBLIC_TOKEN, success.getPublicToken());
    data.put(KEY_METADATA, mapFromSuccessMetadata(success.getMetadata()));
    return data;
  }

  Map<String, Object> mapFromExit(LinkExit exit) {
    Map<String, Object> data = new HashMap<>();
    data.put(KEY_TYPE, EVENT_ON_EXIT);
    data.put(KEY_METADATA, mapFromExitMetadata(exit.getMetadata()));

    LinkError error = exit.getError();

    if (error != null) {
      data.put(KEY_ERROR, mapFromError(error));
    }

    return data;
  }

  private Map<String, Object> mapFromEvent(LinkEvent event) {
    Map<String, Object> data = new HashMap<>();
    data.put(KEY_TYPE, EVENT_ON_EVENT);
    data.put(KEY_NAME, event.getEventName().getJson());
    data.put(KEY_METADATA, mapFromEventMetadata(event.getMetadata()));
    return data;
  }

  private Map<String, String> mapFromError(LinkError error) {
    Map<String, String> result = new HashMap<>();

    result.put("errorType", error.getErrorCode().getErrorType().getJson());
    result.put("errorCode", error.getErrorCode().getJson());
    result.put("errorMessage", error.getErrorMessage());
    result.put("errorDisplayMessage", error.getDisplayMessage());
    result.put("errorJson", error.getErrorJson());

    return result;
  }

  private Map<String, String> mapFromEventMetadata(LinkEventMetadata data) {
    Map<String, String> result = new HashMap<>();

    result.put("errorType", data.getErrorType());
    result.put("errorCode", data.getErrorCode());
    result.put("errorMessage", data.getErrorMessage());
    result.put("exitStatus", data.getExitStatus());
    result.put("institutionId", data.getInstitutionId());
    result.put("institutionName", data.getInstitutionName());
    result.put("institutionSearchQuery", data.getInstitutionSearchQuery());
    result.put("linkSessionId", nonNull(data.getLinkSessionId()));
    result.put("mfaType", data.getMfaType());
    result.put("requestId", data.getRequestId());
    result.put("issueId", data.getIssueId());
    result.put("issueDescription", data.getIssueDescription());
    result.put("issueDetectedAt", data.getIssueDetectedAt());
    result.put("timestamp", nonNull(data.getTimestamp()));
    result.put("viewName", data.getViewName() == null ? "" : data.getViewName().getJsonValue());
    result.put("metadataJson", data.getMetadataJson());
    result.put("accountNumberMask", data.getAccountNumberMask());
    result.put("isUpdateMode", data.isUpdateMode());
    result.put("matchReason", data.getMatchReason());
    result.put("routingNumber", data.getRoutingNumber());
    result.put("selection", data.getSelection());

    return result;
  }

  private Map<String, Object> mapFromSuccessMetadata(LinkSuccessMetadata data) {
    Map<String, Object> result = new HashMap<>();

    result.put("institution", mapFromInstitution(data.getInstitution()));
    result.put("linkSessionId", data.getLinkSessionId());
    result.put("metadataJson", data.getMetadataJson());

    ArrayList<Object> accounts = new ArrayList<>();

    for (LinkAccount a: data.getAccounts()) {
      Map<String, String> aux = new HashMap<>();
      aux.put("id", a.getId());
      aux.put("mask", a.getMask());
      aux.put("name", nonNull(a.getName()));
      aux.put("type", a.getSubtype().getAccountType().getJson());
      aux.put("subtype", a.getSubtype().getJson());

      if (a.getVerificationStatus() != null) {
        aux.put("verificationStatus", a.getVerificationStatus().getJson());
      }

      accounts.add(aux);
    }

    result.put("accounts", accounts);

    return result;
  }

  private Map<String, Object> mapFromExitMetadata(LinkExitMetadata data) {
    Map<String, Object> result = new HashMap<>();

    result.put("institution", mapFromInstitution(data.getInstitution()));
    result.put("requestId", data.getRequestId());
    result.put("linkSessionId", data.getLinkSessionId());
    result.put("status", data.getStatus() == null ? "" : data.getStatus().getJsonValue());
    result.put("metadataJson", data.getMetadataJson());

    return result;
  }

  private Map<String, String> mapFromInstitution(@Nullable LinkInstitution institution) {
    Map<String, String> result = new HashMap<>();
    result.put("name", institution == null ? "" : institution.getName());
    result.put("id", institution == null ? "" : institution.getId());
    return result;
  }

  Map<String, Object> creationFailureEvent(String code, String message) {
    Map<String, String> error = new HashMap<>();
    error.put("errorDisplayMessage", message);
    error.put("errorCode", code);
    error.put("errorType", "Creation error");
    error.put("errorMessage", message);

    Map<String, Object> metadata = new HashMap<>();
    metadata.put("status", "");
    metadata.put("institution", mapFromInstitution(null));
    metadata.put("requestId", "");
    metadata.put("linkSessionId", "");
    metadata.put("metadataJson", "");

    Map<String, Object> data = new HashMap<>();
    data.put(KEY_TYPE, EVENT_ON_EXIT);
    data.put(KEY_ERROR, error);
    data.put(KEY_METADATA, metadata);
    return data;
  }

  /// Helpers

  static String errorMessage(Throwable error) {
    return error.getMessage() != null ? error.getMessage() : error.toString();
  }

  private static String nonNull(@Nullable String value) {
    return value != null ? value : "";
  }

  private void runOnMain(Runnable runnable) {
    if (Looper.myLooper() == Looper.getMainLooper()) {
      runnable.run();
    } else {
      mainHandler.post(runnable);
    }
  }
}
