package com.point1studio.appsflyer

import android.app.Activity
import android.util.Log
import com.appsflyer.AFAdRevenueData
import com.appsflyer.AppsFlyerConversionListener
import com.appsflyer.AppsFlyerLib
import com.appsflyer.MediationNetwork
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot
import org.json.JSONObject

/**
 * AppsFlyer Godot 4 Plugin — provides mobile attribution, event tracking,
 * and ad revenue measurement for Android.
 *
 * GDScript usage:
 *   var af = Engine.get_singleton("AppsFlyerAndroid")
 *   af.initialize("your_dev_key", false)
 *   af.log_event("af_purchase", JSON.stringify({"af_revenue": 4.99}))
 *   af.set_customer_user_id("player_123")
 */
class AppsFlyerPlugin(godot: Godot) : GodotPlugin(godot) {

    companion object {
        private const val TAG = "AppsFlyerGodot"
    }

    private var activity: Activity? = null
    private var isInitialized = false

    override fun getPluginName(): String = "AppsFlyerAndroid"

    override fun getPluginSignals(): Set<SignalInfo> = setOf(
        SignalInfo("conversion_data_received", String::class.java),
        SignalInfo("deep_link_received", String::class.java),
        // Boolean::class.javaObjectType is required (not Boolean::class.java)
        // because Godot 4 signal type check rejects Kotlin's primitive boolean.
        SignalInfo("init_complete", Boolean::class.javaObjectType),
    )

    override fun onMainCreate(activity: Activity?): android.view.View? {
        this.activity = activity
        Log.i(TAG, "AppsFlyer plugin created (waiting for initialize() call)")
        return null
    }

    // =========================================================================
    // Initialization
    // =========================================================================

    /**
     * Initialize the AppsFlyer SDK.
     * @param devKey  AppsFlyer dev key from the dashboard
     * @param isDebug Enable debug logging
     */
    @UsedByGodot
    fun initialize(devKey: String, isDebug: Boolean) {
        if (isInitialized) {
            Log.w(TAG, "Already initialized, ignoring duplicate call")
            return
        }
        val ctx = activity?.applicationContext ?: run {
            Log.e(TAG, "Cannot initialize — activity is null")
            emitSignal("init_complete", false)
            return
        }

        AppsFlyerLib.getInstance().setDebugLog(isDebug)

        val conversionListener = object : AppsFlyerConversionListener {
            override fun onConversionDataSuccess(conversionData: MutableMap<String, Any>?) {
                val json = conversionData?.let { mapToJson(it) } ?: "{}"
                Log.d(TAG, "Conversion data: $json")
                emitSignal("conversion_data_received", json)
            }

            override fun onConversionDataFail(errorMessage: String?) {
                Log.w(TAG, "Conversion data fail: $errorMessage")
                emitSignal("conversion_data_received", "{}")
            }

            override fun onAppOpenAttribution(attributionData: MutableMap<String, String>?) {
                val json = attributionData?.let { mapToJson(it) } ?: "{}"
                Log.d(TAG, "App open attribution: $json")
                // Could emit as deep_link_received if needed
            }

            override fun onAttributionFailure(errorMessage: String?) {
                Log.w(TAG, "Attribution failure: $errorMessage")
            }
        }

        AppsFlyerLib.getInstance().init(devKey, conversionListener, ctx)
        AppsFlyerLib.getInstance().start(ctx)

        isInitialized = true
        Log.i(TAG, "AppsFlyer SDK initialized (devKey=${devKey.take(4)}..., debug=$isDebug)")
        emitSignal("init_complete", true)
    }

    // =========================================================================
    // Event Tracking
    // =========================================================================

    /** Log a custom event with JSON string parameters. */
    @UsedByGodot
    fun log_event(eventName: String, jsonParams: String) {
        val ctx = activity?.applicationContext ?: return
        val params = jsonToMap(jsonParams)
        AppsFlyerLib.getInstance().logEvent(ctx, eventName, params)
    }

