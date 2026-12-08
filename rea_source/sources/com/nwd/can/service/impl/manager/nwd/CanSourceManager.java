package com.nwd.can.service.impl.manager.nwd;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Parcelable;
import android.os.SystemClock;
import android.text.TextUtils;
import com.android.tools.r8.GeneratedOutlineSupport;
import com.bt.BTDefine;
import com.nwd.can.sdk.data.define.CanDefine;
import com.nwd.can.sdk.data.media.BtInfo;
import com.nwd.can.sdk.data.media.MediaInfo;
import com.nwd.can.sdk.data.media.RadioInfo;
import com.nwd.can.sdk.util.ALog;
import com.nwd.can.service.abs.manager.ISourceManager;
import com.nwd.can.service.conts.CanSourceConstant;
import com.nwd.can.service.impl.manager.nwd.CanBtStatusManager;
import com.nwd.kernel.source.SettingTableKey;
import com.nwd.kernel.source.SourceConstant;
import com.nwd.kernel.source.data.SourceItem;
import com.nwd.kernel.source.rule.KeyRuleConstant;
import com.nwd.kernel.utils.KernelConstant;
import com.nwd.radio.service.RadioConstant;
import com.nwd.radio.service.data.Frequency;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/* loaded from: classes2.dex */
public class CanSourceManager implements ISourceManager {
    public static CanSourceManager instance;
    public static boolean mAlwaysMusic;
    public CanBtStatusManager mCanBtStatusManager;
    public ISourceManager.ICanCarPlayerControlListener mCarPlayerControlChangeListener;
    public Context mContext;
    public ISourceManager.IAppPackageListener mIAppPackageListener;
    public ISourceManager.IKernelInitCompletedListener mKernelInitCompletedListener;
    public List<ISourceManager.ICanSourceChangeListener> mSourceChangeListener;
    public int mSourceId = -1;
    public int mAppId = -1;
    public MediaInfo mMediaInfo = new MediaInfo();
    /** True while mMediaInfo holds data dispatched by MediaSessionWatcher (Spotify/YouTube/...). */
    public boolean mMediaFromSession = false;
    public BtInfo mBtInfo = new BtInfo();
    public RadioInfo mRadio = new RadioInfo();
    public int mPowerState = 1;
    public BroadcastReceiver mCarPlayerControlReceiver = new BroadcastReceiver() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.1
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            try {
                String action = intent.getAction();
                ALog.print("mCarPlayerControlReceiver-->action:" + action);
                if (!CanDefine.ACTION_CAR_CONTROL_KEY.equals(action)) {
                    if (CanDefine.ACTION_CAR_PLAYBACK_MODEL.equals(action) && CanSourceManager.this.mCarPlayerControlChangeListener != null) {
                        byte byteExtra = intent.getByteExtra(CanDefine.EXTRA_CAR_PLAYBACK_MODEL, (byte) 0);
                        GeneratedOutlineSupport.outline85("mCarPlayerControlReceiver-->playbackModel:", byteExtra);
                        CanSourceManager.this.mCarPlayerControlChangeListener.onCanCarPlayerModelChange(byteExtra);
                        return;
                    }
                    return;
                }
                byte byteExtra2 = intent.getByteExtra(CanDefine.EXTRA_CAR_CONTROL_KEY_KEYCODE, (byte) 0);
                byte byteExtra3 = intent.getByteExtra(CanDefine.EXTRA_CAR_CONTROL_KEY_STATUS, (byte) 0);
                ALog.print("mCarPlayerControlReceiver-->keyCode:" + ((int) byteExtra2) + ",keyStatus:" + ((int) byteExtra3));
                if (CanSourceManager.this.mCarPlayerControlChangeListener != null) {
                    CanSourceManager.this.mCarPlayerControlChangeListener.onCanCarPlayerKeyClick(byteExtra2, byteExtra3);
                }
            } catch (Exception ignored) {
            }
        }
    };
    public BroadcastReceiver mAppInOutReceiver = new BroadcastReceiver() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.2
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            try {
                String action = intent.getAction();
                ALog.print("action = " + action);
                if (CanDefine.ACTION_START_APP_TO_CAN_4ORIGINAL.equals(action)) {
                    if (CanSourceManager.this.mSourceChangeListener == null || CanSourceManager.this.mPowerState == 0) {
                        return;
                    }
                    int intExtra = intent.getIntExtra(CanDefine.EXTRA_ORIGINAL_APP_ID, 32);
                    CanSourceManager.this.notifySourceChange(intExtra);
                    return;
                }
                if (KernelConstant.ACTION_CHANGE_SOURCE.equals(action)) {
                    int i = CanSourceManager.this.mSourceId;
                    byte byteExtra = intent.getByteExtra(KernelConstant.EXTRA_SOURCE_ID, (byte) 0);
                    ALog.print("lastSourceID = " + i + " sourceId = " + ((int) byteExtra));
                    if (byteExtra != 0) {
                        CanSourceManager.this.mSourceId = byteExtra;
                    } else if (CanSourceManager.this.mAppId == 2 || CanSourceManager.this.mAppId == 237 || CanSourceManager.this.mAppId == 239) {
                        CanSourceManager.this.mSourceId = -128;
                    } else if (CanSourceManager.this.mAppId == 3 || CanSourceManager.this.mAppId == 238) {
                        CanSourceManager.this.mSourceId = -127;
                    } else if (CanSourceManager.this.mAppId == 10) {
                        CanSourceManager.this.mSourceId = -125;
                    } else if (CanSourceManager.this.mAppId == 15) {
                        CanSourceManager.this.mSourceId = 21;
                    } else if (CanSourceManager.this.mAppId == 9 || CanSourceManager.this.mAppId == 229) {
                        CanSourceManager.this.mSourceId = 7;
                    } else if (CanSourceManager.this.mAppId == 31) {
                        CanSourceManager.this.mSourceId = 26;
                    } else if (CanSourceManager.this.mAppId == 5) {
                        CanSourceManager.this.mSourceId = 1;
                    } else {
                        CanSourceManager.this.mSourceId = byteExtra;
                    }
                    if (i == CanSourceManager.this.mSourceId) {
                        return;
                    }
                    CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    return;
                }
                if (KernelConstant.ACTION_APP_IN_OUT.equals(action)) {
                    int i2 = CanSourceManager.this.mSourceId;
                    CanSourceManager.this.mAppId = intent.getIntExtra(KernelConstant.EXTRA_APPID, 0);
                    if (CanSourceManager.this.mAppId == 2 || CanSourceManager.this.mAppId == 237 || CanSourceManager.this.mAppId == 239) {
                        CanSourceManager.this.mSourceId = -128;
                    } else if (CanSourceManager.this.mAppId == 3 || CanSourceManager.this.mAppId == 238) {
                        CanSourceManager.this.mSourceId = -127;
                    } else if (CanSourceManager.this.mAppId == 10) {
                        if (CanSourceManager.this.mSourceId == 0) {
                            CanSourceManager.this.mSourceId = -125;
                        }
                    } else if (CanSourceManager.this.mAppId == 15) {
                        CanSourceManager.this.mSourceId = 21;
                    } else if (CanSourceManager.this.mAppId == 9) {
                        CanSourceManager.this.mSourceId = 7;
                    } else if (CanSourceManager.this.mAppId == 31) {
                        CanSourceManager.this.mSourceId = 26;
                    } else if (CanSourceManager.this.mAppId == 5) {
                        CanSourceManager.this.mSourceId = 1;
                    } else if (CanSourceManager.this.mAppId == 231) {
                        CanSourceManager.this.mSourceId = 18;
                    } else if (CanSourceManager.this.mAppId == 235) {
                        CanSourceManager.this.mSourceId = 14;
                    } else if (CanSourceManager.this.mAppId == 254) {
                        CanSourceManager.this.mSourceId = 0;
                    } else if (CanSourceManager.this.mAppId == 229) {
                        CanSourceManager.this.mSourceId = 20;
                    } else if (CanSourceManager.this.mAppId == 1) {
                        CanSourceManager.this.mSourceId = 32;
                    }
                    StringBuilder outline44 = GeneratedOutlineSupport.outline44("ACTION_APP_IN_OUT lastSource=", i2, ",curSource=");
                    outline44.append(CanSourceManager.this.mSourceId);
                    outline44.append(",mAppId=");
                    outline44.append(CanSourceManager.this.mAppId);
                    ALog.print(outline44.toString());
                    CanMonitorLogger.log("APP_SRC", "appId=" + CanSourceManager.this.mAppId + " src=" + CanSourceManager.this.mSourceId + " prev=" + i2);
                    if (i2 == CanSourceManager.this.mSourceId) {
                        return;
                    }
                    CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    return;
                }
                if ("com.nwd.action.ACTION_START_NWD_ACTIVITY".equals(action) || KernelConstant.ACTION_APP_START_ACTIVITY.equals(action)) {
                    int i3 = CanSourceManager.this.mSourceId;
                    String stringExtra = intent.getStringExtra("extra_package_name");
                    String stringValue = CanSourceManager.this.mContext != null
                            ? SettingTableKey.getStringValue(CanSourceManager.this.mContext.getContentResolver(), SettingTableKey.PublicSettingTable.GPS_PACKAGE_NAME)
                            : null;
                    if (stringValue != null && stringExtra != null && stringValue.equals(stringExtra)) {
                        CanSourceManager.this.mSourceId = 32;
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    }
                    if (stringExtra != null && (SourceConstant.PACKAGE_MUSIC.equals(stringExtra) || "cn.kuwo.kwmusiccar".equals(stringExtra))) {
                        CanSourceManager.this.mSourceId = -128;
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    } else if (stringExtra != null && SourceConstant.PACKAGE_VIDEO.equals(stringExtra)) {
                        CanSourceManager.this.mSourceId = -127;
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    } else if (stringExtra != null && SourceConstant.PACKAGE_BT_MUISC.equals(stringExtra)) {
                        CanSourceManager.this.mSourceId = 21;
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    } else if (stringExtra != null && SourceConstant.PACKAGE_AUX.equals(stringExtra)) {
                        CanSourceManager.this.mSourceId = 7;
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    } else if (stringExtra != null && SourceConstant.PACKAGE_AUX_REAR.equals(stringExtra)) {
                        CanSourceManager.this.mSourceId = 26;
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    } else if (stringExtra != null && SourceConstant.PACKAGE_DVD.equals(stringExtra)) {
                        CanSourceManager.this.mSourceId = 1;
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    } else if (stringExtra != null && stringExtra.startsWith("com.navimods.radio")) {
                        // Third-party tuner app opened (no NWD app id): treat as Radio.
                        CanSourceManager.this.selectRadioFromTunerApp(stringExtra);
                    }
                    if (CanSourceManager.this.mIAppPackageListener != null && !TextUtils.isEmpty(stringExtra)) {
                        CanSourceManager.this.mIAppPackageListener.onAppPackageChange(stringExtra);
                    }
                    CanMonitorLogger.log("APP_START", "pkg=" + stringExtra + " src=" + CanSourceManager.this.mSourceId + " prev=" + i3);
                    ALog.print("ACTION_APP_START_ACTIVITY startPackge= " + stringExtra + " , Navi =" + stringValue + ",  lastSource=" + i3 + ",curSource=" + CanSourceManager.this.mSourceId + ",mAppId=" + CanSourceManager.this.mAppId);
                }
            } catch (Exception ignored) {
            }
        }
    };
    public BroadcastReceiver mMediaSourceInOutReceiver = new BroadcastReceiver() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.3
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            try {
                if (CanDefine.ACTION_SEND_APP_MEDIA_SOURCE_IN_OUT.equals(intent.getAction())) {
                    int i = CanSourceManager.this.mSourceId;
                    int intExtra = intent.getIntExtra(CanDefine.EXTRA_MEDIA_APP_ID, -1);
                    if (intent.getIntExtra(CanDefine.EXTRA_MEDIA_APP_SRC_INOUT, 1) == 1) {
                        if (intExtra == 0 && CanSourceManager.this.mSourceId == -128) {
                            CanSourceManager.this.mSourceId = 0;
                        } else if (intExtra == 1 && CanSourceManager.this.mSourceId == -127) {
                            CanSourceManager.this.mSourceId = 0;
                        } else if (intExtra == 3 && CanSourceManager.this.mSourceId == 21) {
                            CanSourceManager.this.mSourceId = 0;
                            CanSourceManager.this.mAppId = 255;
                        }
                    }
                    if (i == CanSourceManager.this.mSourceId) {
                        return;
                    }
                    CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                }
            } catch (Exception ignored) {
            }
        }
    };
    public BroadcastReceiver mMcuPowerReceiver = new BroadcastReceiver() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.4
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            try {
                String action = intent.getAction();
                ALog.print("action = " + action);
                int nextState = -1;
                boolean forceResync = false;
                if (KernelConstant.ACTION_MCU_STATE_CHANGE.equals(action)) {
                    // Stock: this is the ONLY broadcast that turns the CAN side off/on.
                    nextState = intent.getByteExtra(KernelConstant.EXTRA_MCU_STATE, (byte) 1) != 1 ? 0 : 1;
                } else if (KernelConstant.ACTION_OS_WAKE_UP.equals(action)) {
                    // Can only switch ON (and re-sync the i-MID); never off.
                    nextState = 1;
                    forceResync = true;
                }
                // ACTION_OS_SLEEP / ACTION_MCU_POWER_OFF are NOT power-off for the CAN side (stock never listened to them).
                // Treating them as off left mPowerState=0 with no matching "on" broadcast at the next start: i-MID showed
                // "audio off" (C0 00 00) and USB/radio/Spotify were all dropped until the physical power key was cycled.
                CanMonitorLogger.log("POWER", "action=" + action + " next=" + nextState + " cur=" + CanSourceManager.this.mPowerState);
                if (nextState != -1) {
                    int i = nextState;
                    if (CanSourceManager.this.mPowerState != i || (forceResync && i == 1)) {
                        CanSourceManager.this.mPowerState = i;
                        android.os.Handler ph = sPowerHandler;
                        if (ph != null) {
                            try {
                                ph.obtainMessage(MSG_FYT_ACC, i, 0).sendToTarget();
                            } catch (Throwable ignored) {
                            }
                        }
                        if (CanSourceManager.this.mPowerState == 0) {
                            MediaSessionWatcher watcher = MediaSessionWatcher.getInstance(CanSourceManager.this.mContext);
                            if (watcher != null) {
                                watcher.resetLastTrack();
                            }
                            if (CanSourceManager.this.mSourceChangeListener != null) {
                                for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                                    try {
                                        listener.onCanSourceChange(255);
                                    } catch (Exception ignored) {
                                    }
                                }
                            }
                            return;
                        }
                        if (CanSourceManager.this.mSourceChangeListener == null) {
                            return;
                        }
                        if (CanSourceManager.this.mBtInfo.getmBtState() >= 2) {
                            for (ISourceManager.ICanSourceChangeListener iCanSourceChangeListener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                                try {
                                    iCanSourceChangeListener.onCanSourceChange(-125);
                                } catch (Exception ignored) {
                                }
                                try {
                                    iCanSourceChangeListener.onCanSourceChange(-125, CanSourceManager.this.mBtInfo);
                                } catch (Exception ignored) {
                                }
                            }
                            return;
                        }
                        for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                            try {
                                listener.onCanSourceChange(CanSourceManager.this.mSourceId);
                            } catch (Exception ignored) {
                            }
                        }
                        if (CanSourceManager.this.isCurrentSource(4)) {
                            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                                try {
                                    listener.onCanSourceChange(4, CanSourceManager.this.mRadio);
                                } catch (Exception ignored) {
                                }
                            }
                        } else if (CanSourceManager.this.isCurrentSource(-125)) {
                            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                                try {
                                    listener.onCanSourceChange(-125, CanSourceManager.this.mBtInfo);
                                } catch (Exception ignored) {
                                }
                            }
                        } else if (CanSourceManager.hasMediaInfoSrcToCan(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo.getTotalNum(), CanSourceManager.this.mMediaInfo.getAppId())) {
                            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                                try {
                                    listener.onCanSourceChange(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo);
                                } catch (Exception ignored) {
                                }
                            }
                        }
                        MediaSessionWatcher wakeWatcher = MediaSessionWatcher.getInstance(CanSourceManager.this.mContext);
                        if (wakeWatcher != null) {
                            wakeWatcher.onPowerWakeUp();
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
    };
    public BroadcastReceiver mRadioFrequenceReceiver = new BroadcastReceiver() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.5
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            try {
                Frequency frequency;
                String action = intent.getAction();
                ALog.print("action = " + action);
                if (!RadioConstant.ACTION_SEND_RADIO_FREQUENCE.equals(action) || (frequency = (Frequency) intent.getParcelableExtra(RadioConstant.EXTRA_RADIO_FREQUENCE)) == null) {
                    return;
                }
                int intExtra = intent.getIntExtra(RadioConstant.EXTRA_RADIO_PRESTORE_NUM, 0);
                int prevFreq = CanSourceManager.this.mRadio.getFrequency();
                int prevBand = CanSourceManager.this.mRadio.getBandType();
                boolean tuned = prevFreq > 0 && frequency.getFrequency() > 0
                        && (prevFreq != frequency.getFrequency() || prevBand != frequency.getBandType());
                CanSourceManager.this.mRadio.setBandType(frequency.getBandType());
                CanSourceManager.this.mRadio.setFrequency(frequency.getFrequency());
                CanSourceManager.this.mRadio.setPrefebNumber((byte) intExtra);
                ALog.print("mSourceId = " + CanSourceManager.this.mSourceId);
                if (CanSourceManager.this.mSourceChangeListener == null || CanSourceManager.this.mPowerState == 0) {
                    return;
                }
                // Select Radio when: the source is still unknown (-1, stock), the station really changed (someone tuned:
                // NWD radio, NavRadio+, steering wheel...), or a tuner app (NavRadio+) is the playing media session.
                // An identical periodic re-broadcast does NOT steal the source from USB/Spotify (C0 01 01 <-> C0 08 13
                // ping-pong). Third-party tuner apps have no NWD app id, so this is how they reach the i-MID.
                if (CanSourceManager.this.mSourceId != 4 && !CanSourceManager.this.isCallActive()) {
                    boolean tunerPlaying = SystemClock.uptimeMillis() - CanSourceManager.this.mTunerAppTs < TUNER_APP_WINDOW_MS;
                    String why = CanSourceManager.this.mSourceId == -1 ? "unknown-src" : tuned ? "tuned" : tunerPlaying ? "tuner-app" : null;
                    if (why != null) {
                        CanSourceManager.this.mSourceId = 4;
                        CanMonitorLogger.log("RADIO", "switch to Radio(4) reason=" + why + " freq=" + frequency.getFrequency() + " prev=" + prevFreq);
                        CanSourceManager.this.notifySourceChange(CanSourceManager.this.mSourceId);
                    }
                }
                if (CanSourceManager.this.isCurrentSource(4)) {
                    for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                        listener.onCanSourceChange(4, CanSourceManager.this.mRadio);
                    }
                }
            } catch (Exception ignored) {
            }
        }
    };
    public BroadcastReceiver mMediaPlayInfoReceiver = new BroadcastReceiver() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.6
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (intent == null) {
                return;
            }
            try {
                String action = intent.getAction();
                ALog.print("action:" + action);
                if (action == null) {
                    return;
                }
                if (action.contains("metadatachanged") || action.contains("playbackstatechanged") || action.contains("playstatechanged")) {
                    String title = intent.getStringExtra("track");
                    if (title == null) title = intent.getStringExtra("title");
                    if (title == null) title = intent.getStringExtra("trackName");
                    String artist = intent.getStringExtra("artist");
                    String album = intent.getStringExtra("album");
                    long duration = intent.getLongExtra("duration", 0L);
                    if (title != null && !title.isEmpty()) {
                        MediaSessionWatcher watcher = MediaSessionWatcher.getInstance(context != null ? context : CanSourceManager.this.mContext);
                        if (watcher != null) {
                            watcher.dispatchMediaInfo(action, title, artist != null ? artist : "", album != null ? album : "", duration);
                        }
                    }
                    return;
                }
                if (CanDefine.ACTION_SEND_MEDIA_PLAY_INFO.equals(action)) {
                    int intExtra = intent.getIntExtra(CanDefine.EXTRA_MEDIA_APP_ID, -1);
                    if (CanSourceManager.this.mSourceId != -128 || intExtra == 0) {
                        if (CanSourceManager.this.mSourceId != -127 || intExtra == 1) {
                            // P2: a NWD player broadcast without tracks (total==0) never reaches the CAN box (see the
                            // return below) but used to overwrite the shared mMediaInfo (title/artist -> blank, total -> 0)
                            // that MediaSessionWatcher owns; the next 1 s tick then re-sent a blanked sequence.
                            if (CanMonitorLogger.mediaFixEnabled() && CanSourceManager.this.mMediaFromSession
                                    && intent.getIntExtra(CanDefine.EXTRA_MEDIA_TOTAL_SIZE, 0) == 0) {
                                CanMonitorLogger.log("MEDIA_FILTER", "seq=0 ch=nwd-playinfo appId=" + intExtra + " reason=stale-overwrite-session-owned");
                                return;
                            }
                            if (intent.getIntExtra(CanDefine.EXTRA_MEDIA_TOTAL_SIZE, 0) > 0) {
                                CanSourceManager.this.mMediaFromSession = false;
                            }
                            CanSourceManager.this.mMediaInfo.setAppId(intExtra);
                            CanSourceManager.this.mMediaInfo.setCurNum(intent.getIntExtra(CanDefine.EXTRA_MEDIA_CURRENT_POSITION, 0));
                            CanSourceManager.this.mMediaInfo.setTotalNum(intent.getIntExtra(CanDefine.EXTRA_MEDIA_TOTAL_SIZE, 0));
                            CanSourceManager.this.mMediaInfo.setMediaSource(intent.getIntExtra(CanDefine.EXTRA_MEDIA_SOURCE, 0));
                            CanSourceManager.this.mMediaInfo.setCurNum(CanSourceManager.this.mMediaInfo.getCurNum() + 1);
                            CanSourceManager.this.mMediaInfo.setMediaName(intent.getStringExtra(CanDefine.EXTRA_MEDIA_NAME));
                            CanSourceManager.this.mMediaInfo.setMediaArtist(intent.getStringExtra(CanDefine.EXTRA_MEDIA_ARTIST));
                            if (CanSourceManager.this.mMediaInfo.getTotalNum() == 0 || !CanSourceManager.isMediaSrcToCan(CanSourceManager.this.mSourceId) || CanSourceManager.this.mPowerState == 0 || !CanSourceManager.hasMediaInfoSrcToCan(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo.getTotalNum(), CanSourceManager.this.mMediaInfo.getAppId()) || CanSourceManager.this.mSourceChangeListener == null) {
                                return;
                            }
                            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                                listener.onCanSourceChange(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo);
                            }
                            return;
                        }
                        return;
                    }
                    return;
                }
                if (!action.equals(CanDefine.ACTION_SEND_MEDIA_PLAY_TIME)) {
                    if (action.equals(BTDefine.ACTION_AVRCP_MUSIC_ID3)) {
                        if (CanMonitorLogger.mediaFixEnabled() && CanSourceManager.this.mMediaFromSession && CanSourceManager.this.mSourceId == -128) {
                            CanMonitorLogger.log("MEDIA_FILTER", "seq=0 ch=avrcp reason=session-owned-in-src-128");
                            return;
                        }
                        CanSourceManager.this.mMediaInfo.setMediaName(intent.getStringExtra(BTDefine.EXTRA_AVRCP_ID3_TITLE));
                        CanSourceManager.this.mMediaInfo.setMediaArtist(intent.getStringExtra(BTDefine.EXTRA_AVRCP_ID3_ARTIST));
                        if (CanSourceManager.this.mSourceChangeListener != null && CanSourceManager.this.mPowerState != 0) {
                            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                                listener.onCanSourceChange(21, CanSourceManager.this.mMediaInfo);
                            }
                            return;
                        }
                        return;
                    }
                    return;
                }
                CanSourceManager.this.mMediaInfo.setCurPosition(intent.getLongExtra("extra_meida_duration", 0L));
                CanSourceManager.this.mMediaInfo.setDuration(intent.getLongExtra(CanDefine.EXTRA_MEDIA_TOTAL_TIME, 0L));
                if ((!CanSourceManager.mAlwaysMusic && !CanSourceManager.hasMediaInfoSrcToCan(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo.getTotalNum(), CanSourceManager.this.mMediaInfo.getAppId())) || CanSourceManager.this.mPowerState == 0 || CanSourceManager.this.mSourceChangeListener == null) {
                    return;
                }
                if (CanSourceManager.mAlwaysMusic) {
                    for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                        listener.onCanSourceChange(-128, CanSourceManager.this.mMediaInfo);
                    }
                } else {
                    for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                        listener.onCanSourceChange(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo);
                    }
                }
            } catch (Exception ignored) {
            }
        }
    };
    public BroadcastReceiver mKernelInitCompletedReceiver = new BroadcastReceiver() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.7
        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            if (CanSourceManager.this.mKernelInitCompletedListener != null) {
                try {
                    CanSourceManager.this.mKernelInitCompletedListener.onKernelInitCompleted();
                } catch (Exception ignored) {
                }
            }
        }
    };
    public CanBtStatusManager.IBtStatusListener mBtStatusListener = new CanBtStatusManager.IBtStatusListener() { // from class: com.nwd.can.service.impl.manager.nwd.CanSourceManager.8
        @Override // com.nwd.can.service.impl.manager.nwd.CanBtStatusManager.IBtStatusListener
        public void onBtStatusChange(byte b) {
            // Called straight from CanBtStatusManager's receiver (no try/catch there): an exception here would crash
            // the process. Iterate copies and isolate every listener call. Same decisions as stock.
            try {
                byte b2 = CanSourceManager.this.mBtInfo.getmBtState();
                CanSourceManager.this.mBtInfo.setmBtState(b);
                if (CanSourceManager.this.mSourceChangeListener == null) {
                    return;
                }
                byte now = CanSourceManager.this.mBtInfo.getmBtState();
                if (b2 != now) {
                    CanMonitorLogger.log("BT", "status " + b2 + "->" + now + " src=" + CanSourceManager.this.mSourceId);
                }
                if (now == 0 || now == 1) {
                    CanSourceManager.this.mBtInfo.setmNumber("  ");
                    CanSourceManager.this.mBtInfo.setmBtCallName("  ");
                }
                if (CanSourceManager.this.isCurrentSource(-125)) {
                    notifyBt(-125, true);
                    return;
                }
                if (now >= 2) {
                    // Call ringing/dialing/talking: i-MID phone screen (CanManager sends C0 05 40 once).
                    notifySrc(-125);
                    notifyBt(-125, true);
                    return;
                }
                notifyBt(-125, true);
                if (b2 < 2) {
                    return; // idle -> idle: nothing to restore
                }
                // Call ended (2/3/4 -> 0/1): restore the source that was active before the call.
                CanMonitorLogger.log("BT", "call ended, restore src=" + CanSourceManager.this.mSourceId);
                notifySrc(CanSourceManager.this.mSourceId);
                if (CanSourceManager.this.isCurrentSource(4)) {
                    notifyBt(4, false);
                } else if (CanSourceManager.hasMediaInfoSrcToCan(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo.getTotalNum(), CanSourceManager.this.mMediaInfo.getAppId())) {
                    for (ISourceManager.ICanSourceChangeListener l : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                        try {
                            l.onCanSourceChange(CanSourceManager.this.mSourceId, CanSourceManager.this.mMediaInfo);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            } catch (Throwable t) {
                CanMonitorLogger.log("BT", "ERR onBtStatusChange " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        }

        private void notifySrc(int src) {
            for (ISourceManager.ICanSourceChangeListener l : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                try {
                    l.onCanSourceChange(src);
                } catch (Throwable ignored) {
                }
            }
        }

        /** bt=true: (-125, mBtInfo); bt=false: (4, mRadio). */
        private void notifyBt(int src, boolean bt) {
            for (ISourceManager.ICanSourceChangeListener l : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                try {
                    l.onCanSourceChange(src, bt ? CanSourceManager.this.mBtInfo : CanSourceManager.this.mRadio);
                } catch (Throwable ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.manager.nwd.CanBtStatusManager.IBtStatusListener
        public void onGetCallNumber(byte b, String str, String str2, String str3) {
            ALog.print("mBtStatusListener-----" + str);
            CanSourceManager.this.mBtInfo.setmBtState(b);
            CanSourceManager.this.mBtInfo.setmNumber(str);
            CanSourceManager.this.mBtInfo.setmBtCallName(str2);
            CanSourceManager.this.mBtInfo.setmBtDeviceName(str3);
            if (CanSourceManager.this.mSourceChangeListener == null) {
                return;
            }
            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(CanSourceManager.this.mSourceChangeListener)) {
                try {
                    listener.onCanSourceChange(-125, CanSourceManager.this.mBtInfo);
                } catch (Exception ignored) {
                }
            }
        }
    };

    public CanSourceManager(Context context) {
        this.mContext = context;
        CanBtStatusManager canBtStatusManager = CanBtStatusManager.getInstance(context);
        this.mCanBtStatusManager = canBtStatusManager;
        if (canBtStatusManager != null) {
            canBtStatusManager.setBtStatusListener(this.mBtStatusListener);
        }
        registerMcuPowerRecevier();
        registSourceReceiver();
        registRadioInfoReceiver();
        registMediaSourceReceiver();
        registCarPlayerControlReceiver();
        registerKernelInitCompletedRecevier();
    }

    public static synchronized CanSourceManager getInstance(Context context) {
        if (instance == null) {
            if (context == null) {
                return null;
            }
            Context appCtx = context.getApplicationContext();
            instance = new CanSourceManager(appCtx != null ? appCtx : context);
        }
        return instance;
    }

    /**
     * Car-profile handler notified of power (ACC) changes: Message(MSG_FYT_ACC, arg1 = state, arg2 = 0). Used by
     * honda.raise for the FYT "81 01 [acc]" frames. A Handler (not an interface) keeps classes.dex under 64K refs.
     */
    public static final int MSG_FYT_ACC = 0x7A01;
    /** Raw frame from the test screen: Message(MSG_RAW_TX, arg1 = cmd, obj = byte[] data) to sPowerHandler. */
    public static final int MSG_RAW_TX = 0x7A02;
    public static volatile android.os.Handler sPowerHandler = null;

    /** BT call ringing/dialing/talking: automatic source takeovers (media session, radio) must wait for the call end. */
    public boolean isCallActive() {
        byte st = this.mBtInfo != null ? this.mBtInfo.getmBtState() : 0;
        return st >= 2 && st <= 4;
    }

    /** How long a playing tuner-app session keeps the right to pull Radio on the next frequency broadcast. */
    private static final long TUNER_APP_WINDOW_MS = 10000L;
    /** uptimeMillis of the last time a tuner app (NavRadio+, ...) was seen PLAYING. */
    public long mTunerAppTs = -100000L;

    /** Apps that drive the head unit's own FM/AM tuner (not internet radio). Their media session means "Radio". */
    public static boolean isTunerPackage(String pkg) {
        if (pkg == null) {
            return false;
        }
        return pkg.startsWith("com.navimods.radio")      // NavRadio+, NavRadio FREE/BASIC
                || pkg.equals(SourceConstant.PACKAGE_RADIO)
                || pkg.startsWith("com.nwd.radio");
    }

    /**
     * A tuner app session is PLAYING: make Radio (4) the i-MID source instead of letting the session be taken as USB.
     * Sends C0 01 01 once (CanManager dedups) and the current station if a frequency is already known.
     */
    public void selectRadioFromTunerApp(String pkg) {
        this.mTunerAppTs = SystemClock.uptimeMillis();
        if (this.mPowerState == 0 || this.mSourceChangeListener == null || this.mSourceId == 4 || isCallActive()) {
            return;
        }
        int prev = this.mSourceId;
        this.mSourceId = 4;
        CanMonitorLogger.log("RADIO", "switch to Radio(4) reason=tuner-session pkg=" + pkg + " prev=" + prev + " freq=" + this.mRadio.getFrequency());
        notifySourceChange(4);
        if (this.mRadio.getFrequency() > 0) {
            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(this.mSourceChangeListener)) {
                try {
                    listener.onCanSourceChange(4, this.mRadio);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private void notifySourceChange(int srcId) {
        if (srcId != -128 && srcId != -127 && srcId != 32 && srcId != 0) {
            MediaSessionWatcher watcher = MediaSessionWatcher.getInstance(this.mContext);
            if (watcher != null) {
                watcher.resetLastTrack();
            }
        }
        if (this.mSourceChangeListener != null && this.mPowerState != 0) {
            for (ISourceManager.ICanSourceChangeListener listener : new ArrayList<>(this.mSourceChangeListener)) {
                try {
                    listener.onCanSourceChange(srcId);
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static final byte getMediaSourceStatus(byte b, byte b2) {
        return ((b == 0 || b == 1 || b == 3) && b2 == 0) ? (byte) 0 : (byte) 1;
    }

    public static final boolean hasMediaInfoSrcToCan(int i, int i2, int i3) {
        return i != -128 ? i == -127 && i3 == 1 : i3 == 0;
    }

    public static final boolean isMediaSrcToCan(int i) {
        return i == -1 || i == 0 || i == 1 || i == 3 || i == -128 || i == -127 || i == 21;
    }

    private void registCarPlayerControlReceiver() {
        if (this.mContext == null) {
            return;
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(CanDefine.ACTION_CAR_CONTROL_KEY);
        intentFilter.addAction(CanDefine.ACTION_CAR_PLAYBACK_MODEL);
        try {
            this.mContext.registerReceiver(this.mCarPlayerControlReceiver, intentFilter);
        } catch (Exception ignored) {
        }
    }

    private void registMediaSourceReceiver() {
        if (this.mContext == null) {
            return;
        }
        IntentFilter outline8 = GeneratedOutlineSupport.outline8(CanDefine.ACTION_SEND_APP_MEDIA_SOURCE_IN_OUT);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(CanDefine.ACTION_SEND_MEDIA_PLAY_INFO);
        intentFilter.addAction(CanDefine.ACTION_SEND_MEDIA_PLAY_TIME);
        intentFilter.addAction(BTDefine.ACTION_AVRCP_MUSIC_ID3);
        intentFilter.addAction("com.spotify.music.metadatachanged");
        intentFilter.addAction("com.spotify.music.playbackstatechanged");
        intentFilter.addAction("com.android.music.metadatachanged");
        intentFilter.addAction("com.android.music.playstatechanged");
        intentFilter.addAction("com.sec.android.app.music.metadatachanged");
        intentFilter.addAction("org.videolan.vlc.player.metadatachanged");
        try {
            this.mContext.registerReceiver(this.mMediaPlayInfoReceiver, intentFilter);
            this.mContext.registerReceiver(this.mMediaSourceInOutReceiver, outline8);
        } catch (Exception unused) {
        }
        MediaSessionWatcher watcher = MediaSessionWatcher.getInstance(this.mContext);
        if (watcher != null) {
            watcher.start();
        }
    }

    private void registRadioInfoReceiver() {
        if (this.mContext == null) {
            return;
        }
        try {
            this.mContext.registerReceiver(this.mRadioFrequenceReceiver, GeneratedOutlineSupport.outline8(RadioConstant.ACTION_SEND_RADIO_FREQUENCE));
        } catch (Exception ignored) {
        }
    }

    private void registSourceReceiver() {
        if (this.mContext == null) {
            return;
        }
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(KernelConstant.ACTION_CHANGE_SOURCE);
        intentFilter.addAction(KernelConstant.ACTION_APP_IN_OUT);
        intentFilter.addAction(CanDefine.ACTION_START_APP_TO_CAN_4ORIGINAL);
        intentFilter.addAction("com.nwd.action.ACTION_START_NWD_ACTIVITY");
        intentFilter.addAction(KernelConstant.ACTION_APP_START_ACTIVITY);
        try {
            this.mContext.registerReceiver(this.mAppInOutReceiver, intentFilter);
        } catch (Exception unused) {
        }
    }

    public int getAppId() {
        return this.mAppId;
    }

    @Override // com.nwd.can.service.abs.manager.ISourceManager
    public int getCurrentSourceId() {
        return this.mSourceId;
    }

    public boolean isCurrentSource(int i) {
        return this.mSourceId == i;
    }

    public boolean isMediaSource(int i) {
        for (int i2 = 0; i2 < CanSourceConstant.CAN_SOURCE_APPIDS.length; i2++) {
        }
        return false;
    }

    public boolean isSourceChange(int i) {
        return false;
    }

    @Override // com.nwd.can.service.abs.manager.IAbsManager
    public void receiveData(byte[] bArr) {
    }

    public void registerKernelInitCompletedRecevier() {
        if (this.mContext == null) {
            return;
        }
        try {
            this.mContext.registerReceiver(this.mKernelInitCompletedReceiver, GeneratedOutlineSupport.outline8(KernelConstant.ACTION_INIT_FINISH));
        } catch (Exception ignored) {
        }
    }

    public void registerMcuPowerRecevier() {
        if (this.mContext == null) {
            return;
        }
        IntentFilter filter = new IntentFilter(KernelConstant.ACTION_MCU_STATE_CHANGE);
        filter.addAction(KernelConstant.ACTION_OS_SELLP);
        filter.addAction(KernelConstant.ACTION_OS_WAKE_UP);
        filter.addAction(KernelConstant.ACTION_MCU_POWER_OFF);
        try {
            this.mContext.registerReceiver(this.mMcuPowerReceiver, filter);
        } catch (Exception ignored) {
        }
    }

    @Override // com.nwd.can.service.abs.manager.IAbsManager
    public void release() {
        try {
            this.mCanBtStatusManager.release();
            this.mContext.unregisterReceiver(this.mAppInOutReceiver);
            this.mContext.unregisterReceiver(this.mMediaPlayInfoReceiver);
            this.mContext.unregisterReceiver(this.mMediaSourceInOutReceiver);
            this.mContext.unregisterReceiver(this.mMcuPowerReceiver);
            this.mContext.unregisterReceiver(this.mRadioFrequenceReceiver);
            this.mContext.unregisterReceiver(this.mCarPlayerControlReceiver);
            this.mContext.unregisterReceiver(this.mKernelInitCompletedReceiver);
            setSourceChangeListener(null);
            setCarPlayerControlListener(null);
            this.mMediaPlayInfoReceiver = null;
            this.mAppInOutReceiver = null;
            this.mContext = null;
            instance = null;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override // com.nwd.can.service.abs.manager.ISourceManager
    public void sendExtraSourceItems(Context context, ArrayList<SourceItem> arrayList) {
        if (context == null || arrayList == null || arrayList.size() <= 0) {
            return;
        }
        ArrayList<SourceItem> arrayList2 = new ArrayList<>();
        Iterator<SourceItem> it = arrayList.iterator();
        while (it.hasNext()) {
            SourceItem next = it.next();
            SourceItem sourceItem = new SourceItem();
            sourceItem.setPackageName("com.nwd.can.setting");
            sourceItem.setEvent((byte) 0);
            sourceItem.setDeviceType(-1);
            sourceItem.setProitity((byte) 10);
            sourceItem.setExitMode((byte) 1);
            sourceItem.setSourceProperty(1);
            sourceItem.setSpeciallySource(false);
            sourceItem.setPowerOffMarkApp(false);
            sourceItem.setPowerOnNeedChangeSource2Android(false);
            sourceItem.setAppid(next.getAppid());
            sourceItem.setClassName(next.getClassName());
            sourceItem.setSourceid(next.getSourceid());
            arrayList2.add(sourceItem);
        }
        Intent intent = new Intent();
        intent.setAction(KeyRuleConstant.ACTION_SET_KEY_EXTRA_APPIDS);
        intent.putExtra(KeyRuleConstant.EXTRA_KEY, (byte) 23);
        intent.putParcelableArrayListExtra(KeyRuleConstant.EXTRA_SOURCEITEMS, arrayList2);
        context.sendBroadcast(intent);
    }

    @Override // com.nwd.can.service.abs.manager.ISourceManager
    public void setAppPackageListener(ISourceManager.IAppPackageListener iAppPackageListener) {
        this.mIAppPackageListener = iAppPackageListener;
    }

    @Override // com.nwd.can.service.abs.manager.ISourceManager
    public void setCarPlayerControlListener(ISourceManager.ICanCarPlayerControlListener iCanCarPlayerControlListener) {
        this.mCarPlayerControlChangeListener = iCanCarPlayerControlListener;
    }

    @Override // com.nwd.can.service.abs.manager.ISourceManager
    public void setKernelInitCompletedListener(ISourceManager.IKernelInitCompletedListener iKernelInitCompletedListener) {
        this.mKernelInitCompletedListener = iKernelInitCompletedListener;
    }

    @Override // com.nwd.can.service.abs.manager.ISourceManager
    public void setSourceChangeListener(ISourceManager.ICanSourceChangeListener iCanSourceChangeListener) {
        if (this.mSourceChangeListener == null) {
            this.mSourceChangeListener = new ArrayList();
        }
        if (this.mSourceChangeListener.contains(iCanSourceChangeListener)) {
            return;
        }
        this.mSourceChangeListener.add(iCanSourceChangeListener);
    }

    @Override // com.nwd.can.service.abs.manager.ISourceManager
    public void setSourceChangeListener(ISourceManager.ICanSourceChangeListener iCanSourceChangeListener, boolean z) {
        if (this.mSourceChangeListener == null) {
            this.mSourceChangeListener = new ArrayList();
        }
        if (!this.mSourceChangeListener.contains(iCanSourceChangeListener)) {
            this.mSourceChangeListener.add(iCanSourceChangeListener);
        }
        mAlwaysMusic = z;
    }
}
