package com.nwd.can.service.impl.manager.nwd;

import android.content.Context;
import android.os.Environment;
import android.os.SystemClock;
import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Lightweight thread-safe file logger for CAN RX/TX and media metadata diagnostics.
 * Writes to internal storage (Download/can_monitor.log) with automatic fallbacks
 * so no physical SD card is required.
 */
public class CanMonitorLogger {
    private static final long MAX_LOG_BYTES = 2L * 1024L * 1024L;
    private static final String LOG_NAME = "can_monitor.log";
    private static final String OLD_LOG_NAME = "can_monitor.old.log";
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);

    private static Context sContext;
    private static File sLogFile;

    public static synchronized void init(Context context) {
        if (context != null && sContext == null) {
            sContext = context.getApplicationContext();
        }
        if (sLogFile == null) {
            sLogFile = resolveWritableFile();
            if (sLogFile != null) {
                log("INIT", "Logger path=" + sLogFile.getAbsolutePath());
            }
        }
    }

    private static File resolveWritableFile() {
        File[] candidates = new File[4];
        try {
            candidates[0] = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        } catch (Throwable ignored) {
        }
        try {
            candidates[1] = Environment.getExternalStorageDirectory();
        } catch (Throwable ignored) {
        }
        if (sContext != null) {
            try {
                candidates[2] = sContext.getExternalFilesDir(null);
            } catch (Throwable ignored) {
            }
            try {
                candidates[3] = sContext.getFilesDir();
            } catch (Throwable ignored) {
            }
        }
        for (File dir : candidates) {
            if (dir == null) {
                continue;
            }
            try {
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                if (dir.exists() && dir.isDirectory() && dir.canWrite()) {
                    return new File(dir, LOG_NAME);
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static synchronized void log(String tag, String msg) {
        try {
            if (sLogFile == null) {
                sLogFile = resolveWritableFile();
                if (sLogFile == null) {
                    return;
                }
            }
            if (sLogFile.exists() && sLogFile.length() > MAX_LOG_BYTES) {
                File oldFile = new File(sLogFile.getParentFile(), OLD_LOG_NAME);
                if (oldFile.exists()) {
                    oldFile.delete();
                }
                sLogFile.renameTo(oldFile);
            }
            String ts;
            synchronized (TIME_FMT) {
                ts = TIME_FMT.format(new Date());
            }
            FileWriter fw = null;
            try {
                fw = new FileWriter(sLogFile, true);
                fw.write(ts);
                fw.write(" [");
                fw.write(tag != null ? tag : "LOG");
                fw.write("] ");
                fw.write(msg != null ? msg : "");
                fw.write('\n');
                fw.flush();
            } finally {
                if (fw != null) {
                    try {
                        fw.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
            // Never impact CAN bus or audio execution
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Media diagnostics (MEDIA_RX / MEDIA_FILTER / MEDIA_STATE / MEDIA_QUEUE / MEDIA_TX / MEDIA_RESET).
    // Every event received from Android gets a sequential id (nextSeq) so that a received update can be
    // correlated with the frames that were queued and transmitted for it. Text is logged only as
    // length + 4-hex hash (see tag()) to avoid recording track names.
    // ---------------------------------------------------------------------------------------------
    private static int sMediaSeq = 0;
    /** Seq of the last update handed to CanManager by MediaSessionWatcher.dispatchMediaInfo. */
    public static volatile int sCurMediaSeq = 0;
    /** True from dispatch until CanManager consumes it; false => the call came from tick/NWD receiver. */
    public static volatile boolean sSeqFresh = false;
    /** Seq of the update whose CB 2/3/4/5 sequence is currently queued/being transmitted (set by CanManager). */
    public static volatile int sQueuedSeq = 0;

    public static synchronized int nextSeq() {
        sMediaSeq++;
        return sMediaSeq;
    }

    /** Privacy-friendly descriptor of a text: "n=<chars>#<4 hex of hashCode>" (or "null"). */
    public static String tag(String s) {
        if (s == null) {
            return "null";
        }
        return "n=" + s.length() + "#" + String.format(Locale.US, "%04x", Integer.valueOf(s.hashCode() & 0xFFFF));
    }

    private static final String FLAG_MEDIAFIX_OFF = "can_mediafix.off";
    private static final String FLAG_NOHIJACK_ON = "can_media_nohijack.on";
    private static long sFlagTs = -100000L;
    private static boolean sFixOn = true;
    private static boolean sNoHijackOn = false;
    // ---- Behaviour ported from FYT com.syu.ms (RAISE Honda XP1 Civic/CR-V 2012-2014) ----
    // Master kill switch: Download/can_fyt.off disables every FYT port below (back to stock NWD frames).
    private static final String FLAG_FYT_OFF = "can_fyt.off";
    private static final String FLAG_FYT_BTA_OFF = "can_fyt_bta.off";
    private static final String FLAG_FYT_C3_OFF = "can_fyt_c3.off";
    private static final String FLAG_FYT_ACC_ON = "can_fyt_acc.on";
    private static final String FLAG_FYT_REQ_OFF = "can_fyt_req.off";
    private static final String FLAG_FYT_RADIO_OFF = "can_fyt_radio.off";
    private static final String FLAG_FYT_CLOCK_ON = "can_fyt_clock.on";
    private static final String FLAG_FYT_VOLUME_ON = "can_fyt_volume.on";
    private static boolean sFytAll = true;
    private static boolean sFytBta = true;
    private static boolean sFytC3 = true;
    private static boolean sFytAcc = false;
    private static boolean sFytReq = true;
    private static boolean sFytRadio = true;
    private static boolean sFytClock = false;
    private static boolean sFytVolume = false;

    private static boolean downloadFileExists(String name) {
        try {
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            return dir != null && new File(dir, name).exists();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static synchronized void refreshFlags() {
        long now = SystemClock.uptimeMillis();
        if (now - sFlagTs < 2000L && now >= sFlagTs) {
            return;
        }
        sFlagTs = now;
        sFixOn = !downloadFileExists(FLAG_MEDIAFIX_OFF);
        sNoHijackOn = downloadFileExists(FLAG_NOHIJACK_ON);
        sFytAll = !downloadFileExists(FLAG_FYT_OFF);
        sFytBta = sFytAll && !downloadFileExists(FLAG_FYT_BTA_OFF);
        sFytC3 = sFytAll && !downloadFileExists(FLAG_FYT_C3_OFF);
        sFytAcc = sFytAll && downloadFileExists(FLAG_FYT_ACC_ON);
        sFytReq = sFytAll && !downloadFileExists(FLAG_FYT_REQ_OFF);
        sFytRadio = sFytAll && !downloadFileExists(FLAG_FYT_RADIO_OFF);
        sFytClock = sFytAll && downloadFileExists(FLAG_FYT_CLOCK_ON);
        sFytVolume = sFytAll && downloadFileExists(FLAG_FYT_VOLUME_ON);
    }

    public static final int FYT_BTA = 1;    // ON  (kill can_fyt_bta.off): BT Music C0 0B 13 instead of 0B 30
    public static final int FYT_C3 = 2;     // ON  (kill can_fyt_c3.off): USB C3 06 [total lo][total hi][track..][min][sec]
    public static final int FYT_VOLUME = 3; // OFF (opt-in can_fyt_volume.on): C4 01 [vol 0..36 | 0x80 muted]
    public static final int FYT_ACC = 4;    // OFF (opt-in can_fyt_acc.on): 4x (81 01 [acc] + 90 02 30 00) per power change; broke i-MID audio-off/restore on power key
    public static final int FYT_REQ = 5;    // ON  (kill can_fyt_req.off): 90 02 16 00 + 90 02 71 00 on box connect
    public static final int FYT_RADIO = 6;  // ON  (kill can_fyt_radio.off): C2 FM3 = 0, preset folded into 1..6
    public static final int FYT_CLOCK = 10; // OFF (opt-in can_fyt_clock.on): also C8 04 00 [12h] hh mm after C6 50

    /**
     * Behaviour ported from FYT com.syu.ms (RAISE Honda XP1 Civic/CR-V 2012-2014). Download/can_fyt.off disables all.
     * One accessor on purpose: classes.dex is at the 64K method-reference limit.
     */
    public static boolean fyt(int which) {
        refreshFlags();
        switch (which) {
            case FYT_BTA: return sFytBta;
            case FYT_C3: return sFytC3;
            case FYT_VOLUME: return sFytVolume;
            case FYT_ACC: return sFytAcc;
            case FYT_REQ: return sFytReq;
            case FYT_RADIO: return sFytRadio;
            case FYT_CLOCK: return sFytClock;
            default: return false;
        }
    }

    /**
     * Metadata fixes P1 (keep fields on partial/empty update), P2 (snapshot + ignore stale NWD overwrite) and
     * P4 (normalized dedup key). ON by default. Kill switch: create Download/can_mediafix.off (re-read every 2 s).
     */
    public static boolean mediaFixEnabled() {
        refreshFlags();
        return sFixOn;
    }

    /**
     * P3 (opt-in, OFF by default): do not let a background media update take over the i-MID source while the
     * current source is radio/AUX/CD. Enable by creating Download/can_media_nohijack.on (re-read every 2 s).
     * Default OFF because Spotify/YouTube have no app id in CanSourceManager: today the takeover is the only way
     * they become the i-MID source after radio/AUX.
     */
    public static boolean noHijackEnabled() {
        refreshFlags();
        return sNoHijackOn;
    }

    private static String sNavTestText = null;
    private static byte[] sNavTestPayload = null;
    private static long sNavTestTs = -100000L;

    /**
     * EXPERIMENT (OFF by default): isolated test of the RAISE "9C" navigation frame, never sent by stock NWD
     * (honda/raise requestNaviSetting builds 9C 08 [icon] 00 [dist*10 hi] [dist*10 lo] 01 00 00 00 but never writes
     * it). Enable with Download/can_nav_test.on. File content (re-read every 2 s):
     *   empty            -> icon 7 (NWD byte for AutoNavi "turn right"), 300 m
     *   "icon dist"      -> decimal NWD icon byte and distance in metres, e.g. "3 150" (3 = NWD byte for "left")
     *   5+ hex tokens    -> raw 9C payload, sent as-is (length = token count), e.g. "07 00 0B B8 01 00 00 00"
     * Returns the 9C payload, or null when the test is off / the file is invalid.
     */
    public static synchronized byte[] navTestPayload() {
        long now = SystemClock.uptimeMillis();
        if (now - sNavTestTs < 2000L && now >= sNavTestTs) {
            return sNavTestPayload;
        }
        sNavTestTs = now;
        String txt = null;
        try {
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File f = dir != null ? new File(dir, "can_nav_test.on") : null;
            if (f != null && f.exists() && f.length() < 256) {
                byte[] buf = new byte[(int) f.length()];
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                try {
                    int n = in.read(buf);
                    txt = n > 0 ? new String(buf, 0, n, "US-ASCII").trim() : "";
                } finally {
                    in.close();
                }
            }
        } catch (Throwable ignored) {
            txt = null;
        }
        if (txt == null) {
            if (sNavTestText != null) {
                log("NAV_TEST", "off");
            }
            sNavTestText = null;
            sNavTestPayload = null;
            return null;
        }
        if (txt.equals(sNavTestText)) {
            return sNavTestPayload;
        }
        sNavTestText = txt;
        byte[] p = null;
        try {
            String[] tok = txt.isEmpty() ? new String[0] : txt.split("[\\s,]+");
            if (tok.length >= 5) {
                p = new byte[Math.min(tok.length, 32)];
                for (int i = 0; i < p.length; i++) {
                    p[i] = (byte) Integer.parseInt(tok[i].replace("0x", ""), 16);
                }
            } else {
                int icon = tok.length >= 1 ? Integer.parseInt(tok[0]) : 7;
                int dist = tok.length >= 2 ? Integer.parseInt(tok[1]) : 300;
                int d = Math.max(0, Math.min(dist * 10, 0xFFFF)); // same scaling as NWD requestNaviSetting
                p = new byte[]{(byte) icon, 0, (byte) ((d >> 8) & 255), (byte) (d & 255), 1, 0, 0, 0};
            }
        } catch (Throwable t) {
            p = null;
        }
        sNavTestPayload = p;
        log("NAV_TEST", p == null ? "invalid file content '" + txt + "'" : "payload 9C " + hex(p) + " (from '" + txt + "')");
        return p;
    }

    // RX dedup keyed by "cmd:sub" (bytes 1 and 3 of 2E cmd len data chk). A single "last frame" key was
    // defeated by interleaved periodic frames (2E 22 / 2E 23 every ~100 ms, 2E 33 0F/12/17), which made every
    // frame hit the synchronous FileWriter. Now each frame kind is logged only when its content changes.
    private static final java.util.HashMap<String, String> sRxLast = new java.util.HashMap<String, String>();
    private static final java.util.HashMap<String, Integer> sRxRepeat = new java.util.HashMap<String, Integer>();

    public static void rx(byte[] data) {
        if (data == null) {
            return;
        }
        String key = (data.length > 1 ? (data[1] & 255) : -1) + ":" + (data.length > 3 ? (data[3] & 255) : -1);
        String h = hex(data);
        int rep;
        synchronized (sRxLast) {
            if (h.equals(sRxLast.get(key))) {
                Integer r = sRxRepeat.get(key);
                sRxRepeat.put(key, Integer.valueOf(r == null ? 1 : r.intValue() + 1));
                return;
            }
            Integer r = sRxRepeat.get(key);
            rep = r == null ? 0 : r.intValue();
            sRxLast.put(key, h);
            sRxRepeat.put(key, Integer.valueOf(0));
        }
        log("RX", h + (rep > 0 ? " (prev x" + (rep + 1) + ")" : ""));
    }

    public static String hex(byte[] data) {
        if (data == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(data.length * 3);
        for (int i = 0; i < data.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(String.format(Locale.US, "%02X", Integer.valueOf(data[i] & 255)));
        }
        return sb.toString();
    }
}
