package com.nwd.can.service.impl.manager.nwd;

import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import com.nwd.can.sdk.data.media.MediaInfo;
import com.nwd.can.sdk.util.ALog;
import com.nwd.can.service.abs.manager.ISourceManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MediaSessionWatcher {
    private static MediaSessionWatcher sInstance;
    private final Context mContext;
    private MediaSessionManager mSessionManager;
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final Map<MediaController, MediaController.Callback> mCallbacks = new HashMap<>();
    private String mLastTrack = "";
    private String mLastLoggedMedia = "";
    // P1/P4 state: last dispatched track (normalized package + title) and its fields.
    private String mFixPkg = null;
    private String mFixTitle = null;
    private String mFixArtist = "";
    private String mFixAlbum = "";
    // Diagnostics de-duplication (avoid synchronous log I/O on repeated identical events).
    private String mLastRxSig = "";
    private int mRxRepeat = 0;
    private String mLastFilterSig = "";
    private String mLastSkipSig = "";
    private boolean mStarted = false;
    private MediaController mActiveController;
    private final Runnable mProgressTicker = new Runnable() {
        @Override
        public void run() {
            tickProgress();
        }
    };

    public static synchronized MediaSessionWatcher getInstance(Context context) {
        if (sInstance == null) {
            if (context == null) {
                return null;
            }
            Context appCtx = context.getApplicationContext();
            sInstance = new MediaSessionWatcher(appCtx != null ? appCtx : context);
        }
        return sInstance;
    }

    public synchronized void resetLastTrack() {
        this.mLastTrack = "";
        this.mLastLoggedMedia = "";
        this.mFixPkg = null;
        this.mFixTitle = null;
        this.mFixArtist = "";
        this.mFixAlbum = "";
        CanMonitorLogger.hwReset();
    }

    public void onPowerWakeUp() {
        this.mMainHandler.post(new Runnable() {
            @Override
            public void run() {
                recheckActiveSession();
            }
        });
        this.mMainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                recheckActiveSession();
            }
        }, 450L);
    }

    public synchronized void recheckActiveSession() {
        try {
            CanSourceManager sm = CanSourceManager.getInstance(this.mContext);
            if (sm == null || sm.mPowerState == 0) {
                logFilter(0, "recheck", "", "power0");
                return;
            }
            if (sm.mSourceId == 21 || sm.mSourceId == -125 || sm.mSourceId == 7 || sm.mSourceId == 26 || sm.mSourceId == 1 || sm.mSourceId == 18) {
                logFilter(0, "recheck", "", "src" + sm.mSourceId);
                return;
            }
            MediaController ctrl = this.mActiveController;
            if (ctrl == null && this.mSessionManager != null) {
                List<MediaController> active = this.mSessionManager.getActiveSessions((ComponentName) null);
                if (active != null) {
                    for (MediaController c : active) {
                        if (c != null && isIgnoredPackage(c.getPackageName())) {
                            logFilter(0, "recheck", String.valueOf(c.getPackageName()), "ignored-pkg");
                        }
                        if (c != null && !isIgnoredPackage(c.getPackageName())) {
                            PlaybackState st = c.getPlaybackState();
                            if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                                ctrl = c;
                                this.mActiveController = c;
                                break;
                            }
                        }
                    }
                }
            }
            if (ctrl != null) {
                PlaybackState pb = ctrl.getPlaybackState();
                if (pb != null && pb.getState() == PlaybackState.STATE_PLAYING) {
                    if (sm.mSourceId != -128) {
                        this.mLastTrack = "";
                    }
                    processMetadata(ctrl, ctrl.getMetadata());
                    scheduleProgressTick();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private MediaSessionWatcher(Context context) {
        this.mContext = context;
    }

    public void start() {
        if (this.mStarted) {
            return;
        }
        CanMonitorLogger.init(this.mContext);
        try {
            this.mSessionManager = (MediaSessionManager) this.mContext.getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (this.mSessionManager == null) {
                ALog.print("MediaSessionWatcher: MediaSessionManager null");
                scheduleStartRetry("session-manager-null");
                return;
            }
            MediaSessionManager.OnActiveSessionsChangedListener listener = new MediaSessionManager.OnActiveSessionsChangedListener() {
                @Override
                public void onActiveSessionsChanged(List<MediaController> controllers) {
                    updateControllers(controllers);
                }
            };
            this.mSessionManager.addOnActiveSessionsChangedListener(listener, (ComponentName) null, this.mMainHandler);
            List<MediaController> active = this.mSessionManager.getActiveSessions((ComponentName) null);
            this.mStarted = true;
            updateControllers(active);
            ALog.print("MediaSessionWatcher: started successfully");
            if (this.mStartRetries > 0) {
                CanMonitorLogger.log("MEDIA_STATE", "seq=0 watcher started after retries=" + this.mStartRetries);
            }
        } catch (Throwable t) {
            ALog.print("MediaSessionWatcher start error: " + t.getMessage());
            scheduleStartRetry(t.getClass().getSimpleName());
        }
    }

    private int mStartRetries = 0;

    /** Early boot: MediaSessionManager or MEDIA_CONTENT_CONTROL may not be ready. Retry up to 10x, every 3 s. */
    private void scheduleStartRetry(String reason) {
        if (this.mStarted || this.mStartRetries >= 10) {
            if (!this.mStarted && this.mStartRetries == 10) {
                this.mStartRetries++; // log the give-up only once
                CanMonitorLogger.log("MEDIA_FILTER", "seq=0 ch=start reason=gave-up-after-10-retries last=" + reason);
            }
            return;
        }
        this.mStartRetries++;
        CanMonitorLogger.log("MEDIA_FILTER", "seq=0 ch=start reason=retry-" + this.mStartRetries + ":" + reason);
        this.mMainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                start();
            }
        }, 3000L);
    }

    private synchronized void updateControllers(List<MediaController> controllers) {
        for (Map.Entry<MediaController, MediaController.Callback> entry : this.mCallbacks.entrySet()) {
            try {
                entry.getKey().unregisterCallback(entry.getValue());
            } catch (Exception ignored) {
            }
        }
        this.mCallbacks.clear();

        // The app whose text is on the i-MID is no longer an active session (closed / swiped away).
        MediaController prevActive = this.mActiveController;
        if (prevActive != null) {
            boolean stillThere = false;
            if (controllers != null) {
                for (MediaController c : controllers) {
                    if (c != null && prevActive.getPackageName() != null && prevActive.getPackageName().equals(c.getPackageName())) {
                        stillThere = true;
                        break;
                    }
                }
            }
            if (!stillThere) {
                this.mActiveController = null;
                scheduleAppGone(prevActive.getPackageName(), "session-removed");
            }
        }

        if (controllers == null || controllers.isEmpty()) {
            this.mActiveController = null;
            return;
        }

        for (final MediaController controller : controllers) {
            if (controller == null) {
                continue;
            }
            String pkg = controller.getPackageName();
            if (isIgnoredPackage(pkg)) {
                logFilter(0, "controllers", String.valueOf(pkg), "ignored-pkg");
                continue;
            }

            MediaController.Callback cb = new MediaController.Callback() {
                @Override
                public void onMetadataChanged(MediaMetadata metadata) {
                    try {
                        PlaybackState st = controller.getPlaybackState();
                        boolean isPlaying = (st != null && st.getState() == PlaybackState.STATE_PLAYING);
                        if (isPlaying) {
                            mActiveController = controller;
                            processMetadata(controller, metadata);
                        } else if (controller == mActiveController && st != null
                                && st.getState() != PlaybackState.STATE_PAUSED
                                && st.getState() != PlaybackState.STATE_STOPPED
                                && st.getState() != PlaybackState.STATE_NONE) {
                            CanSourceManager sm = CanSourceManager.getInstance(mContext);
                            if (sm != null && (sm.mSourceId == -128 || sm.mSourceId == -127)) {
                                processMetadata(controller, metadata);
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }

                @Override
                public void onPlaybackStateChanged(PlaybackState state) {
                    try {
                        if (state != null && state.getState() == PlaybackState.STATE_PLAYING) {
                            cancelAppGone();
                            mActiveController = controller;
                            processMetadata(controller, controller.getMetadata());
                            scheduleProgressTick();
                        } else if (state != null && controller == mActiveController
                                && (state.getState() == PlaybackState.STATE_STOPPED
                                    || state.getState() == PlaybackState.STATE_NONE
                                    || state.getState() == PlaybackState.STATE_ERROR)) {
                            // PAUSED keeps the text; STOPPED/NONE/ERROR for 3 s = the app was closed.
                            scheduleAppGone(controller.getPackageName(), "state-" + state.getState());
                        }
                    } catch (Throwable ignored) {
                    }
                }

                @Override
                public void onSessionDestroyed() {
                    try {
                        if (controller == mActiveController) {
                            mActiveController = null;
                            scheduleAppGone(controller.getPackageName(), "session-destroyed");
                        }
                    } catch (Throwable ignored) {
                    }
                }
            };
            try {
                controller.registerCallback(cb, this.mMainHandler);
                this.mCallbacks.put(controller, cb);
                PlaybackState pbState = controller.getPlaybackState();
                if (pbState != null && pbState.getState() == PlaybackState.STATE_PLAYING) {
                    this.mActiveController = controller;
                    processMetadata(controller, controller.getMetadata());
                    scheduleProgressTick();
                }
            } catch (Exception e) {
                ALog.print("MediaSessionWatcher register cb error: " + e.getMessage());
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------
    // Music app closed -> i-MID shows USB with no data (CB 2/3/4/5 blank), and the dedup state is forgotten so the
    // first song after the app comes back is sent (before, the same track was dropped as "dedup-track" until the
    // user skipped to the next one).
    // ---------------------------------------------------------------------------------------------------------
    private static final long APP_GONE_DEBOUNCE_MS = 3000L;
    private String mGonePkg = null;
    private String mGoneWhy = "";
    private final Runnable mAppGoneRunnable = new Runnable() {
        @Override
        public void run() {
            onMediaAppGone(mGonePkg, mGoneWhy);
        }
    };

    private void scheduleAppGone(String pkg, String why) {
        if (pkg == null || isIgnoredPackage(pkg) || CanSourceManager.isTunerPackage(pkg)) {
            return;
        }
        this.mGonePkg = pkg;
        this.mGoneWhy = why;
        this.mMainHandler.removeCallbacks(this.mAppGoneRunnable);
        this.mMainHandler.postDelayed(this.mAppGoneRunnable, APP_GONE_DEBOUNCE_MS);
    }

    private void cancelAppGone() {
        this.mMainHandler.removeCallbacks(this.mAppGoneRunnable);
    }

    private synchronized void onMediaAppGone(String pkg, String why) {
        try {
            if (pkg == null) {
                return;
            }
            // Something is playing again (same or another app): nothing to clear.
            MediaController cur = this.mActiveController;
            if (cur != null) {
                PlaybackState st = cur.getPlaybackState();
                if (st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    return;
                }
            }
            String norm = normalizePkg(pkg);
            boolean wasOnScreen = norm.equals(this.mFixPkg);
            resetLastTrack();
            this.mMainHandler.removeCallbacks(this.mProgressTicker);
            if (cur != null && pkg.equals(cur.getPackageName())) {
                this.mActiveController = null;
            }
            CanSourceManager sm = CanSourceManager.getInstance(this.mContext);
            if (!wasOnScreen || sm == null || sm.mPowerState == 0 || sm.mSourceId != -128 || !sm.mMediaFromSession
                    || sm.isCallActive() || sm.mSourceChangeListener == null) {
                CanMonitorLogger.log("MEDIA_STATE", "seq=0 app-gone pkg=" + pkg + " why=" + why + " dedup-reset (no blank: onScreen="
                        + wasOnScreen + " src=" + (sm != null ? sm.mSourceId : 0) + ")");
                return;
            }
            MediaInfo mi = sm.mMediaInfo;
            if (mi == null) {
                return;
            }
            mi.setMediaName("");
            mi.setMediaArtist("");
            mi.setMediaAlbum("");
            mi.setDuration(0L);
            mi.setCurPosition(0L);
            CanMonitorLogger.log("MEDIA_STATE", "seq=0 app-gone pkg=" + pkg + " why=" + why + " -> USB no data (blank ID3)");
            CanMonitorLogger.sSeqFresh = false;
            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(sm.mSourceChangeListener)) {
                try {
                    listener.onCanSourceChange(-128, mi);
                } catch (Exception ignored) {
                }
            }
        } catch (Throwable t) {
            CanMonitorLogger.log("MEDIA_FILTER", "seq=0 ch=app-gone reason=exception:" + t.getClass().getSimpleName());
        }
    }

    private boolean isIgnoredPackage(String pkg) {
        if (pkg == null) {
            return true;
        }
        return pkg.contains("waze") || pkg.contains("maps") || pkg.contains("google.android.apps.nav") || pkg.contains("sygic") || pkg.contains("telenav.launcher");
    }

    private void scheduleProgressTick() {
        this.mMainHandler.removeCallbacks(this.mProgressTicker);
        this.mMainHandler.postDelayed(this.mProgressTicker, 1000L);
    }

    private void tickProgress() {
        try {
            MediaController ctrl = this.mActiveController;
            if (ctrl == null) {
                return;
            }
            PlaybackState pb = ctrl.getPlaybackState();
            if (pb == null || pb.getState() != PlaybackState.STATE_PLAYING) {
                return;
            }
            CanSourceManager sm = CanSourceManager.getInstance(this.mContext);
            if (sm == null || sm.mPowerState == 0 || sm.mSourceId != -128 || sm.mMediaInfo == null) {
                scheduleProgressTick();
                return;
            }
            long posMs = pb.getPosition();
            long updateTime = pb.getLastPositionUpdateTime();
            if (updateTime > 0) {
                long delta = SystemClock.elapsedRealtime() - updateTime;
                if (delta > 0) {
                    posMs += (long) (delta * pb.getPlaybackSpeed());
                }
            }
            if (posMs < 0) {
                posMs = 0;
            }
            int totalSec = (int) (posMs / 1000L);
            int min = Math.min(totalSec / 60, 99);
            int sec = totalSec % 60;
            if (sm.mMediaInfo.getCurMinute() != min || sm.mMediaInfo.getCurSecond() != sec) {
                sm.mMediaInfo.setCurPosition(posMs);
                if (sm.mSourceChangeListener != null) {
                    for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(sm.mSourceChangeListener)) {
                        try {
                            listener.onCanSourceChange(-128, sm.mMediaInfo);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }
            scheduleProgressTick();
        } catch (Throwable ignored) {
        }
    }

    public synchronized void processMetadata(MediaController controller, MediaMetadata metadata) {
        // Tuner apps (NavRadio+, NWD radio) play the head unit's FM/AM: their session means Radio (4), never USB (-128).
        String tunerPkg = controller != null ? controller.getPackageName() : null;
        if (CanSourceManager.isTunerPackage(tunerPkg)) {
            try {
                PlaybackState st = controller.getPlaybackState();
                CanSourceManager sm = CanSourceManager.getInstance(this.mContext);
                if (sm != null && st != null && st.getState() == PlaybackState.STATE_PLAYING) {
                    if (sm.mSourceId == 21 || sm.mSourceId == -125) {
                        logFilter(0, "session", tunerPkg, "tuner-src" + sm.mSourceId);
                    } else {
                        logFilter(0, "session", tunerPkg, "tuner-app->radio");
                        sm.selectRadioFromTunerApp(tunerPkg);
                    }
                }
            } catch (Throwable ignored) {
            }
            return;
        }
        if (metadata == null) {
            return;
        }
        int seq = CanMonitorLogger.nextSeq();
        String pkg = "";
        try {
            pkg = controller != null ? controller.getPackageName() : "";
            if (isIgnoredPackage(pkg)) {
                logFilter(seq, "session", pkg, "ignored-pkg");
                return;
            }

            String title  = metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
            String artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST);
            String album  = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM);
            long duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION);

            // Fallback 1: use display description fields (used by YouTube, Podcasts, etc.)
            if (title == null || title.trim().isEmpty()) {
                CharSequence displayTitle = metadata.getDescription().getTitle();
                if (displayTitle != null && displayTitle.toString().trim().length() > 0) {
                    title = displayTitle.toString().trim();
                }
            }
            // Fallback 2: DISPLAY_TITLE key (YouTube Music uses this)
            if (title == null || title.trim().isEmpty()) {
                String dt = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
                if (dt != null && dt.trim().length() > 0) {
                    title = dt.trim();
                }
            }
            // Fallback 3: DISPLAY_SUBTITLE as artist (YouTube uses subtitle for artist/channel)
            if (artist == null || artist.trim().isEmpty()) {
                String ds = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
                if (ds != null && ds.trim().length() > 0) {
                    artist = ds.trim();
                }
            }
            if (artist == null || artist.trim().isEmpty()) {
                CharSequence displaySub = metadata.getDescription().getSubtitle();
                if (displaySub != null && displaySub.toString().trim().length() > 0) {
                    artist = displaySub.toString().trim();
                }
            }

            if (artist == null || artist.trim().isEmpty()) {
                String aa = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
                if (aa != null && aa.trim().length() > 0) {
                    artist = aa.trim();
                }
            }
            if (artist == null || artist.trim().isEmpty()) {
                String au = metadata.getString(MediaMetadata.METADATA_KEY_AUTHOR);
                if (au != null && au.trim().length() > 0) {
                    artist = au.trim();
                }
            }

            int state = -1;
            try {
                PlaybackState pbs = controller != null ? controller.getPlaybackState() : null;
                if (pbs != null) {
                    state = pbs.getState();
                }
            } catch (Throwable ignored) {
            }
            logRx(seq, "session", pkg, state, title, artist, album);

            if (title == null || title.trim().isEmpty()) {
                String skipSig = pkg + "|" + artist + "|" + album;
                if (!skipSig.equals(this.mLastSkipSig)) {
                    this.mLastSkipSig = skipSig;
                    CanMonitorLogger.log("MEDIA_SKIP", "pkg=" + pkg + " artist=" + artist + " album=" + album);
                }
                logFilter(seq, "session", pkg, "title-empty");
                return;
            }

            String cleanTitle = title.trim();
            String cleanArtist = artist != null ? artist.trim() : "";
            String cleanAlbum = album != null ? album.trim() : "";
            if (pkg != null && pkg.contains("bluetooth") && ("Not Provided".equalsIgnoreCase(cleanTitle) || "Unavailable".equalsIgnoreCase(cleanTitle))) {
                logFilter(seq, "session", pkg, "bt-placeholder");
                return;
            }

            String logSig = pkg + "|" + cleanTitle + "|" + cleanArtist + "|" + cleanAlbum;
            if (!logSig.equals(this.mLastLoggedMedia)) {
                this.mLastLoggedMedia = logSig;
                CanMonitorLogger.log("MEDIA", "pkg=" + pkg + " title=" + cleanTitle + " artist=" + cleanArtist + " album=" + cleanAlbum);
            }
            // Include package name in dispatch so same song from different apps is dispatched
            dispatchInternal(seq, "session", pkg, cleanTitle, cleanArtist, cleanAlbum, duration);
        } catch (Throwable t) {
            CanMonitorLogger.log("MEDIA_FILTER", "seq=" + seq + " ch=session pkg=" + pkg + " reason=exception:" + t.getClass().getSimpleName());
        }
    }

    private void logRx(int seq, String ch, String pkg, int state, String title, String artist, String album) {
        String sig = ch + "|" + pkg + "|" + state + "|" + CanMonitorLogger.tag(title) + "|" + CanMonitorLogger.tag(artist) + "|" + CanMonitorLogger.tag(album);
        if (sig.equals(this.mLastRxSig)) {
            this.mRxRepeat++;
            return;
        }
        this.mLastRxSig = sig;
        CanMonitorLogger.log("MEDIA_RX", "seq=" + seq + " ch=" + ch + " pkg=" + pkg + " pbState=" + state
                + " t=" + CanMonitorLogger.tag(title) + " a=" + CanMonitorLogger.tag(artist) + " al=" + CanMonitorLogger.tag(album)
                + " identicalBefore=" + this.mRxRepeat);
        this.mRxRepeat = 0;
    }

    private void logFilter(int seq, String ch, String pkg, String reason) {
        String sig = ch + "|" + pkg + "|" + reason;
        if (sig.equals(this.mLastFilterSig)) {
            return;
        }
        this.mLastFilterSig = sig;
        CanMonitorLogger.log("MEDIA_FILTER", "seq=" + seq + " ch=" + ch + " pkg=" + pkg + " reason=" + reason);
    }

    /** "com.spotify.music.metadatachanged" -> "com.spotify.music" so session and broadcast share one dedup key (P4). */
    static String normalizePkg(String pkg) {
        if (pkg == null) {
            return "";
        }
        String[] suffixes = {".metadatachanged", ".playbackstatechanged", ".playstatechanged"};
        for (String suffix : suffixes) {
            if (pkg.endsWith(suffix)) {
                return pkg.substring(0, pkg.length() - suffix.length());
            }
        }
        return pkg;
    }

    private static boolean isNonMediaSource(int src) {
        return src == 4 || src == 7 || src == 20 || src == 26 || src == 1 || src == 18;
    }

    /** Public entry used by the broadcast receivers in CanSourceManager (signature unchanged). */
    public void dispatchMediaInfo(String pkg, String title, String artist, String album, long durationMs) {
        int seq = CanMonitorLogger.nextSeq();
        logRx(seq, "broadcast", pkg != null ? pkg : "", -1, title, artist, album);
        dispatchInternal(seq, "broadcast", pkg, title, artist, album, durationMs);
    }

    private void dispatchInternal(int seq, String ch, String pkg, String title, String artist, String album, long durationMs) {
        CanSourceManager sm = CanSourceManager.getInstance(this.mContext);
        if (sm == null) {
            return;
        }
        String safePkg = pkg != null ? pkg : "";
        if (sm.mPowerState == 0) {
            logFilter(seq, ch, safePkg, "power0");
            return;
        }
        if (sm.mSourceId == 21 || sm.mSourceId == -125) {
            logFilter(seq, ch, safePkg, "src" + sm.mSourceId);
            return;
        }
        if (sm.isCallActive()) {
            // Not remembered as dispatched: re-evaluated after the call (recheck / next metadata).
            logFilter(seq, ch, safePkg, "bt-call-active");
            return;
        }
        if (isNonMediaSource(sm.mSourceId) && CanMonitorLogger.noHijackEnabled()) {
            logFilter(seq, ch, safePkg, "nohijack-src" + sm.mSourceId);
            return;
        }
        String safeTitle = title != null ? title : "";
        String safeArtist = artist != null ? artist : "";
        String safeAlbum = album != null ? album : "";
        boolean fix = CanMonitorLogger.mediaFixEnabled();
        String keyPkg = fix ? normalizePkg(safePkg) : safePkg;
        boolean merged = false;
        // P1: same track (same normalized package + title) arriving with an empty field must not erase the
        // value already known (partial / late metadata, broadcast without album, etc.).
        if (fix && keyPkg.equals(this.mFixPkg) && safeTitle.equals(this.mFixTitle)) {
            if (safeArtist.isEmpty() && !this.mFixArtist.isEmpty()) {
                safeArtist = this.mFixArtist;
                merged = true;
            }
            if (safeAlbum.isEmpty() && !this.mFixAlbum.isEmpty()) {
                safeAlbum = this.mFixAlbum;
                merged = true;
            }
        }
        // Dedup key includes package, title, artist, and album
        String key = keyPkg + "|" + safeTitle + "|" + safeArtist + "|" + safeAlbum;
        if (key.equals(this.mLastTrack)) {
            logFilter(seq, ch, safePkg, merged ? "dedup-track(merged)" : "dedup-track");
            return;
        }
        if (sm.mSourceChangeListener == null || sm.mSourceChangeListener.isEmpty()) {
            // CAN manager not registered yet (boot/wake): do not remember the track, or it would be dedup'ed forever.
            logFilter(seq, ch, safePkg, "no-listener");
            return;
        }
        cancelAppGone();
        this.mLastTrack = key;
        this.mFixPkg = keyPkg;
        this.mFixTitle = safeTitle;
        this.mFixArtist = safeArtist;
        this.mFixAlbum = safeAlbum;

        ALog.print("MediaSessionWatcher dispatch: " + key);

        int prevSource = sm.mSourceId;
        MediaInfo mi = sm.mMediaInfo;
        if (mi == null) {
            mi = new MediaInfo();
            sm.mMediaInfo = mi;
        }
        mi.setMediaName(safeTitle);
        mi.setMediaArtist(safeArtist);
        mi.setMediaAlbum(safeAlbum);
        mi.setDuration(durationMs);
        mi.setTotalNum(1);
        mi.setCurNum(1);
        mi.setCurPosition(0L);
        mi.setMediaSource(0);
        mi.setAppId(0);
        sm.mMediaFromSession = true;

        sm.mSourceId = -128; // Mode USB
        CanMonitorLogger.log("MEDIA_STATE", "seq=" + seq + " ch=" + ch + " srcBefore=" + prevSource + " srcNow=-128"
                + (prevSource != -128 ? " TAKEOVER" : "") + (merged ? " merged-fields" : "")
                + " t=" + CanMonitorLogger.tag(safeTitle) + " a=" + CanMonitorLogger.tag(safeArtist) + " al=" + CanMonitorLogger.tag(safeAlbum));
        CanMonitorLogger.sCurMediaSeq = seq;
        CanMonitorLogger.sSeqFresh = true;

        if (sm.mSourceChangeListener != null) {
            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(sm.mSourceChangeListener)) {
                try {
                    listener.onCanSourceChange(-128, mi);
                } catch (Exception e) {
                    ALog.print("dispatchMediaInfo error: " + e.getMessage());
                }
            }
        }
        CanMonitorLogger.sSeqFresh = false;
    }
}
