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

package com.landenlabs.all_devtool;

import android.widget.ListView;
import static android.os.Environment.DIRECTORY_DOWNLOADS;
import static com.landenlabs.all_devtool.shortcuts.util.SysUtils.runShellCmd;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseExpandableListAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ExpandableListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.landenlabs.all_devtool.shortcuts.util.FileUtil;
import com.landenlabs.all_devtool.shortcuts.util.SysUtils;
import com.landenlabs.all_devtool.dialogs.FileBrowseDialog;
import com.landenlabs.all_devtool.shortcuts.util.ListInfo;
import com.landenlabs.all_devtool.shortcuts.util.ListInfoAdapter;
import com.landenlabs.all_devtool.shortcuts.util.Ui;
import com.landenlabs.all_devtool.util.OsUtils;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import android.os.Build;
import android.os.StatFs;
import androidx.core.content.ContextCompat;
import java.util.Locale;

/**
 * Display "Disk" system information.
 *
 * @author Dennis Lang
 */
@SuppressWarnings("Convert2Lambda")
public class DiskFragment extends DevFragment implements View.OnClickListener {

    private static final int TAB_SIZE = 8;

    public static final String s_name = "Disk";
    private static final SimpleDateFormat m_timeFormat = new SimpleDateFormat("HH:mm:ss zz");
    final ArrayList<ListInfo> m_list = new ArrayList<>();
    ExpandableListView m_listView;
    TextView m_titleTime;
    CheckBox m_writeGrantedCb;
    CheckBox m_diskUsageCb;
    CheckBox m_fileSystemCb;
    CheckBox m_diskStatsCb;
    CheckBox m_mountsCb;
    CheckBox m_storageCb;

    Map<String, String> m_javaDirList;
    Map<String, String> m_duMntList;
    Map<String, String> m_mntList;
    Map<String, String> m_duStorageList;
    Map<String, String> m_duSdcardList;
    Map<String, String> m_dfList;

    ArrayList<String> m_diskProcStats;
    ArrayList<String> m_mounts;
    FileBrowseDialog m_fileOpenDialog;
    /** User denied storage permission, further requests are ignored by Android, use Settings. */
    boolean m_writeDenied;

    // ============================================================================================
    // DevFragment methods

    public DiskFragment() {
    }

    public static DevFragment create() {
        return new DiskFragment();
    }


    // ============================================================================================
    // Fragment methods



    // ============================================================================================
    // Permission

    @Override
    public String getName() {
        return s_name;
    }

