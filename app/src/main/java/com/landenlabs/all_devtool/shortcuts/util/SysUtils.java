/*
 * Copyright (c) 2026 Dennis Lang (LanDen Labs)
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction, including
 * without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the
 * following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial
 * portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT
 * LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN
 * NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
 * WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE
 * SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 *
 * @author Dennis Lang
 * @see https://LanDenLabs.com/
 */

package com.landenlabs.all_devtool.shortcuts.util;

import android.content.Context;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;


/**
 * Created by Dennis Lang on 2/23/17.
 */

@SuppressWarnings({"OctalInteger", "UnnecessaryLocalVariable"})
public class SysUtils {


    // =============================================================================================


    private static boolean isBit(int val, int mask) {
        return (val & mask) != 0;
    }

    public static String getPermissionString(int mode) {
        char r = '-';
        char w = '-';
        char x = '-';

        if (mode != -1) {
            int owner = mode & 0700;
            // int group = mode & 0070;
            int world = mode & 0007;

            r = isBit(owner, 0400) ? 'r' : '-';
            w = isBit(owner, 0200) ? 'w' : '-';
            x = isBit(owner, 0100) ? 'x' : '-';

            r = isBit(world, 0004) ? 'R' : r;
            w = isBit(world, 0002) ? 'W' : w;
            x = isBit(world, 0001) ? 'X' : x;
        }

        String rwStr = String.format("[%c%c%c] ", r,w, x);
        return rwStr;
    }


    @NonNull
    @SuppressWarnings("unchecked")
    public static  <T> T getServiceSafe(Context context, String service) {
        return (T) Objects.requireNonNull(context.getSystemService(service));
    }

    @NonNull
    public static Map<String, String> getShellCmd(String[] shellCmd) {
        return getShellCmd(0, shellCmd);
    }

    /**
     * Run shell command, split each output line on ": " into key/value map.
     * @param tabSize  if > 0, expand tabs in lines without a value (keeps column alignment).
     */
    public static Map<String, String> getShellCmd(int tabSize, String[] shellCmd) {
        Map<String, String> mapList = new LinkedHashMap<>();
        ArrayList<String> responseList = runShellCmd(shellCmd);
        for (String line : responseList) {
            String[] vals = line.split(": ");
            if (vals.length > 1) {
                mapList.put(vals[0], vals[1]);
            } else {
                mapList.put(tabSize > 0 ? expandTabs(line, tabSize) : line, "");
            }
        }
        return mapList;
    }

    public static String expandTabs(String str, int tabSize) {
        if (str == null)
            return null;
        StringBuilder buf = new StringBuilder(str.length() + tabSize);
        int col = 0;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            switch (c) {
                case '\n':
                    col = 0;
                    buf.append(c);
                    break;
                case '\t':
                    buf.append(spaces(tabSize - col % tabSize));
                    col += tabSize - col % tabSize;
                    break;
                default:
                    col++;
                    buf.append(c);
                    break;
            }
        }
        return buf.toString();
    }

    public static StringBuilder spaces(int n) {
        StringBuilder buf = new StringBuilder(n);
        for (int sp = 0; sp < n; sp++)
            buf.append(" ");
        return buf;
    }


    public static ArrayList<String> runShellCmd(String[] shellCmd) {
        ArrayList<String> list = new ArrayList<>();
        try {
            Process process = new ProcessBuilder()
                    .command(shellCmd)
                    .redirectErrorStream(true)
                    .start();

            // Process process = Runtime.getRuntime().exec(shellCmd);
            BufferedReader bufferedReader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));

            String line;
            while ((line = bufferedReader.readLine()) != null) {
                list.add(line);
            }
        }
        catch (IOException ex) {
            list.add(ex.getLocalizedMessage());
        }

        return list;
    }

    public static void vibrateDevice(@NonNull Context context, int durationMillis) {
        Vibrator vibrator = context.getSystemService(Vibrator.class);   // VIBRATOR_SERVICE deprecated API 31
        if (vibrator == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMillis,  VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    public static MediaPlayer mediaPlayer;


    @Nullable
    @SuppressWarnings("unchecked")
    public static <T> T playRingtone(Context context) {
        Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmUri == null) {
            alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }

        if (Build.VERSION.SDK_INT >= 28) {
            Ringtone ringtone = RingtoneManager.getRingtone(context, alarmUri);
            ringtone.setLooping(true);
            ringtone.play();
            return (T)ringtone;
        } else {
            try {
                MediaPlayer mediaPlayer = MediaPlayer.create(context, alarmUri);
                // mediaPlayer.setDataSource(context, alarmUri);
                mediaPlayer.setLooping(true);
                // mediaPlayer.prepare();
                mediaPlayer.start();
                return (T)mediaPlayer;
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return null;
    }
}
