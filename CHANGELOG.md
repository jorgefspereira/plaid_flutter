## 6.0.1

* Updated Plaid Link iOS to 7.3.1.
* Updated Plaid Link Android to 6.3.1.
* Reimplemented the Android plugin against the session-based Link SDK 6 API. `LinkSessionType` now selects the matching standard, Layer, or headless session on Android too, and `PlaidLink.create` completes on `onLoad` (or immediately for Layer), as on iOS.
* Android `PlaidLink.open` now fails with `SESSION_NOT_READY` until the session has loaded, and `PlaidLink.submit` fails with `PLAID_NO_LAYER_SESSION` without an active Layer session, matching iOS.
* Android Embedded Link uses `createPlaidEmbeddedLinkView`; the Link session it hands off to reports through `onSuccess`/`onExit`, and the embedded view now emits `onLoad`.
* Android now reports `errorType` and `errorJson` on exit errors and `issueId`, `issueDescription`, and `issueDetectedAt` on events.
* BREAKING CHANGE: Android now requires minSdk 25, compileSdk 36, Android Gradle Plugin 8.9.1, and Kotlin Gradle Plugin 2.2.20.
* Deprecated `LinkTokenConfiguration.noLoadingState`, which no longer has any effect on either platform. Use `LinkSessionType.headless`.

## 6.0.0-beta.1

* Updated Plaid Link iOS to 7.0.3.
* Updated Plaid Link Android to 5.5.3.
* Reimplemented the iOS plugin in Swift against the Swift-native `LinkKit` API; `LinkKitObjC` is no longer imported.
* BREAKING CHANGE: iOS now uses Swift Package Manager exclusively. Removed the CocoaPods specification and raised the minimums to Flutter 3.44.0, Xcode 16.1, Swift 5.10, and iOS 15.
* Added `LinkSessionType` so standard, Layer, and headless LinkKit 7 sessions use their dedicated native creation APIs.
* Layer creation now returns the active session before readiness so Extended Autofill data can be submitted after `LAYER_NOT_AVAILABLE`; presentation remains gated on `LAYER_READY`.
* Added LinkKit 7 issue metadata (`issueId`, `issueDescription`, and `issueDetectedAt`) to `LinkEventMetadata`.
* Added LinkKit 7 raw exit error metadata as `LinkError.errorJson`.
* Migrated Embedded Link to `EmbeddedLinkTokenConfiguration` and FinanceKit sync to `PlaidFinanceKit.SyncBehavior`; added the public `PlaidLink.syncFinanceKit` facade.
* BREAKING CHANGE: Removed `PlaidLink.resumeAfterTermination`, which LinkKit 7 no longer supports.
* `noLoadingState` is now Android-only; `showGradientBackground` is supported for standard Link sessions on iOS.
* iOS now reports LinkKit 7's corrected `continue_to_third_party` exit status spelling, and FinanceKit failures use symbolic LinkKit 7 error codes instead of legacy numeric `NSError` codes.

## 5.2.1

* Updated Android SDK to 5.5.3

## 5.2.0

* Migration to Swift Package Management
* Updated iOS SDK to 6.4.7
* Updated Android SDK to 5.5.2
* Added optional params support for submit on iOS and Android

## 5.1.1

* Fix web/wasm JS interop type conversion for callbacks

## 5.1.0

* Added Plaid Embedded View support for iOS and Android
* Updated iOS SDK to 6.4.3
* Updated Android SDK to 5.5.0

## 5.0.5

* Fixed crash on android in release mode: java.lang.ClassCastException: java.lang.Class cannot be cast to java.lang.reflect.ParameterizedType

## 5.0.4

* Fixed issue with SubmissionData not having date of birth.
* Fixed issue with Identity Verification flow not working on iOS. 
* Fixed issue with onLoad callback not being reliable on Identity Verification flow. Created an onLoad stream event to signal the app when LinkTokenConfiguration is ready.

## 5.0.3

