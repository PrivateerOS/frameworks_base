/*
 * Copyright (C) 2019 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.net.wifi;

import android.content.Context;
import android.content.res.Resources;
import android.net.wifi.WifiEnterpriseConfig.Eap;
import android.os.SystemProperties;
import android.provider.Settings;

import com.android.internal.R;

/**
 * This class provides the primary methods for managing unisoc Wi-Fi features.
 */
public class WifiFeaturesUtils {

    private static final String TAG = "WifiFeaturesUtils";

//// CMCC Features Start ////
    /**
     * UNISOC: add for cmcc wifi feature, 0 is auto switch, 1 is manual switch, 2 is always ask.
     * @hide
     */
    public static final String WIFI_MOBILE_TO_WLAN_POLICY =
            "wifi_mobile_to_wlan_policy";

    /**
     * UNISOC: Broadcast intent action indicating the ap is removed from scan_results.
     * @hide
     */
    public static final String WIFI_SCAN_RESULT_BSS_REMOVED_ACTION =
            "unisoc.net.wifi.BSS_REMOVED_ACTION";

    /**
     * UNISOC: Broadcast intent action indicating the connected ap is absent.
     * @hide
     */
    public static final String WIFI_CONNECTED_AP_ABSENT_ACTION =
            "unisoc.net.wifi.WIFI_CONNECTED_AP_ABSENT";

    /**
     * UNISOC: Broadcast intent action indicating wifi is disabling with connected state.
     * @hide
     */
    public static final String WIFI_DISABLED_WHEN_CONNECTED_ACTION =
            "unisoc.net.wifi.WIFI_DISABLED_WHEN_CONNECTED";

    /**
     * UNISOC: Broadcast intent action indicating the ap is removed from scan_results.
     * @hide
     */
    public static final String WIFI_SCAN_RESULTS_AVAILABLE_ACTION =
            "unisoc.net.wifi.SCAN_RESULTS_AVAILABLE";

    /**
     * UNISOC: intent action indicating setting alarm to connect wifi
     * @hide
     */
    public static final String ALARM_FOR_CONNECT_WIFI_ACTION =
            "unisoc.wifi.alarm.CONNECT_WIFI";

    /**
     * UNISOC: intent action indicating setting alarm to disconnect wifi
     * @hide
     */
    public static final String ALARM_FOR_DISCONNECT_WIFI_ACTION =
            "unisoc.wifi.alarm.DISCONNECT_WIFI";

    // wifi connect alarm flag, and its hour and minute flags.
    /** @hide */
    public static final String WIFI_CONNECT_ALARM_FLAG = "wifi_connect_alarm_flag";
    /** @hide */
    public static final String WIFI_CONNECT_ALARM_HOUR = "wifi_connect_alarm_hour";
    /** @hide */
    public static final String WIFI_CONNECT_ALARM_MINUTE = "wifi_connect_alarm_minute";

    // wifi disconnect alarm flag, and its hour and minute flags.
    /** @hide */
    public static final String WIFI_DISCONNECT_ALARM_FLAG = "wifi_disconnect_alarm_flag";
    /** @hide */
    public static final String WIFI_DISCONNECT_ALARM_HOUR = "wifi_disconnect_alarm_hour";
    /** @hide */
    public static final String WIFI_DISCONNECT_ALARM_MINUTE = "wifi_disconnect_alarm_minute";
    /** @hide */
    public static final int INTERVAL_MILLIS = 1000 * 60 * 60 * 24; //24h

    /** @hide */
    public static final String WIFI_AUTO_CONNECT_FLAG = "wifi_auto_connect_flag";

    /**
    * SoftAp Support channnels.
    * @hide
    */
    public static final String SOFTAP_SUPPORT_CHANNELS = "hostapd_support_channels";

    /** @hide */
    public void setAutoConnect(boolean autoConnect) {
        if (isAutoConnect() != autoConnect) {
            Settings.Global.putInt(mContext.getContentResolver(),
                    WIFI_AUTO_CONNECT_FLAG, (autoConnect ? 1 : 0));
        }
    }

