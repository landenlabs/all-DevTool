package com.landenlabs.all_devtool;

import android.os.Build;

/**
 * Deprecated android.os.Build fields still reported by DevTool pages.
 * Replacement is Build.SUPPORTED_ABIS.
 */
@SuppressWarnings("deprecation")
final class LegacyBuild {
    private LegacyBuild() {
    }

    static final String CPU_ABI = Build.CPU_ABI;
    static final String CPU_ABI2 = Build.CPU_ABI2;
}