* Fixed issue with syncFinanceKit (iOS)
* Added events: AUTO_SUBMIT_PHONE, IDENTITY_MATCH_PASSED, IDENTITY_MATCH_FAILED, ISSUE_FOLLOWED, SELECT_ACCOUNT, LAYER_AUTO_FILL_NOT_AVAILABLE

## 5.0.2

* Updated iOS SDK to 6.4.0
* Updated Android SDK to 5.3.1

## 5.0.1

* Add Version Tracking

## 5.0.0

* Updated iOS SDK to 6.1.0
* Updated Android SDK to 5.0.0
* Added support for FinanceKit (iOS Only)
* Implemented the new onLoad callback so that the created method only returns when it is actually ready. (iOS)
* Added showGradientBackground to LinkTokenConfiguration for customizing background appearance (iOS)

## 4.2.0

* Migrate to js interop (@AlexVegner)
* Fix: Prevent handler deallocation on multi-item Link handoff (@dtroupe-plaid)
* Added missing events and view names

## 4.1.1

* Fixed issue with Plaid not opening in an add-to-app hybrid model 
* Updated iOS SDK to 5.6.1
* Updated Android SDK to 4.6.1

## 4.1.0-rc

* Added submit for the new layer product.
* Adding new two-step loading paradigm where Link is first created and then opened. Should improve loading times.
* Updated Android SDK to 4.6.0

## 4.0.7-rc

* Downgraded dart sdk version

## 4.0.6-rc

* Updated Android SDK to 4.5.1
* Updated iOS SDK to 5.6.0
* Removed imperative apply of Flutter's Gradle plugins

## 4.0.5-rc

* Fixing issue with handoff event not triggering
* Updated Android SDK to 4.3.1
* Updated iOS SDK to 5.4.2
* Added PROFILE_ELIGIBILITY_CHECK_READY, PROFILE_ELIGIBILITY_CHECK_ERROR and SUBMIT_OTP events.
  
## 4.0.4-rc

* Added mocktail testing. Thank you @MauriMiguez
* Updated Android SDK to 4.2.1
* Updated iOS SDK to 5.3.3
* Added equality operator to LinkTokenConfiguration

## 4.0.3-rc

* Fixing issue with env on plaid js. Thank you @almovsesanso 

## 4.0.2-rc

* Updated README iOS requirments

## 4.0.1-rc.1

* Updated Android SDK to 4.1.1
* Updated iOS SDK to 5.2.0
* Added export for PlaidPlatformInterface
* BREAKING CHANGE: iOS deployment target 14.0

## 4.0.0-rc.1

* Updated Android SDK to 4.0.0
* Updated iOS SDK to 5.0.0
* Added support for selection, routingNumber, matchReason, accountNumberMask, isUpdateMode to LinkEventMetadata
* BREAKING CHANGE: Removed LegacyLinkConfiguration


## 3.1.4

* Fix compatible with Gradle 8
* Fixed Plaid.open() never returning

## 3.1.3

* Updated Android SDK to 3.14.1
* Updated iOS SDK to 4.7.0
* Added missing exit status, event names and view names.

## 3.1.2

* Flutter 3.10 support
* Dart 3 support
* Fixed jsToMap to handle null on web. Thank you @rs-follow
* Fixed Screening View Name
* Updated iOS SDK to 4.4.0
* Updated Android SDK to 3.13.2

## 3.1.1

* Fixed typo on LinkEventMetadata
* Updated Android SDK to 3.11.0
* Updated iOS SDK to 4.2.0  

## 3.1.0

* Fixed optional parameters on events metadata
* Updated iOS SDK to 4.1.0  

## 3.0.1

* Changed LinkAccount parameters 'mask' and 'verificationStatus' to optional

## 3.0.0

* Added receivedRedirectUri property to Web
* Added a new EventChannel to broadcast events from native platform
* Changed jcenter to mavenCentral
* Updated Android SDK to 3.10.1
* Updated iOS SDK to 4.0.1

## 2.2.2

* Fixed enumerations not handled
* Updated Android SDK to 3.10.0
* Updated iOS SDK to 2.5.1

## 2.2.1

* Added close method implementation
* Updated Android SDK to 3.7.1
* Update Gradle
* Updated iOS SDK to 2.4.0