    /** @hide */
    public boolean isAutoConnect() {
        return Settings.Global.getInt(mContext.getContentResolver(),
                    WIFI_AUTO_CONNECT_FLAG, 1) == 1;
    }

    /** @hide */
    public boolean isSupportAppConnectPolicy() {
        return getWIFIRRO(R.bool.wifi_support_app_connect_policy, false);
    }
//// CMCC Feature end ////

    //UNISOC: Bug #474464 Porting WAPI feature BEG-->
    /** @hide */
    public static final String SUPPLICANT_WAPI_EVENT = "android.net.wifi.supplicant.WAPI_EVENT";
    /** @hide */
    public static final int WAPI_EVENT_AUTH_FAIL_CODE = 16;
    /** @hide */
    public static final int WAPI_EVENT_CERT_FAIL_CODE = 17;
    /** @hide */
    public static final int WAPI_EVENT_CERT_LOST_CODE = 18;
    //<-- Porting WAPI feature END

    /** @hide Add for auto roam function */
    public static final String WIFI_AUTO_ROAM_SWITCH = "wifi_auto_roam_switch";

    private Context mContext;
    private static WifiFeaturesUtils sInstance;

    public WifiFeaturesUtils(Context  context) {
        mContext = context;
    }

    /** @hide */
    public static WifiFeaturesUtils getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new WifiFeaturesUtils(context);
        }
        return sInstance;
    }

    /** @hide replace SUPPORT_UNISOC_WCN */
    public boolean isSupportWifiFeature() {
        return getWIFIRRO(R.bool.support_wifi_feature, true);
    }

    /** @hide */
    public boolean isSupportP2pFeature() {
        return getWIFIRRO(R.bool.support_wifi_p2p_feature, true);
    }

    /** @hide */
    public boolean isSupportSoftApSelBandAny() {
        return getWIFIRRO(R.bool.config_wifi_convert_apband_5ghz_to_any, false);
    }

    /**
     * preset wifi AccessPoint Configuration feature
     * @hide
     */
    public boolean isPresetWifiEapNetwork() {
        return getWIFIRRO(R.bool.config_preset_wifi_eap_network_supported, false);
    }

    /**
     * preset wifi AccessPoint Configuration feature with or without sim loaded.
     * @hide
     */
    public boolean isPresetWifiEapNetworkOnlyWhenSimLoaded() {
        return getWIFIRRO(R.bool.config_preset_wifi_eap_network_only_when_sim_loaded, false);
    }

    /** @hide */
    public String getPresetWifiNetworkSSID() {
        return getWIFIRRO(R.string.config_preset_wifi_network_ssid, null);
    }

    /** @hide */
    public int getPresetWifiNetworkEapMethod() {
        return getWIFIRRO(R.integer.config_preset_wifi_network_eapMethod, Eap.SIM);
    }

    /** @hide */
    public String getPresetWifiEapNetworkIMSI() {
        return getWIFIRRO(R.string.config_preset_wifi_eap_network_imsi, null);
    }

    /** @hide */
    public int getPresetWifiNetworkEapSimSlot() {
        return getWIFIRRO(R.integer.config_preset_wifi_network_eapSlot, 0);
    }

    /**
     * WiFi Auto Join Menu feature
     * when enabled, WifiSettings show autoJoin menu
     * use with special ssid, only match ssid, show
     * @hide
     */
    public boolean isShowAutoJoinMenu() {
        return getWIFIRRO(R.bool.config_wifi_show_auto_join_supported, false);
    }

    /** @hide */
    public String getWifiShowAutoJoinSSID() {
        return getWIFIRRO(R.string.config_wifi_show_auto_join_ssid, null);
    }

    /**
     * WiFi hide Forget/Modify Menu feature
     * need use with hide ssid, only match ssid, hide
     * @hide
     */
    public boolean isHideForgetAndModifyMenu() {
        return getWIFIRRO(R.bool.config_wifi_hide_forget_modify_supported, false);
    }

    /** @hide */
    public String getWifiHideForgetModifySSID() {
        return getWIFIRRO(R.string.config_wifi_hide_forget_modify_ssid, null);
    }

    /**
     * WiFi show disconnect Menu feature, the network will be disconnected
     * need use with disconnect ssid, only match ssid, show
     * @hide
     */
    public boolean isDisconnectNetworkSupported() {
        return getWIFIRRO(R.bool.config_wifi_disconnect_network_supported, false);
    }

    /**
     * WiFi show disconnect Menu feature, the network will be disabled
     * @hide
     */
    public boolean isDisableNetworkSupported() {
        return getWIFIRRO(R.bool.config_wifi_disable_network_supported, false);
    }

    private boolean getWIFIRRO(int id, boolean defaultValue) {
        try {
            return mContext.getResources().getBoolean(id);
        } catch (Resources.NotFoundException e) {

        }
        return defaultValue;
    }

    private String getWIFIRRO(int id, String defaultValue) {
        try {
            return mContext.getResources().getString(id, defaultValue);
        } catch (Resources.NotFoundException e) {

        }
        return defaultValue;
    }

    private int getWIFIRRO(int id, int defaultValue) {
        try {
            return mContext.getResources().getInteger(id);
        } catch (Resources.NotFoundException e) {

        }
        return defaultValue;
    }

    /** @hide */
    public static class FeatureProperty {
        private FeatureProperty() { }

        /** @hide */
        public static final boolean SUPPORT_UNISOC_WIFI_FEATURES =
                SystemProperties.getBoolean("ro.wifi.sup_unis", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_WIFI_WAPI =
                SystemProperties.getBoolean("ro.wifi.sup_unis.wapi", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_WIFI_80211W =
                SystemProperties.getBoolean("ro.wifi.sup_unis.80211w", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_WIFI_CHECK_NETWORKS =
                SystemProperties.getBoolean("ro.wifi.sup_unis.check_network", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_WIFI_POCKET_MODE =
                SystemProperties.getBoolean("ro.wifi.sup_unis.pocketmode", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_WIFI_AUTO_ROAM =
                SystemProperties.getBoolean("ro.wifi.sup_unis.auto_roam", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_WIFI_COEXIST_P2P =
                SystemProperties.getBoolean("ro.wifi.sup_unis.coexist_p2p", true);

        /** @hide */
        public static final boolean SUPPORT_UNISOC_SOFTAP_FEATURES =
                SystemProperties.getBoolean("ro.softap.sup_unis", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_SOFTAP_COEXIST_LTE =
                SystemProperties.getBoolean("ro.softap.sup_unis.coexist_lte", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_SOFTAP_WHITE_LIST =
                SystemProperties.getBoolean("ro.softap.sup_unis.whitelist", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_SOFTAP_COEXIST_BT =
                SystemProperties.getBoolean("ro.softap.sup_unis.coexist_bt", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_SOFTAP_HIDE_SSID =
                SystemProperties.getBoolean("ro.softap.sup_unis.hidessid", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_SOFTAP_HIDE_5G_CHANNEL =
                SystemProperties.getBoolean("ro.softap.sup_unis.hide5gchannel", true);
        /** @hide */
        public static final boolean SUPPORT_UNISOC_SOFTAP_5G_FEATURE =
                SystemProperties.getBoolean("ro.softap.sup_unis.support5G", false);
        /** @hide */
        public static final int SUPPORT_UNISOC_SOFTAP_MAX_NUMBER =
                SystemProperties.getInt("ro.softap.sup_unis.reqstanum",
                        SystemProperties.getInt("ro.softap.sup_unis.maxstanum", 8));
        /** @hide */
        public static final String SUPPORT_UNISOC_SOFTAP_CUSTOMIZED_NAME =
                SystemProperties.get("ro.softap.sup_unis.cus_name", "");
        /** @hide */
        public static final String SUPPORT_UNISOC_P2P_CUSTOMIZED_NAME =
                SystemProperties.get("ro.p2p.sup_unis.cus_name", "");

    }

}
