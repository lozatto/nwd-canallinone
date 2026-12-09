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

    // Frame log dedup keyed by "tag:cmd:sub". A single "last frame" key was defeated by interleaved periodic
    // frames (Raise 2E 22 / 2E 23 every ~100 ms), which made every frame hit the synchronous FileWriter. Each frame
    // kind is logged only when its content changes, with the number of identical repeats skipped.
    //   Raise   : 2E cmd len data.. chk        -> cmd = [1], sub = [3]
    //   Hiworld : 5A A5 len cmd data.. chk     -> cmd = [3], sub = [4]
    private static final java.util.HashMap<String, String> sFrameLast = new java.util.HashMap<String, String>();
    private static final java.util.HashMap<String, Integer> sFrameRepeat = new java.util.HashMap<String, Integer>();

    public static void frame(String tag, byte[] data) {
        if (data == null) {
            return;
        }
        int c = 1;
        int s = 3;
        if (data.length > 1 && data[0] == 90 && data[1] == -91) {
            c = 3;
            s = 4;
        }
        String key = tag + ":" + (data.length > c ? (data[c] & 255) : -1) + ":" + (data.length > s ? (data[s] & 255) : -1);
        String h = hex(data);
        int rep;
        synchronized (sFrameLast) {
            if (h.equals(sFrameLast.get(key))) {
                Integer r = sFrameRepeat.get(key);
                sFrameRepeat.put(key, Integer.valueOf(r == null ? 1 : r.intValue() + 1));
                return;
            }
            Integer r = sFrameRepeat.get(key);
            rep = r == null ? 0 : r.intValue();
            sFrameLast.put(key, h);
            sFrameRepeat.put(key, Integer.valueOf(0));
        }
        log(tag, h + (rep > 0 ? " (prev x" + (rep + 1) + ")" : ""));
    }

    // ---------------------------------------------------------------------------------------------------------
    // Hiworld 5A A5, Civic 2012-2015 High (15) profile (honda_civic_crv/hiworld): music-app metadata to the i-MID.
    // Stock sent E5/E2/E4/E3 with Thread.sleep(100) on the caller (main) thread on EVERY call, including the
    // progress tick of MediaSessionWatcher, so the 4 ID3 frames were resent every few seconds (flicker, the same
    // bug fixed for Raise). Here (classes2.dex, classes.dex is at the 64K limit):
    //   - E1 0D "NNN MMSS" progress line only when its text changes;
    //   - ID3 only when title/artist/album change, once, spaced 300 ms, off the caller thread (main Handler);
    //   - UTF-16BE (stock encoding of this profile), max 15 chars, emoji/surrogates and control chars removed;
    //   - leaving USB / resetLastTrack clears the dedup so returning to the app resends the text.
    // Frames: E2 title, E4 artist, E3 album, E5 folder (blank). Download/can_hw_id3swap.on swaps E2<->E4
    // (honda/hiworld HDF3 puts the track name in E4 on the Civic 12-15 High).
    // ---------------------------------------------------------------------------------------------------------
    private static android.os.Handler sHwHandler;
    private static String sHwKey = null;
    private static String sHwLine = null;
    private static int sHwGen = 0;

    public static synchronized void hwReset() {
        sHwKey = null;
        sHwLine = null;
        sHwGen++;
    }

    /**
     * Called by honda_civic_crv/hiworld CanManager from both onCanSourceChange(int) (info == null) and
     * onCanSourceChange(int, info). Single entry point on purpose (one method reference in classes.dex).
     */
    public static synchronized void hwMedia(final com.android.utils.uart.UartCommunication uart,
                                            final com.nwd.can.service.abs.AbsCanProtocal p, int src,
                                            com.nwd.can.sdk.data.media.AbsMediaInfo info) {
        if (src != -128 && src != -127) {
            hwReset();
            return;
        }
        if (uart == null || p == null || !(info instanceof com.nwd.can.sdk.data.media.MediaInfo)) {
            return;
        }
        com.nwd.can.sdk.data.media.MediaInfo mi = (com.nwd.can.sdk.data.media.MediaInfo) info;
        String line = String.format(Locale.US, "%03d %02d%02d", Math.max(0, Math.min(999, mi.getCurNum())),
                Math.max(0, Math.min(99, mi.getCurMinute())), Math.max(0, Math.min(59, mi.getCurSecond())));
        if (!line.equals(sHwLine)) {
            sHwLine = line;
            hwWrite(uart, p, (byte) -31, 13, asciiBytes(line), 13);
        }
        String title = hwClean(mi.getMediaName());
        String artist = hwClean(mi.getMediaArtist());
        String album = hwClean(mi.getMediaAlbum());
        String key = title + "|" + artist + "|" + album;
        if (key.equals(sHwKey)) {
            return;
        }
        sHwKey = key;
        final int gen = ++sHwGen;
        boolean swap = downloadFileExists("can_hw_id3swap.on");
        final byte[][] data = {utf16be(""), utf16be(title), utf16be(artist), utf16be(album)};
        final byte[] cmds = {(byte) -27, swap ? (byte) -28 : (byte) -30, swap ? (byte) -30 : (byte) -28, (byte) -29};
        log("HW_ID3", "t=" + tag(title) + " a=" + tag(artist) + " al=" + tag(album) + (swap ? " swap" : ""));
        if (sHwHandler == null) {
            sHwHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        }
        for (int k = 0; k < cmds.length; k++) {
            final byte cmd = cmds[k];
            final byte[] d = data[k];
            sHwHandler.postDelayed(new Runnable() {
                public void run() {
                    synchronized (CanMonitorLogger.class) {
                        if (gen != sHwGen) {
                            return; // track changed / source left: a newer sequence owns the i-MID
                        }
                    }
                    hwWrite(uart, p, cmd, -1, d, 32);
                }
            }, 300L * k);
        }
    }

    private static void hwWrite(com.android.utils.uart.UartCommunication uart, com.nwd.can.service.abs.AbsCanProtocal p,
                                byte cmd, int mode, byte[] payload, int len) {
        try {
            byte[] f = p.generateNullProtocal(len, cmd);
            int off = p.getProtocalStartOffset();
            int pos = off;
            int max = len;
            if (mode >= 0) {
                f[pos++] = (byte) mode;
                max--;
            }
            int n = Math.min(payload.length, len == 32 ? 30 : max);
            System.arraycopy(payload, 0, f, pos, n);
            com.nwd.can.service.abs.AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uart, p, f);
        } catch (Throwable t) {
            log("HW_ID3", "write error " + t);
        }
    }

    private static String hwClean(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length() && b.length() < 15; i++) {
            char c = s.charAt(i);
            if (Character.isSurrogate(c) || c < 0x20 || (c >= 0x7F && c < 0xA0) || (c >= 0xFE00 && c <= 0xFE0F) || c == 0x200D) {
                continue;
            }
            b.append(c);
        }
        return b.toString().trim();
    }

    private static byte[] utf16be(String s) {
        try {
            return s.getBytes("UnicodeBigUnmarked");
        } catch (Throwable t) {
            return new byte[0];
        }
    }

    private static byte[] asciiBytes(String s) {
        try {
            return s.getBytes("US-ASCII");
        } catch (Throwable t) {
            return new byte[0];
        }
    }

    /**
     * Test screen ("CAN Teste" launcher icon): sends raw frames to the CAN box through the ACTIVE car profile
     * (AbsCanFactory.mCanManager: its protocol builds the header/length/checksum, its UART writes), so it works with
     * Raise (2E) and Hiworld (5A A5) boxes alike, and shows the tail of can_monitor.log. Input: CMD then data bytes in
     * hex; text in double quotes is sent as ASCII. Every press logs "TEST sent <full frame>".
     * Lives in classes2.dex as an inner class so the build pipeline (prefix CanMonitorLogger$) picks it up.
     */
    public static class TestActivity extends android.app.Activity {
        // Raise RAISE_2E (honda/raise). C2 [band FM1=1 FM2=2 FM3=0/3 AM=16] [freq lo] [freq hi] [preset].
        private static final String[][] PRESETS_RAISE = {
                {"Fonte: Radio", "C0 01 01"},
                {"Fonte: BT 0B 30", "C0 0B 30"},
                {"Fonte: BT 0B 13 (FYT)", "C0 0B 13"},
                {"Fonte: USB", "C0 08 13"},
                {"Fonte: AUX", "C0 07 30"},
                {"Fonte: desligada", "C0 00 00"},
                {"Radio: FM1 98.1 sem preset", "C2 01 52 26 00"},
                {"Radio: FM1 98.1 preset 1", "C2 01 52 26 01"},
                {"Radio: FM2 101.1 preset 3", "C2 02 7E 27 03"},
                {"Radio: AM 1000 kHz", "C2 10 E8 03 00"},
                {"Volume NWD: 15", "C4 0F"},
                {"Volume FYT: 15", "C4 01 0F"},
                {"Volume FYT: mudo", "C4 01 80"},
                {"Nav 9C: direita 300 m", "9C 07 00 0B B8 01 00 00 00"},
                {"Pedir dados 90 16", "90 02 16 00"},
        };
        // Hiworld 5A A5 (honda/hiworld, stock NWD). E1 = i-MID text line: [mode] + 12 ASCII chars (padded).
        // Modes from honda/hiworld CanManager: radio band+1 (FM1=1 FM2=2 FM3=3 AM=4), USB 0x0D, BT music 0x85,
        // BT phone 0x0A, AUX 0x0C, volume 0x20. Titles: E4 (UTF-16BE on Civic 12-15 H), E3 album, E2 artist (UTF-16LE).
        // Nav 94: 19 bytes, [9..10] distance hi/lo, [11] direction, [16] icon.
        private static final String[][] PRESETS_HIWORLD = {
                // Civic 2012-2015 High (15) profile (honda_civic_crv/hiworld): init + radio text format probes.
                // Stock sends E1 [band: FM1=1 FM2=2 FM3=3 AM1=4 AM2=5] + "PP FFF.F" with String.format (pt_BR -> comma).
                {"Init 15: tipo carro", "2D 02 0B"},
                {"Init 15: tela", "E1 86"},
                {"Radio A: E1 01 '    98.1'", "E1 01 \"    98.1\""},
                {"Radio B: E1 01 '    98,1' (virgula)", "E1 01 \"    98,1\""},
                {"Radio C: E1 01 '01  98.1'", "E1 01 \"01  98.1\""},
                {"Radio D: E1 01 '98.1'", "E1 01 \"98.1\""},
                {"Radio E: E1 01 '  981'", "E1 01 \"  981\""},
                {"Radio F: E1 01 '9810'", "E1 01 \"9810\""},
                {"Banda E1 00 + 98.1", "E1 00 \"    98.1\""},
                {"Banda E1 02 + 98.1", "E1 02 \"    98.1\""},
                {"Banda E1 03 + 98.1", "E1 03 \"    98.1\""},
                {"Data: CB 08/12/2026 19:30", "CB 00 13 1E 00 02 00 1A 0C 08 00"},
                // honda_accord_high/hiworld (same Honda Hiworld box family, i-MID): SHORT E1 (8 bytes = mode + 7
                // ASCII), FM mode 04 / AM 01, text "PP FFF.F"; volume E6 with bytes [2]=[3]=05 before the level.
                {"Accord E1(8) 04 '01 98.1'", "E1 04 \"01 98.1\""},
                {"Accord E1(8) 04 '01  98.'", "E1 04 \"01  98.\""},
                {"Accord E1(8) 01 '01 98.1'", "E1 01 \"01 98.1\""},
                {"Accord E1(8) 0D '0010312'", "E1 0D \"0010312\""},
                {"Accord Vol E6 05 05 15", "E6 00 00 05 05 0F 00 00 00 00 00"},
                {"Accord Vol E6 05 05 25", "E6 00 00 05 05 19 00 00 00 00 00"},
                {"Accord Vol E6 mudo", "E6 20 00 05 05 00 00 00 00 00 00"},
                // Volume as the profile 15 sends it: E6 [flags 80=USB 40=BT 20=mudo] 00 00 00 [vol] 00 00 00 00 00.
                {"Vol E6: 15", "E6 00 00 00 00 0F 00 00 00 00 00"},
                {"Vol E6: 15 + USB", "E6 80 00 00 00 0F 00 00 00 00 00"},
                {"Vol E6: 15 + BT", "E6 40 00 00 00 0F 00 00 00 00 00"},
                {"Vol E6: mudo", "E6 20 00 00 00 00 00 00 00 00 00"},
                // Car type stored in the box (echoed in RX 11 bytes 8-9; this box reports 1D 00 = HDF3 Civic Low).
                // Persistent in the box: note which one makes radio/volume appear, then keep it.
                {"Tipo 24 1F 02 (Civic H)", "24 1F 02"},
                {"Tipo 24 1D 02 (Civic L)", "24 1D 02"},
                {"Tipo 24 1C 02 (Civic H NA)", "24 1C 02"},
                {"Tipo 24 19 02 (Civic H Oc)", "24 19 02"},
                {"Fonte: Radio", "E1 01"},
                {"Fonte: USB", "E1 0D"},
                {"Fonte: BT musica", "E1 85"},
                {"Fonte: BT telefone", "E1 0A"},
                {"Fonte: AUX", "E1 0C"},
                {"Fonte: desligada", "E1 00"},
                {"Radio: FM1 98.1 preset 1", "E1 01 \"01  98.1\""},
                {"Radio: FM2 101.1 preset 3", "E1 02 \"03 101.1\""},
                {"Radio: FM3 89.9 preset 6", "E1 03 \"06  89.9\""},
                {"Radio: AM 1000 preset 2", "E1 04 \"02 1000 \""},
                {"Volume: 15", "E1 20 \"VOL 15\""},
                {"Volume: 25", "E1 20 \"VOL 25\""},
                {"USB: faixa 7", "E1 0D \"007 00  \""},
                {"Titulo (UTF-16BE): TESTE", "E4 00 54 00 45 00 53 00 54 00 45"},
                {"Artista (UTF-16LE): ABC", "E2 41 00 42 00 43 00"},
                {"Nav 94: icone 1, 300 m", "94 00 00 00 00 00 00 00 00 00 01 2C 00 00 00 00 00 01 00 00"},
                {"Nav 94: icone 3, 300 m", "94 00 00 00 00 00 00 00 00 00 01 2C 00 00 00 00 00 03 00 00"},
                {"Nav 94: icone 7, 300 m", "94 00 00 00 00 00 00 00 00 00 01 2C 00 00 00 00 00 07 00 00"},
                {"Nav 94: limpar", "94 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 09 00 00"},
                // ===== FYT-equivalent Hiworld commands (what FYT's MCU sends to Hiworld box) =====
                // Car type persistence - test which enables KX3 radar reading from Civic G9 CAN bus
                {"FYT: CarType 24 1F 02 persist", "24 1F 02"},
                {"FYT: CarType 24 1D 02 persist", "24 1D 02"},
                {"FYT: CarType 24 1C 02 persist", "24 1C 02"},
                {"FYT: CarType 24 19 02 persist", "24 19 02"},
                // Radar/parking enable (MCU sends these to tell box to read KX3 from CAN)
                {"FYT: Radar Enable 01 AA 62", "01 AA 62"},
                {"FYT: Radar Enable 01 AA 61", "01 AA 61"},
                {"FYT: Radar Enable 01 AA 5F", "01 AA 5F"},
                // Volume in FYT/Accord style (E6 with 05 05 prefix)
                {"FYT: Vol E6 05 05 15", "E6 00 00 05 05 0F 00 00 00 00 00"},
                {"FYT: Vol E6 05 05 25", "E6 00 00 05 05 19 00 00 00 00 00"},
                {"FYT: Vol E6 05 05 mute", "E6 20 00 05 05 00 00 00 00 00 00"},
                // Radio in FYT style (short E1 8 bytes: mode + 7 ASCII)
                {"FYT: Radio E1(8) FM 04 '01 98.1'", "E1 04 \"01 98.1\""},
                {"FYT: Radio E1(8) FM 04 '01  98.'", "E1 04 \"01  98.\""},
                {"FYT: Radio E1(8) FM 01 '01 98.1'", "E1 01 \"01 98.1\""},
                {"FYT: USB E1(8) 0D '0010312'", "E1 0D \"0010312\""},
                // Source change FYT style
                {"FYT: Source Radio FM1", "E1 01"},
                {"FYT: Source USB", "E1 0D"},
                {"FYT: Source BT Music", "E1 85"},
                {"FYT: Source BT Phone", "E1 0A"},
                {"FYT: Source AUX", "E1 0C"},
                {"FYT: Source OFF", "E1 00"},
                // ID3 metadata FYT style (UTF-16BE for Civic 12-15 H)
                {"FYT: Title UTF-16BE TEST", "E4 00 54 00 45 00 53 00 54 00 45"},
                {"FYT: Artist UTF-16LE ABC", "E2 41 00 42 00 43 00"},
                {"FYT: Album UTF-16BE ABC", "E3 00 41 00 42 00 43 00"},
                // Navigation FYT style
                {"FYT: Nav 94 icon 1 300m", "94 00 00 00 00 00 00 00 00 00 01 2C 00 00 00 00 00 01 00 00"},
                {"FYT: Nav 94 icon 3 300m", "94 00 00 00 00 00 00 00 00 00 01 2C 00 00 00 00 00 03 00 00"},
                {"FYT: Nav 94 icon 7 300m", "94 00 00 00 00 00 00 00 00 00 01 2C 00 00 00 00 00 07 00 00"},
                {"FYT: Nav 94 clear", "94 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 09 00 00"},
                // Time/date sync FYT style
                {"FYT: Time CB 19:30:00", "CB 00 13 1E 00 02 00 1A 0C 08 00"},
                // Request box data (FYT startup sequence)
                {"FYT: Req 90 02 16 00", "90 02 16 00"},
                {"FYT: Req 90 02 71 00", "90 02 71 00"},
        };
        private final android.os.Handler mUi = new android.os.Handler();
        private android.widget.EditText mInput;
        private android.widget.TextView mStatus;
        private android.widget.TextView mLog;
        private android.widget.CheckBox mRepeat;
        private android.widget.LinearLayout mPresetBox;
        private String mLastSent = null;
        private boolean mResumed = false;
        private int mShownProto = -1;

        private final Runnable mTick = new Runnable() {
            public void run() {
                if (!mResumed) {
                    return;
                }
                if (mRepeat != null && mRepeat.isChecked() && mLastSent != null) {
                    send(mLastSent, false);
                }
                updateStatus(null);
                refreshLog();
                mUi.postDelayed(this, 1000L);
            }
        };

        /** 0 = no profile/protocol, 1 = Raise 2E, 2 = Hiworld 5A A5, 3 = other. */
        private static int proto() {
            try {
                com.nwd.can.service.abs.AbsCanManager m = com.nwd.can.service.abs.AbsCanFactory.mCanManager;
                if (m == null || m.getCanProtocal() == null) {
                    return 0;
                }
                byte[] f = m.getCanProtocal().generateNullProtocal(1, (byte) 0);
                if (f[0] == 46) {
                    return 1;
                }
                if (f.length > 1 && f[0] == 90 && f[1] == -91) {
                    return 2;
                }
                return 3;
            } catch (Throwable t) {
                return 0;
            }
        }

        @Override
        protected void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            init(this);
            float dp = getResources().getDisplayMetrics().density;
            int pad = (int) (8 * dp);
            android.widget.LinearLayout root = new android.widget.LinearLayout(this);
            root.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            root.setPadding(pad, pad, pad, pad);
            root.setBackgroundColor(0xFF101010);

            android.widget.ScrollView leftScroll = new android.widget.ScrollView(this);
            android.widget.LinearLayout left = new android.widget.LinearLayout(this);
            left.setOrientation(android.widget.LinearLayout.VERTICAL);
            leftScroll.addView(left);
            root.addView(leftScroll, new android.widget.LinearLayout.LayoutParams(0, -1, 1f));

            mStatus = text(14, 0xFFFFFF00);
            left.addView(mStatus);
            android.widget.TextView hint = text(12, 0xFFAAAAAA);
            hint.setText("CMD e dados em hex; o app poe cabecalho, tamanho e checksum do protocolo ativo. "
                    + "Texto entre aspas vira ASCII. Ex.: E1 01 \"01  98.1\"");
            left.addView(hint);
            mInput = new android.widget.EditText(this);
            mInput.setSingleLine(true);
            mInput.setTextColor(0xFFFFFFFF);
            left.addView(mInput);
            android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            android.widget.Button sendBtn = new android.widget.Button(this);
            sendBtn.setText("Enviar");
            sendBtn.setOnClickListener(new android.view.View.OnClickListener() {
                public void onClick(android.view.View v) {
                    send(mInput.getText().toString(), true);
                }
            });
            row.addView(sendBtn);
            mRepeat = new android.widget.CheckBox(this);
            mRepeat.setText("Repetir a cada 1 s");
            mRepeat.setTextColor(0xFFFFFFFF);
            row.addView(mRepeat);
            left.addView(row);
            mPresetBox = new android.widget.LinearLayout(this);
            mPresetBox.setOrientation(android.widget.LinearLayout.VERTICAL);
            left.addView(mPresetBox);

            android.widget.ScrollView rightScroll = new android.widget.ScrollView(this);
            mLog = text(11, 0xFF80FF80);
            mLog.setTypeface(android.graphics.Typeface.MONOSPACE);
            rightScroll.addView(mLog);
            android.widget.LinearLayout.LayoutParams rp = new android.widget.LinearLayout.LayoutParams(0, -1, 1.3f);
            rp.leftMargin = pad;
            root.addView(rightScroll, rp);

            setContentView(root);
            updateStatus(null);
        }

        private android.widget.TextView text(int sp, int color) {
            android.widget.TextView t = new android.widget.TextView(this);
            t.setTextSize(sp);
            t.setTextColor(color);
            return t;
        }

        private void fillPresets(int p) {
            mShownProto = p;
            mPresetBox.removeAllViews();
            String[][] list = p == 1 ? PRESETS_RAISE : p == 2 ? PRESETS_HIWORLD : new String[0][];
            if (list.length > 0 && mInput.getText().length() == 0) {
                mInput.setText(list[0][1]);
            }
            for (final String[] e : list) {
                android.widget.Button btn = new android.widget.Button(this);
                btn.setAllCaps(false);
                btn.setText(e[0] + "   [" + e[1] + "]");
                btn.setOnClickListener(new android.view.View.OnClickListener() {
                    public void onClick(android.view.View v) {
                        mInput.setText(e[1]);
                        send(e[1], true);
                    }
                });
                mPresetBox.addView(btn);
            }
        }

        private String mExtra = null;

        private void updateStatus(String extra) {
            if (extra != null) {
                mExtra = extra;
            }
            int p = proto();
            if (p != mShownProto) {
                fillPresets(p);
            }
            com.nwd.can.service.abs.AbsCanManager m = com.nwd.can.service.abs.AbsCanFactory.mCanManager;
            String cls = m == null ? "nenhum" : m.getClass().getName().replace("com.nwd.can.service.impl.carcase.", "");
            String pn = p == 1 ? "Raise 2E" : p == 2 ? "Hiworld 5A A5" : p == 3 ? "outro" : "NAO conectado";
            mStatus.setText("Perfil: " + cls + "\nProtocolo: " + pn + (mExtra != null ? "\n" + mExtra : ""));
        }

        /** Parses "CMD b1 b2 \"text\" ..." into {cmd, data...}. */
        private static byte[] parse(String txt) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            int i = 0;
            int n = txt.length();
            while (i < n) {
                char ch = txt.charAt(i);
                if (ch == '"') {
                    int j = txt.indexOf('"', i + 1);
                    if (j < 0) {
                        throw new IllegalArgumentException("aspas");
                    }
                    for (int k = i + 1; k < j; k++) {
                        out.write(txt.charAt(k) & 0x7F);
                    }
                    i = j + 1;
                } else if (ch == ' ' || ch == ',' || ch == '\t') {
                    i++;
                } else {
                    int j = i;
                    while (j < n && " ,\t\"".indexOf(txt.charAt(j)) < 0) {
                        j++;
                    }
                    String t = txt.substring(i, j).replace("0x", "").replace("0X", "");
                    out.write(Integer.parseInt(t, 16) & 255);
                    i = j;
                }
            }
            byte[] r = out.toByteArray();
            if (r.length < 1 || r.length > 64) {
                throw new IllegalArgumentException("tamanho");
            }
            return r;
        }

        private void send(String txt, boolean fromUser) {
            byte[] all;
            try {
                all = parse(txt.trim());
            } catch (Throwable t) {
                updateStatus("Entrada invalida: '" + txt + "'");
                return;
            }
            com.nwd.can.service.abs.AbsCanManager m = com.nwd.can.service.abs.AbsCanFactory.mCanManager;
            com.nwd.can.service.abs.AbsCanProtocal pr = m != null ? m.getCanProtocal() : null;
            if (pr == null || m.getUart4CanBox() == null) {
                if (fromUser) {
                    log("TEST", "NOT SENT (no active profile/uart): " + txt);
                }
                updateStatus("Nao enviado: nenhum perfil CAN ativo");
                return;
            }
            int len = all.length - 1;
            // Hiworld fixed-size frames, zero padded like stock NWD honda/hiworld: E1 text line = mode + 12 chars,
            // E2/E3/E4 artist/album/title = 32 bytes, 94 navigation = 19 bytes, 98 media time = 16 bytes.
            if (proto() == 2) {
                int c = all[0] & 255;
                int fixed = c == 0xE1 ? 13 : (c >= 0xE2 && c <= 0xE4) ? 32 : c == 0x94 ? 19 : c == 0x98 ? 16 : 0;
                if (len < fixed) {
                    len = fixed;
                }
            }
            byte[] f = pr.generateNullProtocal(len, all[0]);
            System.arraycopy(all, 1, f, pr.getProtocalStartOffset(), all.length - 1);
            try {
                com.nwd.can.service.abs.AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(m.getUart4CanBox(), pr, f);
            } catch (Throwable t) {
                log("TEST", "send error " + t);
                updateStatus("Erro ao enviar: " + t);
                return;
            }
            mLastSent = txt;
            if (fromUser) {
                log("TEST", "sent " + hex(f) + "  (" + txt + ")");
                updateStatus("Enviado: " + hex(f));
            }
        }

        private void refreshLog() {
            if (sLogFile == null || !sLogFile.exists()) {
                mLog.setText("(sem log)");
                return;
            }
            java.io.RandomAccessFile raf = null;
            try {
                raf = new java.io.RandomAccessFile(sLogFile, "r");
                long len = raf.length();
                int n = (int) Math.min(len, 6000L);
                byte[] buf = new byte[n];
                raf.seek(len - n);
                raf.readFully(buf);
                String s = new String(buf, "UTF-8");
                int nl = s.indexOf('\n');
                if (len > n && nl >= 0) {
                    s = s.substring(nl + 1);
                }
                String[] lines = s.split("\n");
                StringBuilder sb = new StringBuilder();
                for (int i = lines.length - 1; i >= 0 && i >= lines.length - 60; i--) {
                    sb.append(lines[i]).append('\n'); // newest first
                }
                mLog.setText(sb.toString());
            } catch (Throwable t) {
                mLog.setText("(erro lendo log: " + t + ")");
            } finally {
                if (raf != null) {
                    try {
                        raf.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }

        @Override
        protected void onResume() {
            super.onResume();
            mResumed = true;
            updateStatus(null);
            mUi.removeCallbacks(mTick);
            mUi.post(mTick);
        }

        @Override
        protected void onPause() {
            mResumed = false;
            mUi.removeCallbacks(mTick);
            super.onPause();
        }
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
