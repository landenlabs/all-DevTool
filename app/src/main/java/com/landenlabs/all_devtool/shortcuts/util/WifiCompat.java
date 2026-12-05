package com.landenlabs.all_devtool.shortcuts.util;

import android.net.DhcpInfo;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;

import androidx.annotation.Nullable;

/**
 * Wifi helpers which isolate WifiManager APIs deprecated in API 31+.
 * <p>
 * The legacy calls are kept on purpose. Their replacements
 * (ConnectivityManager NetworkCapabilities.getTransportInfo, LinkProperties) redact
 * SSID / MAC and do not expose DHCP lease, server and DNS values shown by DevTool.
 */
@SuppressWarnings("deprecation")
public final class WifiCompat {

    private WifiCompat() {
    }

    // Same bounds used by the deprecated WifiManager.calculateSignalLevel(int, int).
    private static final int MIN_RSSI = -100;
    private static final int MAX_RSSI = -55;

    /**
     * Replacement for deprecated static WifiManager.calculateSignalLevel(rssi, numLevels),
     * same bucketing so displayed percentages are unchanged.
     */
    public static int calculateSignalLevel(int rssi, int numLevels) {
        if (rssi <= MIN_RSSI) {
            return 0;
        } else if (rssi >= MAX_RSSI) {
            return numLevels - 1;
        } else {
            float inputRange = (MAX_RSSI - MIN_RSSI);
            float outputRange = (numLevels - 1);
            return (int) ((float) (rssi - MIN_RSSI) * outputRange / inputRange);
        }
    }

    @Nullable
    public static DhcpInfo getDhcpInfo(WifiManager wifiMgr) {
        return wifiMgr.getDhcpInfo();
    }

    @Nullable
    public static WifiInfo getConnectionInfo(WifiManager wifiMgr) {
        return wifiMgr.getConnectionInfo();
    }

    /** Request scan, deprecated (throttled) without replacement. */
    public static boolean startScan(WifiManager wifiMgr) {
        return wifiMgr.startScan();
    }

    /** Raw SSID without quotes, ScanResult.getWifiSsid() (API 33) formats differently. */
    public static String getSsid(ScanResult scanResult) {
        return scanResult.SSID;
    }

    /** Passpoint operator name, deprecated in API 33 without replacement. */
    public static CharSequence getOperatorFriendlyName(ScanResult scanResult) {
        return scanResult.operatorFriendlyName;
    }

    /** Passpoint venue name, deprecated in API 33 without replacement. */
    public static CharSequence getVenueName(ScanResult scanResult) {
        return scanResult.venueName;
    }
}
