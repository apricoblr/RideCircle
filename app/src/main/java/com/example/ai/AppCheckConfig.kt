package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val META_PREFS = "rc_appcheck_meta"
private const val KEY_HAS_INJECTED_DEBUG_TOKEN = "has_injected_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugStorePrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val metaPrefs = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
        val intentDebugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim().orEmpty()

        if (BuildConfig.DEBUG && intentDebugToken.isNotEmpty()) {
            // AI Studio emulator / CI test harness supplied a registered debug token via Intent extra.
            // CRITICAL: Use synchronous commit() so the secret is persisted before DebugAppCheckProviderFactory reads it.
            debugStorePrefs.edit()
                .putString(DEBUG_SECRET_KEY, intentDebugToken)
                .commit()
            metaPrefs.edit()
                .putBoolean(KEY_HAS_INJECTED_DEBUG_TOKEN, true)
                .commit()
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "App Check debug secret injected and DebugAppCheckProviderFactory installed.")
            return
        }

        val hasInjectedToken = BuildConfig.DEBUG &&
            metaPrefs.getBoolean(KEY_HAS_INJECTED_DEBUG_TOKEN, false) &&
            !debugStorePrefs.getString(DEBUG_SECRET_KEY, null).isNullOrBlank()

        if (hasInjectedToken) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "Reusing previously injected App Check debug token.")
            return
        }

        // Physical devices running either release or sideloaded debug APKs do not receive
        // a harness-injected debug token. Clear any unregistered auto-generated debug secret
        // and attest via the provisioned reCAPTCHA Enterprise Android site key instead.
        val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
        val siteKey = if (resId != 0) context.getString(resId).trim() else ""
        if (siteKey.isNotEmpty()) {
            if (debugStorePrefs.contains(DEBUG_SECRET_KEY)) {
                debugStorePrefs.edit().remove(DEBUG_SECRET_KEY).commit()
            }
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
            )
            Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
        } else if (BuildConfig.DEBUG) {
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.w(TAG, "recaptcha_site_key unavailable; fell back to DebugAppCheckProviderFactory.")
        } else {
            Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