    @Override
    protected ListView getShareListView() {
        return m_listView;
    }



    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.disk_tab, container, false);
        Ui.<TextView>viewById(rootView, R.id.disklist_title).setText(R.string.disk_title);
        m_listView = Ui.viewById(rootView, R.id.diskListView);

        m_titleTime = Ui.viewById(rootView, R.id.disklist_time);
        m_titleTime.setVisibility(View.VISIBLE);
        m_titleTime.setOnClickListener(this);

        m_writeGrantedCb = Ui.viewById(rootView, R.id.diskGrantCb);
        m_writeGrantedCb.setOnClickListener(this);
        // Android 11+ has scoped storage, no runtime permission gives shared storage access
        // (only "All files access" MANAGE_EXTERNAL_STORAGE, which Google Play restricts to file managers).
        m_writeGrantedCb.setVisibility(STORAGE_PERMISSION_SUPPORTED ? View.VISIBLE : View.GONE);

        m_diskUsageCb = Ui.viewById(rootView, R.id.diskUsageCb);
        m_diskUsageCb.setOnClickListener(this);

        m_fileSystemCb = Ui.viewById(rootView, R.id.fileSystemCb);
        m_fileSystemCb.setOnClickListener(this);

        m_diskStatsCb = Ui.viewById(rootView, R.id.diskStatsCb);
        m_diskStatsCb.setOnClickListener(this);

        m_mountsCb = Ui.viewById(rootView, R.id.mountsCb);
        m_mountsCb.setOnClickListener(this);

        m_storageCb = Ui.viewById(rootView, R.id.storageCb);
        m_storageCb.setOnClickListener(this);

        m_listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position,
                    long id) {
                if (view == null)
                    return false;

                final TextView field = Ui.viewById(view, R.id.buildField);
                final TextView value = Ui.viewById(view, R.id.buildValue);
                if (field != null && value != null) {
                    Button btn = Ui.ShowMessage(DiskFragment.this.requireActivity(),
                            field.getText() + "\n" + value.getText()).getButton(
                            AlertDialog.BUTTON_POSITIVE);
                    if (btn != null) {
                        btn.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String str =
                                        (field.getText().length() > value.getText().length())
                                                ? field.getText().toString()
                                                : value.getText().toString();

                                String[] parts = str.split("[ \t]");
                                if (parts.length == 2) {
                                    fireIntentOn(parts[1]);
                                }
                            }
                        });
                    }

                }
                return false;
            }
        });
        return rootView;
    }

    // ============================================================================================
    // Internal methods

    // Coming into forground - update list.
    @Override
    public void onResume() {
        super.onResume();
        updateList(false);
    }

    /** Shared storage read/write runtime permission exists on Android 10 and older. */
    private static final boolean STORAGE_PERMISSION_SUPPORTED = Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q;

    private boolean hasWritePermission() {
        return STORAGE_PERMISSION_SUPPORTED && ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    /** Update storage checkbox to match permission state. */
    private void showWritePermission() {
        boolean granted = hasWritePermission();
        m_writeGrantedCb.setChecked(granted);
        m_writeGrantedCb.setText(granted ? "Storage access granted"
                : (m_writeDenied ? "Storage access denied (tap for Settings)" : "Grant storage access"));
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + requireActivity().getPackageName()));
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        m_writeDenied = !anyGranted(grantResults);
        updateList(true);
    }

    // =============================================================================================
    // onClickListener

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.disklist_time) {
            updateList(true);
            m_listView.invalidateViews();
        } else if (id == R.id.diskGrantCb) {
            if (hasWritePermission() || m_writeDenied) {
                // Granted permission can only be revoked, and a denied one only be granted, in Settings.
                openAppSettings();
            } else if (checkPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    Manifest.permission.READ_EXTERNAL_STORAGE)) {
                updateList(true);
            }
            showWritePermission();
        } else if (id == R.id.diskUsageCb || id == R.id.fileSystemCb || id == R.id.mountsCb
                || id == R.id.storageCb || id == R.id.diskStatsCb) {
            updateList(true);
        }
    }

    /**
     * Populate list with 'Disk' information.
     */
    @SuppressLint("WorldReadableFiles")
    @SuppressWarnings({"ConstantConditions", "ConstantIfStatement"})
    void updateList(boolean force) {
        // if (!m_list.isEmpty() && !force)
        //     return;

        // Time today = new Time(Time.getCurrentTimezone());
        // today.setToNow();
        // today.format(" %H:%M:%S")
        Date dt = new Date();
        m_titleTime.setText(m_timeFormat.format(dt));

        boolean firstTime = m_list.isEmpty();
        m_list.clear();
        showWritePermission();
        addString("Shared storage", STORAGE_PERMISSION_SUPPORTED
                ? (hasWritePermission() ? "Read/write granted" : "Not granted")
                : "Scoped storage (Android 11+), app folders only");

        m_javaDirList = new LinkedHashMap<>();
        try {
            addFile("getDataDir", requireActivity().getApplicationContext().getDataDir());

            try {
                //noinspection deprecation
                addFile("getDir(null)",
                        requireContext().getDir(null, Context.MODE_WORLD_READABLE));
            } catch (Exception ignored) {
            }

            try {
                addFile("getFilesDir", requireActivity().getFilesDir());
            } catch (Exception ignored) {
            }

            try {
                addFile("getCacheDir", requireActivity().getCacheDir());
            } catch (Exception ignored) {
            }


            addString("External State", Environment.getExternalStorageState());

            try {
                addFile("getExternalCacheDir", requireActivity().getExternalCacheDir());
            } catch (Exception ignored) {
            }

            try {
                // getExternalFilesDir(Environment.DIRECTORY_PICTURES);
                addFile("getExternalFilesDir", requireActivity().getExternalFilesDir(null));
            } catch (Exception ignored) {
            }

            addFile("getExternalStorageDirectory", Environment.getExternalStorageDirectory());
            m_javaDirList.put("isExternalStorageEmulated",
                    (Environment.isExternalStorageEmulated() ? "yes" : "no"));
            m_javaDirList.put("isExternalStorageRemovable",
                    (Environment.isExternalStorageRemovable() ? "yes" : "no"));
            addFile("external downloads", Environment.getExternalStoragePublicDirectory(
                    DIRECTORY_DOWNLOADS));
            addFile("getRootDirectory", Environment.getRootDirectory());

        } catch (Exception ex) {
            addString("Exception", ex.getMessage());
        }

        addString("java dir\n[rwx]=owner [RWX]=world", m_javaDirList);

        if (m_storageCb.isChecked()) {
            try {
                StorageManager storageManager = getServiceSafe(Context.STORAGE_SERVICE);
                if (storageManager != null) {
                    List<StorageVolume> volumes = storageManager.getStorageVolumes();
                    int idx = 0;
                    for (StorageVolume volume : volumes) {
                        Map<String, String> volumeList = new HashMap<>();

                        volumeList.put("Description",
                                volume.getDescription(requireContext()));
                        volumeList.put("State", volume.getState());
                        volumeList.put("Primary", String.valueOf(volume.isPrimary()));
                        volumeList.put("Removable", String.valueOf(volume.isRemovable()));
                        volumeList.put("Emulated", String.valueOf(volume.isEmulated()));
                        if (!TextUtils.isEmpty(volume.getUuid())) {
                            volumeList.put("UUID", volume.getUuid());
                        }
                        File volumeDir = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                                ? volume.getDirectory() : null;
                        if (volumeDir != null) {
                            volumeList.put("Path", volumeDir.getAbsolutePath());
                            try {
                                StatFs statFs = new StatFs(volumeDir.getAbsolutePath());
                                volumeList.put("Total", String.format(Locale.US, "%,d", statFs.getTotalBytes()));
                                volumeList.put("Free", String.format(Locale.US, "%,d", statFs.getAvailableBytes()));
                            } catch (Exception ex) {
                                volumeList.put("Size", ex.getMessage());
                            }
                        }
                        addString("volume " + idx++, volumeList);
                    }

                    UUID uuid = storageManager.getUuidForPath(Environment.getDataDirectory());
                    if (uuid != null) {
                        Map<String, String> volumeList = new HashMap<>();

                        volumeList.put("vol path",
                                Environment.getDataDirectory().getAbsolutePath());
                        volumeList.put("vol size ",
                                String.format("%,d", storageManager.getAllocatableBytes(uuid)));
                        volumeList.put("vol cache quota",
                                String.format("%,d", storageManager.getCacheQuotaBytes(uuid)));
                        volumeList.put("vol cache  size ",
                                String.format("%,d", storageManager.getCacheSizeBytes(uuid)));

                        addString("vol Data Dir ", volumeList);
                    }
                }
            } catch (Exception ex) {
                addString("Exception", ex.getMessage());
            }
        }

        if (m_diskUsageCb.isChecked()) {
            m_duStorageList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"ls", "-l", "/storage"});
            addString("ls -l /storage", m_duStorageList);
            m_duStorageList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"du", "-chHLd", "2", "/storage"});
            addString("du -chHLd 2 /storage", m_duStorageList);

            m_duMntList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"ls", "-l", "/mnt"});
            addString("ls -l /mnt", m_duMntList);
            m_duMntList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"du", "-chHLd", "1", "/mnt/"});
            addString("du -chHLs /mnt", m_duMntList);

            String sdCard = Environment.getExternalStorageDirectory().getPath();
            m_duSdcardList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"ls", "-l", sdCard});
            addString("ls -l " + sdCard, m_duSdcardList);
            m_duSdcardList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"du", "-chHL", sdCard});
            // m_duSdcardList = SysUtils.getShellCmd(TAB_SIZE, new String[] { "du", "-chHL", "/sdcard/" });
            addString("du -chHL /sdcard", m_duSdcardList);
        }

        if (m_fileSystemCb.isChecked()) {
            m_dfList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"df"});
            addString("df", m_dfList);

            m_mntList = SysUtils.getShellCmd(TAB_SIZE, new String[]{"mount"});
            addString("mount", m_mntList);
        }


        if (m_diskStatsCb.isChecked()) {
            // m_diskDumpStats = SysUtils.getShellCmd(TAB_SIZE, new String[]{"dumpsys", "diskstats"});
            // addString("dumpsys diskstats", m_diskDumpStats);

            /*
                // Readable on Oreo
                m_diskProcStats = FileUtil.readLines("/proc/cpuinfo", " ", 2);
                m_diskProcStats = FileUtil.readLines("/proc/meminfo", " ", 2);

                // Not readavble
                m_diskProcStats = FileUtil.readLines("/proc/devices", " ", 2);
                m_diskProcStats = FileUtil.readLines("/proc/filesystems", " ", 2);
            */

            // Oreo does not allow access
            m_diskProcStats = FileUtil.readLines("/proc/diskstats", " ", 2);
            Map<String, String> diskProcStatsMap = new LinkedHashMap<>();
            int rowCnt = 0;
            for (String rowStr : m_diskProcStats) {
                diskProcStatsMap.put(String.format("%3d", rowCnt), rowStr);
                rowCnt++;
            }
            addString("/proc/diskstats/", diskProcStatsMap);
        }

        if (m_mountsCb.isChecked()) {
            m_mounts = FileUtil.readLines("/proc/mounts", " ", 2);
            Map<String, String> mountsMap = new LinkedHashMap<>();
            int rowCnt = 0;
            for (String rowStr : m_mounts) {
                mountsMap.put(String.format("%3d", rowCnt), rowStr);
                rowCnt++;
            }
            addString("/proc/mounts/", mountsMap);
        }

        if (firstTime ||
                !(m_listView.getExpandableListAdapter() instanceof BaseExpandableListAdapter)) {
            // Group click uses ExpandableListView default toggle (keeps long-click handling).
            final ListInfoAdapter adapter = new ListInfoAdapter(
                    requireActivity(), m_list, R.layout.disk_list_row, null)
                    .setMonospace(true, true);
            m_listView.setAdapter(adapter);

            int count = adapter.getGroupCount();
            for (int position = 0; position < count; position++)
                m_listView.expandGroup(position);
        }

        // m_listView.invalidate();
        if (m_listView.getExpandableListAdapter() instanceof BaseExpandableListAdapter) {
            ((BaseExpandableListAdapter) m_listView.getExpandableListAdapter())
                    .notifyDataSetChanged();
        }
    }

    /**
     * Add file path with its permissions, [rwx] owner, [RWX] world.
     */
    @SuppressWarnings("OctalInteger")
    void addFile(String name, File file) {
        if (file != null) {
            char r = file.canRead() ? 'r' : '-';
            char w = file.canWrite() ? 'w' : '-';
            char x = file.canExecute() ? 'x' : '-';

            int mode = OsUtils.getPermissions(file);
            if (mode != -1) {
                r = isBit(mode, 0004) ? 'R' : (isBit(mode, 0400) ? 'r' : '-');
                w = isBit(mode, 0002) ? 'W' : (isBit(mode, 0200) ? 'w' : '-');
                x = isBit(mode, 0001) ? 'X' : (isBit(mode, 0100) ? 'x' : '-');
            }
            m_javaDirList.put(name, String.format("[%c%c%c] %s", r, w, x, file.getAbsolutePath()));
        }
    }

    void addString(String name, String value) {
        if (!TextUtils.isEmpty(value))
            m_list.add(new ListInfo(name, value.trim()));
    }

    void addString(String name, Map<String, String> value) {
        if (!value.isEmpty())
            m_list.add(new ListInfo(name, value));
    }

    // =============================================================================================

    void fireIntentOn(String value) {
        try {
            File root = new File(value);
            if (root.exists()) {
                m_fileOpenDialog = new FileBrowseDialog(this.requireActivity(), "Browse",
                        this.requireActivity().getWindow().getDecorView().getHeight(), null);

                m_fileOpenDialog.DefaultFileName = root.getPath();
                m_fileOpenDialog.choose(root.getPath());
            } else {
                ArrayList<String> responseList = runShellCmd(new String[]{"ls", "-l", value});
                Toast.makeText(requireActivity(), TextUtils.join("\n", responseList),
                        Toast.LENGTH_LONG).show();
            }
        } catch (Exception ex) {
            Toast.makeText(requireActivity(), ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }


    private static boolean isBit(int val, int mask) {
        return (val & mask) != 0;
    }
}