## 2.2.0

* BREAKING CHANGE: All PlaidLink methods are now static (check example provided)
* BREAKING CHANGE: Renamed callbacks to handlers (e.g. SuccessCallback -> LinkSuccessHandler)
* Added noLoadingState property to LinkTokenConfiguration.
* Updated iOS SDK to version 2.3.1
* Updated Android SDK to version 3.6.2

## 2.1.4

* Updated iOS SDK to version 2.2.0
* Updated Android SDK to version 3.5.1

## 2.1.3

* Updated iOS SDK to version 2.1.3
* Using LinkKit openWithPresentationHandler.
* Check for a token input with the public- prefix.
* Updated Android SDK to version 3.4.0

## 2.1.2

* Exposing continueWithRedirectUri function.

## 2.1.1

* Fixes MissingPluginException issue #42
* Fixes metada conversion on Plaid Web version

## 2.1.0+1

* Small edit to README file

## 2.1.0

* Updated iOS SDK to version 2.1.0
* Fix: elements not iterable on web. Thank you @cwesterhold
* Migration to null safety. New minimum dart sdk version: 2.12
* BREAKING CHANGE: Renamed LinkConfiguration to LinkTokenConfiguration

## 2.0.2+1

* Added analysis_options.yaml to exclude generated files

## 2.0.2

* Updated iOS SDK to version 2.0.11
* Updated Android SDK to version 3.2.4

## 2.0.1

* Updated iOS SDK to version 2.0.10

## 2.0.0

* iOS: migration 1.x SDK to the 2.0.9 SDK.
* Android: migration 2.x SDK to the 3.2.2 SDK.
* Supporting the new Android plugins APIs
* Initial Web support

## 1.1.6

* Added support for payment initiation product type. Thank you @teerryn
* Updated LinkKit to 1.1.38: Fix issue with null account_id in returned metadata

## 1.1.5

* Bug fix: verification status always null on android.

## 1.1.4

* Added verification_status to onSuccess callback.
* Support for legacy update mode (which uses a token). Thank you @jaredanderton.

## 1.1.3

* Updated Plaid iOS SDK to version 1.1.36
* Updated Plaid Android SDK to version 2.2.0

## 1.1.2

* Added a close method to allow Link re-initialization.

## 1.1.1

* Institution metadata (name, id) is now parsed correctly on Android.

## 1.1.0

* Breaking change: added the prefix 'Link' to the metadata objects.
* Fixed exit event not being triggered in some occasions.
* Locked Plaid iOS SDK version to avoid conflits when integrating the plugin.
* Fixed issue with institution not being correctly parsed on the events metadata.

## 1.0.0

* Added support for the new link_token flow.
* Updated Plaid Android SDK to version 2.1.0

## 0.3.0

* Added update mode, payment initation mode, institution pre-selection and oauth code mode.

## 0.2.7

* Updated Plaid Android SDK to version 2.0.0

## 0.2.6

* Added important Android release configurations to README
* Updated example app with the new android release configurations

## 0.2.5

* Updated Plaid Android SDK to version 1.4.1
* Added support for account subtype filtering on Android.
* Added for additional products (Thank you @mrienstra)
* Added configuration support for: countryCodes, linkCustomizationName, language and userPhoneNumber.

## 0.2.4

* Breaking change: Added userLegalName and userEmailAddress to the open method.

## 0.2.3

* Added support to enable all Auth features (https://plaid.com/docs/#enabling-all-auth-features)
* Updated Plaid Android SDK to version 1.3.0

## 0.2.2

* Added iOS support for account subtype filtering
* Updated Plaid Android SDK to version 1.2.1

## 0.2.1

* Small bug fix LinkConfiguration

## 0.2.0

* Upgrade Plaid Android SDK to version 1.0.0

## 0.1.2

* pubspec.yaml plugin platform changes

## 0.1.1

* Minor changes to documentation

## 0.1.0

* Support for Android
* Support for oAuthRedirectUri property

## 0.0.1

* Initial release
* Support for iOS