    /** Set a customer user ID for cross-platform attribution. */
    @UsedByGodot
    fun set_customer_user_id(userId: String) {
        AppsFlyerLib.getInstance().setCustomerUserId(userId)
    }

    /** Set additional custom data (JSON string). */
    @UsedByGodot
    fun set_additional_data(jsonParams: String) {
        val params = jsonToMap(jsonParams)
        AppsFlyerLib.getInstance().setAdditionalData(params)
    }

    /** Get the AppsFlyer unique device ID. */
    @UsedByGodot
    fun get_apps_flyer_id(): String {
        val ctx = activity?.applicationContext ?: return ""
        return AppsFlyerLib.getInstance().getAppsFlyerUID(ctx) ?: ""
    }

    // =========================================================================
    // Ad Revenue
    // =========================================================================

    /**
     * Log ad revenue for monetization tracking.
     *
     * @param monetizationNetwork  e.g. "admob", "ironsource"
     * @param mediationNetwork     e.g. "google_admob", "ironsource", or "ironsource_cr"
     * @param currencyCode         ISO 4217 currency code, e.g. "USD"
     * @param revenue              Revenue amount
     * @param jsonAdditionalParams Additional parameters as JSON string
     */
    @UsedByGodot
    fun log_ad_revenue(
        monetizationNetwork: String,
        mediationNetwork: String,
        currencyCode: String,
        revenue: Double,
        jsonAdditionalParams: String,
    ) {
        // Case-insensitive enum lookup: "google_admob", "GOOGLE_ADMOB" all work
        val mediation = try {
            MediationNetwork.valueOf(mediationNetwork.uppercase())
        } catch (e: IllegalArgumentException) {
            Log.w(TAG, "Unknown mediation network: $mediationNetwork, defaulting to GOOGLE_ADMOB")
            MediationNetwork.GOOGLE_ADMOB
        }

        val adRevenueData = AFAdRevenueData(
            monetizationNetwork,
            mediation,
            currencyCode,
            revenue,
        )

        val additionalParams = jsonToMap(jsonAdditionalParams)
        AppsFlyerLib.getInstance().logAdRevenue(adRevenueData, additionalParams)
        Log.d(TAG, "Ad revenue logged: network=$monetizationNetwork, mediation=$mediation, revenue=$revenue $currencyCode")
    }

    // =========================================================================
    // SDK Control
    // =========================================================================

    /** Stop or resume SDK activity. */
    @UsedByGodot
    fun set_sdk_stopped(stopped: Boolean) {
        val ctx = activity?.applicationContext ?: return
        AppsFlyerLib.getInstance().stop(stopped, ctx)
    }

    /** Set the currency code for purchase events. */
    @UsedByGodot
    fun set_currency_code(code: String) {
        AppsFlyerLib.getInstance().setCurrencyCode(code)
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /** Convert a JSON string to a Map<String, Any>. */
    private fun jsonToMap(json: String): Map<String, Any> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return try {
            val jsonObj = JSONObject(json)
            val map = mutableMapOf<String, Any>()
            for (key in jsonObj.keys()) {
                val value = jsonObj.get(key)
                when (value) {
                    is Int -> map[key] = value
                    is Long -> map[key] = value
                    is Double -> map[key] = value
                    is Float -> map[key] = value.toDouble()
                    is Boolean -> map[key] = value
                    is String -> map[key] = value
                    else -> map[key] = value.toString()
                }
            }
            map
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse JSON params: $json")
            emptyMap()
        }
    }

    /** Convert a Map to a JSON string. */
    private fun mapToJson(map: Map<*, *>): String {
        return try {
            val json = JSONObject()
            for ((key, value) in map) {
                if (key != null) {
                    json.put(key.toString(), value ?: JSONObject.NULL)
                }
            }
            json.toString()
        } catch (e: Exception) {
            "{}"
        }
    }
}
