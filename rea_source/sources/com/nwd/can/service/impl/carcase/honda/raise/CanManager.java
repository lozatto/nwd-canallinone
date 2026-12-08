package com.nwd.can.service.impl.carcase.honda.raise;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.location.Location;
import android.os.Environment;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import com.android.tools.r8.GeneratedOutlineSupport;
import com.nwd.can.sdk.data.AirConditionState;
import com.nwd.can.sdk.data.CarInfo;
import com.nwd.can.sdk.data.DoorInfo;
import com.nwd.can.sdk.data.RadarState;
import com.nwd.can.sdk.data.define.CanProducer;
import com.nwd.can.sdk.data.media.AbsMediaInfo;
import com.nwd.can.sdk.data.media.BtInfo;
import com.nwd.can.sdk.data.media.MediaInfo;
import com.nwd.can.sdk.data.media.RadioInfo;
import com.nwd.can.sdk.outer.protocal.RemoteConstant;
import com.nwd.can.sdk.util.CanConfigUtil;
import com.nwd.can.service.abs.AbsCanManager;
import com.nwd.can.service.abs.AbsCanProtocalUtil;
import com.nwd.can.service.abs.AbsSenderFactory;
import com.nwd.can.service.abs.IAbsCanManager4UiCallback;
import com.nwd.can.service.abs.manager.AbsManagerFactory;
import com.nwd.can.service.abs.manager.IAirManager;
import com.nwd.can.service.abs.manager.IDateTimeManager;
import com.nwd.can.service.abs.manager.IKeyEventManager;
import com.nwd.can.service.abs.manager.IMapManager;
import com.nwd.can.service.abs.manager.IReqDataManager;
import com.nwd.can.service.abs.manager.ISourceManager;
import com.nwd.can.service.abs.manager.IStatusManager;
import com.nwd.can.service.abs.manager.IUiOperationManager;
import com.nwd.can.service.abs.manager.IVoiceCommandManager;
import com.nwd.can.service.abs.manager.IVoiceStatusManager;
import com.nwd.can.service.abs.manager.IVolumeManager;
import com.nwd.can.service.conts.CanVoiceCommand;
import com.nwd.can.service.data.AMPState;
import com.nwd.can.service.data.BackLight;
import com.nwd.can.service.data.CarRadioInfo;
import com.nwd.can.service.data.CentralState;
import com.nwd.can.service.data.CockpitStatus;
import com.nwd.can.service.data.CompassState;
import com.nwd.can.service.data.MediaBoxInfo;
import com.nwd.can.service.data.OriginalStatus;
import com.nwd.can.service.data.TripInfo;
import com.nwd.can.service.impl.carcase.honda.ICanManager4UiCallback;
import com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface;
import com.nwd.can.service.impl.carcase.honda.ICommonParams;
import com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil;
import com.nwd.can.service.impl.carcase.honda.raise.ProtocalConst;
import com.nwd.can.service.impl.manager.nwd.CanGpsManager;
import com.nwd.can.service.impl.manager.nwd.CanMonitorLogger;
import com.nwd.can.service.impl.manager.nwd.CanSourceManager;
import com.nwd.can.service.util.AppStartHelper;
import com.nwd.can.service.util.CanDBUtil;
import com.nwd.can.service.util.CanUtil;
import com.nwd.can.service.util.DateUtil;
import com.nwd.can.service.util.ShareUtil;
import com.nwd.can.service.util.task.TimeTask;
import com.nwd.can.setting.R;
import com.nwd.can.setting.ui.carcase.honda.CockpitWindow;
import com.nwd.can.setting.ui.carcase.subaru.SafeAssistView;
import com.nwd.can.setting.ui.common.callback.CommonUiOperationCallback;
import com.nwd.can.setting.ui.common.view.BackLightChangeView;
import java.io.File;
import java.text.Normalizer;
import java.util.List;

/* loaded from: classes.dex */
public class CanManager extends AbsCanManager<ICanManager4UiCallback> implements ICanManager4UiInterface {
    public static final String KEY_SWC_MODE = "key_swc_mode";
    public CockpitStatus mCockpitStatus;
    public CockpitWindow mCockpitWindow;
    public SafeAssistView mSafeAssistView;
    public MediaInfo mediaInfo;
    public final int MSG_SET_MEDIA_NAME = 1;
    public final int MSG_SET_MEDIA_ALBIUM = 2;
    public final int MSG_SET_MEDIA_ARTIST = 3;
    public final int MSG_SET_MEDIA_FOLD = 4;
    public final int MSG_SHOW_COCKPIT = 5;
    public final int MSG_HIDE_COCKPIT = 6;
    public final int MSG_UPDATE_COCKPIT = 7;
    private static final int ID3_IDLE = 0;
    private static final int ID3_SENDING = 1;
    private static final int ID3_DONE = 2;
    private static final int ID3_ABORTED = 3;
    private int mId3State = ID3_IDLE;
    // P2: snapshot of the fields queued for the current CB 2/3/4 sequence, taken when the sequence is queued so that a
    // later mutation of the shared MediaInfo (other producers) cannot change the title/album/artist mid-sequence.
    private String mId3SnapTitle = null;
    private String mId3SnapAlbum = null;
    private String mId3SnapArtist = null;
    private boolean mId3SnapValid = false;
    private int mId3Seq = 0;
    private String mLastRxHex = "";
    private int mRxRepeat = 0;
    private int mId3Gen = 0;
    public Handler mHandler = new Handler() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.1
        @Override // android.os.Handler
        public void handleMessage(Message message) {
            super.handleMessage(message);
            if (message.what >= 1 && message.what <= 4 && message.arg1 != CanManager.this.mId3Gen) {
                return;
            }
            switch (message.what) {
                case 1:
                    if (CanManager.this.mediaInfo != null) {
                        try {
                            String title = (CanManager.this.mId3SnapValid && CanMonitorLogger.mediaFixEnabled()) ? CanManager.this.mId3SnapTitle : CanManager.this.mediaInfo.getMediaName();
                            String sendTitle = (title != null && !title.isEmpty()) ? title : " ";
                            CanProtocalUtil.requestID3Setting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), 2, sendTitle, CanManager.this.mCarVersionKey);
                            CanManager.this.mHandler.sendMessageDelayed(CanManager.this.mHandler.obtainMessage(2, message.arg1, 0), 300L);
                        } catch (Exception e) {
                            CanManager.this.mId3State = ID3_ABORTED;
                        }
                    } else {
                        CanManager.this.mId3State = ID3_ABORTED;
                    }
                    break;
                case 2:
                    if (CanManager.this.mediaInfo != null) {
                        try {
                            String album = (CanManager.this.mId3SnapValid && CanMonitorLogger.mediaFixEnabled()) ? CanManager.this.mId3SnapAlbum : CanManager.this.mediaInfo.getMediaAlbum();
                            String sendAlbum = (album != null && !album.isEmpty()) ? album : " ";
                            CanProtocalUtil.requestID3Setting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), 3, sendAlbum, CanManager.this.mCarVersionKey);
                            CanManager.this.mHandler.sendMessageDelayed(CanManager.this.mHandler.obtainMessage(3, message.arg1, 0), 300L);
                        } catch (Exception e) {
                            CanManager.this.mId3State = ID3_ABORTED;
                        }
                    } else {
                        CanManager.this.mId3State = ID3_ABORTED;
                    }
                    break;
                case 3:
                    if (CanManager.this.mediaInfo != null) {
                        try {
                            String artist = (CanManager.this.mId3SnapValid && CanMonitorLogger.mediaFixEnabled()) ? CanManager.this.mId3SnapArtist : CanManager.this.mediaInfo.getMediaArtist();
                            String sendArtist = (artist != null && !artist.isEmpty()) ? artist : " ";
                            CanProtocalUtil.requestID3Setting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), 4, sendArtist, CanManager.this.mCarVersionKey);
                            CanManager.this.mHandler.sendMessageDelayed(CanManager.this.mHandler.obtainMessage(4, message.arg1, 0), 300L);
                        } catch (Exception e) {
                            CanManager.this.mId3State = ID3_ABORTED;
                        }
                    } else {
                        CanManager.this.mId3State = ID3_ABORTED;
                    }
                    break;
                case 4:
                    try {
                        CanProtocalUtil.requestID3Setting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), 5, "   ", CanManager.this.mCarVersionKey);
                        // ID3_DONE indicates only that the UART write sequence completed without exception.
                        CanManager.this.mId3State = ID3_DONE;
                    } catch (Exception e) {
                        CanManager.this.mId3State = ID3_ABORTED;
                    }
                    break;
                case CanSourceManager.MSG_FYT_ACC:
                    // FYT #4 (com.syu.ms j0/j3$d/$e): on every ACC change, 4x "81 01 [acc]" + "90 02 30 00".
                    // arg1 = power state, arg2 = repetitions already sent (0 = new power change from CanSourceManager).
                    if (message.arg2 == 0) {
                        removeMessages(CanSourceManager.MSG_FYT_ACC); // a newer change restarts the sequence
                        if (!CanMonitorLogger.fyt(CanMonitorLogger.FYT_ACC)) {
                            break;
                        }
                        CanMonitorLogger.log("TX_FYT", "ACC sequence state=" + message.arg1);
                    }
                    AbsCanProtocalUtil.requestCanBoxConnect(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) -127, message.arg1 == 1);
                    CanProtocalUtil.requestRawFrame(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) -112, (byte) 48, (byte) 0);
                    if (message.arg2 < 3) {
                        sendMessageDelayed(obtainMessage(CanSourceManager.MSG_FYT_ACC, message.arg1, message.arg2 + 1), 300L);
                    }
                    break;
                case MSG_NAV_TEST: {
                    // EXPERIMENT can_nav_test.on: isolated 9C (navigation) frame every 3 s; idle poll every 5 s.
                    byte[] nav = CanMonitorLogger.navTestPayload();
                    CanSourceManager nsm = CanSourceManager.getInstance(CanManager.this.mContext);
                    if (nav != null && nsm != null && nsm.mPowerState != 0) {
                        CanProtocalUtil.requestRawFrame(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) -100, nav);
                    }
                    sendEmptyMessageDelayed(MSG_NAV_TEST, nav != null ? 3000L : 5000L);
                    break;
                }
                case MSG_SEND_BT_NAME:
                    CanManager.this.sendBtDeviceName(message.arg1);
                    break;
                case 5:
                    if (CanManager.this.mCockpitWindow != null && !CanManager.this.mCockpitWindow.isShow()) {
                        CanManager.this.mCockpitWindow.showView();
                        break;
                    }
                    break;
                case 6:
                    if (CanManager.this.mCockpitWindow != null && CanManager.this.mCockpitWindow.isShow()) {
                        CanManager.this.mCockpitWindow.closeView();
                        break;
                    }
                    break;
                case 7:
                    if (CanManager.this.mCockpitWindow != null) {
                        CanManager.this.mCockpitWindow.updateCockpit(CanManager.this.mCockpitStatus);
                        break;
                    }
                    break;
            }
        }
    };
    public CanProtocalUtil.ICanProtocalCallback canProtocalCallback = new CanProtocalUtil.ICanProtocalCallback() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.2
        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetACState(AirConditionState airConditionState) {
            if (airConditionState == null) {
                return;
            }
            CanManager.this.mAirConditionState = airConditionState;
            CanMonitorLogger.log("AC_CB", "climate=" + airConditionState.mClimate
                    + " power=" + airConditionState.mACSwitch
                    + " L=" + airConditionState.mStrLeftSideTemperature
                    + " R=" + airConditionState.mStrRightSideTemperature
                    + " spd=" + airConditionState.mAirSpeedLevel
                    + " ui=" + (CanManager.this.getCallBack4Ui() != null)
                    + " sender=" + (AbsSenderFactory.getDataSender() != null));
            try {
                if (CanManager.this.getCallBack4Ui() != null) {
                    CanManager.this.getCallBack4Ui().responseAcState(airConditionState);
                }
                if (airConditionState.mClimate && CanManager.this.mIAirManager != null && !CanManager.this.mIAirManager.isFullScreenAcShowing()) {
                    CanManager.this.mIAirManager.showAirConditionView();
                }
                if (AbsSenderFactory.getDataSender() != null) {
                    AbsSenderFactory.getDataSender().showAirCondition(CanManager.this.mContext, airConditionState);
                }
            } catch (Exception ignored) {
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetAMPState(AMPState aMPState) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseAMPState(aMPState);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetCameraWork(boolean z) {
            if (CanManager.this.mICameraManager != null) {
                try {
                    CanManager.this.mICameraManager.openCamera4App(z);
                } catch (Exception ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetCanVersion(String str) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseVersionInfo(str);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetCarInfo(CarInfo carInfo) {
            if (AbsSenderFactory.getDataSender() != null) {
                try {
                    AbsSenderFactory.getDataSender().showCarInfo(CanManager.this.mContext, carInfo);
                } catch (Exception ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetCentralState(CentralState centralState) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseCentralState(centralState);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetCockpitStatus(CockpitStatus cockpitStatus) {
            if (cockpitStatus == null) {
                return;
            }
            CanManager.this.mCockpitStatus = cockpitStatus;
            if (CanManager.this.mCockpitWindow != null) {
                if (CanManager.this.mCockpitStatus.show) {
                    CanManager.this.mHandler.sendEmptyMessage(5);
                } else {
                    CanManager.this.mHandler.sendEmptyMessage(6);
                }
                CanManager.this.mHandler.sendEmptyMessage(7);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetCompassInfo(CompassState compassState) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseCompassInfo(compassState);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetDoorState(DoorInfo doorInfo) {
            if (AbsSenderFactory.getDataSender() != null) {
                try {
                    AbsSenderFactory.getDataSender().showCarDoor(CanManager.this.mContext, doorInfo);
                } catch (Exception ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetLightSignal(boolean z, boolean z2, boolean z3) {
            if (CanManager.this.mICameraManager != null) {
                try {
                    CanManager.this.mICameraManager.openCamera4TurnLight(z, z2, z3);
                } catch (Exception ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetMediaBoxInfo(MediaBoxInfo mediaBoxInfo) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseMediaBoxInfo(mediaBoxInfo);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetNaviKey(byte b) {
            if (CanManager.this.mIMapManager == null) {
                return;
            }
            try {
                if (b == 80) {
                    CanManager.this.mIMapManager.stop();
                } else if (b == 82) {
                    CanManager.this.mIMapManager.goHome();
                }
            } catch (Exception ignored) {
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetOriginalStatus(OriginalStatus originalStatus) {
            if (CanManager.this.mContext == null || originalStatus == null) {
                return;
            }
            try {
                AppStartHelper.startActivity4OriginSource(CanManager.this.mContext, originalStatus);
            } catch (Exception ignored) {
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetRadarState(RadarState radarState) {
            if (AbsSenderFactory.getDataSender() != null) {
                try {
                    AbsSenderFactory.getDataSender().showRadar(CanManager.this.mContext, radarState);
                } catch (Exception ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetRadioInfo(CarRadioInfo carRadioInfo) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseRadioInfo(carRadioInfo);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetSWCAngle(int i, float f) {
            if (AbsSenderFactory.getDataSender() != null) {
                try {
                    AbsSenderFactory.getDataSender().sendSWCAngle(CanManager.this.mContext, i, f);
                } catch (Exception ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetSWCKey(byte b, byte b2, byte b3) {
            if (CanManager.this.mIKeyEventManager != null) {
                try {
                    CanManager.this.mIKeyEventManager.handleKeyEvent(b, b2, b3);
                } catch (Exception ignored) {
                }
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetSafeInfo(boolean z, boolean z2) {
            if (CanManager.this.mSafeAssistView != null) {
                boolean isBackCarState = CanDBUtil.isBackCarState(CanManager.this.mContext);
                CanManager.this.mSafeAssistView.showLeftView(z && isBackCarState);
                CanManager.this.mSafeAssistView.showRightView(z2 && isBackCarState);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetTripInfo(TripInfo tripInfo) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseTripInfo(tripInfo);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda.raise.CanProtocalUtil.ICanProtocalCallback
        public void onGetVolumeInfo(boolean z, int i) {
            if (AbsSenderFactory.getDataSender() != null) {
                try {
                    AbsSenderFactory.getDataSender().showVolumeStatus(CanManager.this.mContext, z, 40, i);
                } catch (Exception ignored) {
                }
            }
        }
    };
    public ISourceManager.ICanSourceChangeListener mSourceChangeListener = new ISourceManager.ICanSourceChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.3
        public String mediaName = "";

        private void clearId3Messages(boolean isSourceSwitch) {
            if (CanManager.this.mId3State == ID3_SENDING) {
                CanMonitorLogger.log("MEDIA_RESET", "seq=" + CanManager.this.mId3Seq + " gen=" + CanManager.this.mId3Gen + " sequence-cancelled-midway reason=" + (isSourceSwitch ? "source-switch" : "new-track"));
            }
            CanManager.this.mHandler.removeMessages(1);
            CanManager.this.mHandler.removeMessages(2);
            CanManager.this.mHandler.removeMessages(3);
            CanManager.this.mHandler.removeMessages(4);
            CanManager.this.mId3Gen++;
            if (isSourceSwitch) {
                CanManager.this.mId3SnapValid = false;
                CanManager.this.mId3State = ID3_IDLE;
                this.mediaName = "";
            } else if (CanManager.this.mId3State == ID3_SENDING) {
                CanManager.this.mId3State = ID3_ABORTED;
            }
        }

        /** CB 2/3/4/5 sequence for the current MediaInfo (USB/video, and BT Music in the opt-in USB-emulation mode). */
        private void queueId3(MediaInfo mediaInfo, boolean wasOff) {
            String title = mediaInfo.getMediaName() != null ? mediaInfo.getMediaName() : "";
            String album = mediaInfo.getMediaAlbum() != null ? mediaInfo.getMediaAlbum() : "";
            String artist = mediaInfo.getMediaArtist() != null ? mediaInfo.getMediaArtist() : "";
            String curKey = title + "\n" + album + "\n" + artist;
            int mseq = CanMonitorLogger.sSeqFresh ? CanMonitorLogger.sCurMediaSeq : 0;
            if (curKey.equals(this.mediaName) && CanManager.this.mId3State != ID3_ABORTED) {
                if (CanMonitorLogger.sSeqFresh) {
                    CanMonitorLogger.log("MEDIA_QUEUE", "seq=" + mseq + " action=dedup-curKey (identical to sequence already queued/sent)");
                }
                return;
            }
            if (title.isEmpty() && album.isEmpty() && artist.isEmpty() && this.mediaName.isEmpty()) {
                // Nothing on the i-MID to clear. (All-empty with text on screen = music app closed: send the blank
                // CB 2/3/4/5 sequence so USB shows no data; the next real track then never matches the dedup key.)
                return;
            }
            this.mediaName = curKey;
            clearId3Messages(false);
            CanManager.this.mId3Seq = mseq;
            CanMonitorLogger.sQueuedSeq = mseq;
            CanManager.this.mId3SnapTitle = title;
            CanManager.this.mId3SnapAlbum = album;
            CanManager.this.mId3SnapArtist = artist;
            CanManager.this.mId3SnapValid = true;
            CanMonitorLogger.log("MEDIA_QUEUE", "seq=" + mseq + " action=queue gen=" + (CanManager.this.mId3Gen) + " t=" + CanMonitorLogger.tag(title) + " a=" + CanMonitorLogger.tag(artist) + " al=" + CanMonitorLogger.tag(album) + " delayMs=" + (wasOff ? 250L : 100L));
            CanManager.this.mId3State = ID3_SENDING;
            CanManager.this.mHandler.sendMessageDelayed(
                CanManager.this.mHandler.obtainMessage(1, CanManager.this.mId3Gen, 0),
                wasOff ? 250L : 100L);
        }

        @Override // com.nwd.can.service.abs.manager.ISourceManager.ICanSourceChangeListener
        public void onCanSourceChange(int i) {
            if (i == 32 || i == 0) {
                return;
            }
            if (CanManager.this.getUart4CanBox() == null || CanManager.this.getCanProtocal() == null) {
                return;
            }
            // During a BT call the i-MID must stay on the phone screen (C0 05 40). A media/radio/app event (Spotify
            // metadata, NWD player time, radio frequency...) switching the source mid-call kicked the i-MID out of the
            // call and mixed C0/C3/CB frames. The source is restored by CanSourceManager when the call ends.
            if (i != -125 && i != -1 && i != 255 && CanManager.this.isCallActive()) {
                CanManager.this.logCallDefer(i);
                return;
            }
            CanMonitorLogger.log("SRC", "onCanSourceChange(" + i + ") prev=" + CanManager.this.mLastSrc);
            if (i != 21 && CanManager.this.mBtNameActive) {
                CanManager.this.cancelBtNameSession("source=" + i);
            }
            String ver = CanManager.this.mCarVersionKey != null ? CanManager.this.mCarVersionKey : "";
            boolean isSpecial = !ver.equals(ICommonParams.CarVersions.HONDA_CROSSTOUR_14_H)
                    || ver.equals(ICommonParams.CarVersions.HONDA_ACCORD9_14_H)
                    || ver.equals(ICommonParams.CarVersions.HONDA_ACCORD9_16_H);

            if (i == -1 || i == 255) {
                CanManager.this.mLastSrc = i;
                this.mediaName = "";
                CanManager.this.mCallTxKey = null;
                CanManager.this.mBtTimeTask.stopTask();
                clearId3Messages(true);
                CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 0, (byte) 0);
                return;
            }

            if (i == -128 || i == -127) {
                if (CanManager.this.mLastSrc == i) {
                    return;
                }
                CanManager.this.mLastSrc = i;
                // The i-MID drops the text on a source change: forget the last ID3 so it is sent again
                // (stock reset mediaName on every source change; without this USB -> video -> USB kept it blank).
                this.mediaName = "";
                clearId3Messages(true);
                if (isSpecial) {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 8, (byte) 19);
                } else {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 4);
                }
                return;
            }

            if (i == 4) {
                if (CanManager.this.mLastSrc == 4) {
                    return;
                }
                CanManager.this.mLastSrc = 4;
                this.mediaName = "";
                clearId3Messages(true);
                if (isSpecial) {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 1, (byte) 1);
                } else {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 1);
                }
                return;
            }

            if (i == -125) {
                if (CanManager.this.mLastSrc == -125) {
                    // Already on the phone screen: every BT broadcast during a call re-entered here and re-sent C0 05 40.
                    return;
                }
                CanManager.this.mLastSrc = -125;
                this.mediaName = "";
                CanManager.this.mCallTxKey = null; // phone screen (re)entered: caller text must be sent again
                clearId3Messages(true);
                if (isSpecial) {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 5, (byte) 64);
                } else {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 5);
                }
                // Phone screen opened without a call (NWD BT app, wake): tell the box the BT state once (C3, idle or
                // the can_bt_nodev experiment when no phone is connected). During a call the caller branch does it.
                if (!CanManager.this.isCallActive()) {
                    try {
                        CanSourceManager sm = CanSourceManager.getInstance(CanManager.this.mContext);
                        if (sm != null && sm.mBtInfo != null) {
                            onCanSourceChange(-125, sm.mBtInfo);
                        }
                    } catch (Throwable ignored) {
                    }
                }
                return;
            }

            if (i == 21) {
                if (CanManager.this.mLastSrc == 21) {
                    return;
                }
                CanManager.this.mLastSrc = 21;
                this.mediaName = "";
                clearId3Messages(true);
                // Native i-MID "BT Audio" mode. While in it the RAISE box must receive no C3 and no CB 2/3/4/5.
                if (isSpecial) {
                    // FYT (com.syu.ms, RAISE Civic 2014) uses C0 0B 13 for BT audio; NWD stock uses C0 0B 30.
                    byte btaMode = CanMonitorLogger.fyt(CanMonitorLogger.FYT_BTA) ? (byte) 19 : (byte) 48;
                    CanMonitorLogger.log("SRC", "src=21 BT Audio C0 0B " + String.format("%02X", btaMode & 255) + (btaMode == 19 ? " (FYT)" : ""));
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 11, btaMode);
                } else {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 6);
                }
                CanManager.this.onBtMusicSourceSelected();
                return;
            }

            if (i == 7 || i == 20 || i == 26) {
                if (CanManager.this.mLastSrc == i) {
                    return;
                }
                CanManager.this.mLastSrc = i;
                this.mediaName = "";
                clearId3Messages(true);
                if (isSpecial) {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 7, (byte) 48);
                } else {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 3);
                }
                return;
            }

            if (i == 1 || i == 18) {
                if (CanManager.this.mLastSrc == i) {
                    return;
                }
                CanManager.this.mLastSrc = i;
                this.mediaName = "";
                clearId3Messages(true);
                if (isSpecial) {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 2, (byte) 16);
                } else {
                    CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 2);
                }
                return;
            }

            CanManager.this.mLastSrc = i;
            this.mediaName = "";
            clearId3Messages(true);
            if (isSpecial) {
                CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 5, (byte) 48);
            } else {
                CanProtocalUtil.requestSourceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 4);
            }
        }

        @Override // com.nwd.can.service.abs.manager.ISourceManager.ICanSourceChangeListener
        public void onCanSourceChange(int i, AbsMediaInfo absMediaInfo) {
            if (i == 32 || i == 0) {
                return;
            }
            if (CanManager.this.getUart4CanBox() == null || CanManager.this.getCanProtocal() == null) {
                return;
            }
            if (i != -125 && CanManager.this.isCallActive()) {
                // BT call on screen: no C0/C3/CB of other sources (see onCanSourceChange(int)).
                CanManager.this.logCallDefer(i);
                return;
            }
            if (i == -128 || i == -127) {
                boolean wasOff = (CanManager.this.mLastSrc == -1 || CanManager.this.mLastSrc == 255);
                if (CanManager.this.mLastSrc != i) {
                    onCanSourceChange(i);
                }
                if (absMediaInfo instanceof MediaInfo) {
                    MediaInfo mediaInfo = (MediaInfo) absMediaInfo;
                    CanManager.this.mediaInfo = mediaInfo;
                    CanProtocalUtil.requestMediaInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), mediaInfo, CanManager.this.mCarVersionKey);
                    queueId3(mediaInfo, wasOff);
                    return;
                }
                return;
            }
            if (i == 21) {
                // Native i-MID BT Audio mode (C0 0B 30): AVRCP metadata is NEVER forwarded as C3/CB (RAISE box freezes).
                return;
            }
            if (i != -125) {
                if (i == 4 && (absMediaInfo instanceof RadioInfo)) {
                    boolean switched = (CanManager.this.mLastSrc != 4);
                    if (switched) {
                        onCanSourceChange(4);
                    }
                    final RadioInfo radioInfo = (RadioInfo) absMediaInfo;
                    if (radioInfo.getFrequency() <= 0) {
                        // mRadio starts as new RadioInfo() (frequency 0): wake/end-of-call re-sends would show "FM1 0".
                        CanMonitorLogger.log("TX_RADIO", "SKIP freq<=0 band=" + radioInfo.getBandType() + " (no frequency received yet)");
                        return;
                    }
                    CanProtocalUtil.requestRadioSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), radioInfo);
                    if (switched) {
                        CanManager.this.mHandler.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                if (CanManager.this.mLastSrc == 4) {
                                    CanProtocalUtil.requestRadioSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), radioInfo);
                                }
                            }
                        }, 200L);
                    }
                    return;
                }
                return;
            }
            if (absMediaInfo instanceof BtInfo) {
                BtInfo btInfo = (BtInfo) absMediaInfo;
                CanManager.this.observeBtDeviceName(btInfo);
                byte b = btInfo.getmBtState();
                CanMonitorLogger.log("BT", "state=" + b + " lastSrc=" + CanManager.this.mLastSrc + " num=" + btInfo.getmNumber());
                if (b == 0 || b == 1 || b == 5) {
                    CanManager.this.mBtTimeTask.stopTask();
                    CanManager.this.mCallDeferLogged = false;
                    String idleKey = "idle" + b;
                    // Only on the phone screen (else C3 04 drops the radio station / hits BTA mode), and once per state.
                    if (CanManager.this.mLastSrc == -125 && !idleKey.equals(CanManager.this.mCallTxKey)) {
                        CanManager.this.mCallTxKey = idleKey;
                        try {
                            int nodev = b == 0 ? CanManager.this.btNoDeviceStatus() : -1;
                            if (nodev >= 0) {
                                CanProtocalUtil.requestBtStatusRaw(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) nodev);
                            } else {
                                CanProtocalUtil.requestBtStatusSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), btInfo);
                            }
                        } catch (Exception ignored) {
                        }
                    }
                    return;
                }
                // Call ringing (2) / dialing (3) / talking (4): native i-MID phone screen (C0 05 40, sent once).
                if (CanManager.this.mLastSrc != -125) {
                    onCanSourceChange(-125);
                }
                String num = sanitizeAscii(btInfo.getmBtCallName(), 31);
                if (num == null) {
                    num = sanitizeAscii(btInfo.getmNumber(), 31);
                }
                // Every BT broadcast (status, number, phone info) re-entered here: send C3 + CB 1 only when the call
                // state or the caller text actually changed.
                String key = b + "|" + num;
                if (!key.equals(CanManager.this.mCallTxKey)) {
                    CanManager.this.mCallTxKey = key;
                    try {
                        CanProtocalUtil.requestBtStatusSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), btInfo);
                    } catch (Exception ignored) {
                    }
                    if (num != null) {
                        try {
                            CanProtocalUtil.requestID3Setting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), 1, num, CanManager.this.mCarVersionKey);
                        } catch (Exception ignored) {
                        }
                    }
                }
                if (b == 4) {
                    // TimeTask.startTask() is not idempotent: each call started another 1 s chain (N chains => N CB 07
                    // frames per second and a clock running N times too fast). Start only if not already running.
                    if (!CanManager.this.mBtTimeTask.mHandler.hasMessages(TimeTask.MSG_TIME_COUNT)) {
                        CanManager.this.mBtTimeTask.startTask();
                    }
                } else {
                    CanManager.this.mBtTimeTask.stopTask();
                }
            }
        }
    };
    public IDateTimeManager.ITimeChangeListener mTimeLister = new IDateTimeManager.ITimeChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.4
        @Override // com.nwd.can.service.abs.manager.IDateTimeManager.ITimeChangeListener
        public void onTimeChange() {
            CanProtocalUtil.requestTimeSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), DateUtil.getInstance(CanManager.this.mContext));
        }
    };
    public IVolumeManager.ICanVolumeChangeListener mVolumeChangeLister = new IVolumeManager.ICanVolumeChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.5
        @Override // com.nwd.can.service.abs.manager.IVolumeManager.ICanVolumeChangeListener
        public void onVolumeStatusChange(boolean z, int i) {
            if (CanMonitorLogger.fyt(CanMonitorLogger.FYT_VOLUME)) {
                // FYT encoding (com.syu.ms k0/c0.D0): clamp 0..36, bit7 = mute (volume kept in the low bits).
                int v = Math.max(0, Math.min(i, 36));
                int b = (z || v == 0) ? (v | 0x80) : v;
                CanMonitorLogger.log("TX_VOL", "FYT vol=" + i + " mute=" + z + " byte=" + String.format("%02X", b));
                CanProtocalUtil.requestValumeInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) b);
                return;
            }
            if (z) {
                CanProtocalUtil.requestValumeInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 0);
            } else {
                CanProtocalUtil.requestValumeInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) i);
            }
        }
    };
    public IStatusManager.IStatusChangeListener mStatusLister = new IStatusManager.IStatusChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.6
        @Override // com.nwd.can.service.abs.manager.IStatusManager.IStatusChangeListener
        public void onStatusChange(byte b, boolean z) {
            if (b == 1 && z) {
                AbsCanProtocalUtil.requestCanBoxConnect(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) -127, z);
                if (CanMonitorLogger.fyt(CanMonitorLogger.FYT_REQ)) {
                    // FYT #5 (com.syu.ms j0/j3$f): data requests when the box connects.
                    CanProtocalUtil.requestRawFrame(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) -112, (byte) 22, (byte) 0);
                    CanProtocalUtil.requestRawFrame(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) -112, (byte) 113, (byte) 0);
                }
                CanProtocalUtil.requestTimeSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), DateUtil.getInstance(CanManager.this.mContext));
                CanProtocalUtil.mCentralState.mUser_DateFormat_ls = ShareUtil.getData(CanManager.this.mContext, "mUser_DateFormat_ls");
                CanProtocalUtil.mCentralState.mSettingType = 925;
                CanProtocalUtil.requestCentralSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanProtocalUtil.mCentralState, null);
                try {
                    CanSourceManager sm = CanSourceManager.getInstance(CanManager.this.mContext);
                    if (sm != null && sm.mPowerState == 1) {
                        // The box (re)connected and knows nothing: forget what was sent so the re-sync is not dedup'ed.
                        CanManager.this.mLastSrc = -1;
                        CanManager.this.mCallTxKey = null;
                        if (CanManager.this.isCallActive()) {
                            CanManager.this.mSourceChangeListener.onCanSourceChange(-125);
                            CanManager.this.mSourceChangeListener.onCanSourceChange(-125, sm.mBtInfo);
                        } else {
                            int src = sm.mSourceId;
                            if (src != -1 && src != 0 && src != 32) {
                                CanManager.this.mSourceChangeListener.onCanSourceChange(src);
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
                return;
            }
            if (b == 2) {
                CanMonitorLogger.log("REVERSE", "engaged=" + z);
                if (!z && CanManager.this.mSafeAssistView != null) {
                    CanManager.this.mSafeAssistView.showLeftView(false);
                    CanManager.this.mSafeAssistView.showRightView(false);
                }
                CanProtocalUtil.requestCameraModeSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) CanDBUtil.getCameraCurrentState(CanManager.this.mContext), CanManager.this.mCarVersionKey);
            }
        }
    };
    public IAirManager.IAcClickListener mAirClickLister = new IAirManager.IAcClickListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.7
        @Override // com.nwd.can.service.abs.manager.IAirManager.IAcClickListener
        public void onAcClick(byte b) {
            CanManager.this.mAirConditionState.mSettingType = b;
            CanManager canManager = CanManager.this;
            canManager.requestAcSetting(canManager.mAirConditionState);
        }
    };
    public IMapManager.OnMapInfoChangedListener onMapListener = new IMapManager.OnMapInfoChangedListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.8
        @Override // com.nwd.can.service.abs.manager.IMapManager.OnMapInfoChangedListener
        public void onMapInfoChanged(int i, int i2, int i3, int i4, int i5) {
            CanProtocalUtil.requestNaviSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), i, i2);
        }
    };
    public CanGpsManager.OnGpsStatusChangeListener mGpsStatusLister = new CanGpsManager.OnGpsStatusChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.9
        @Override // com.nwd.can.service.impl.manager.nwd.CanGpsManager.OnGpsStatusChangeListener
        public void onDirectionChanged(byte b) {
            CanProtocalUtil.requestDirectionSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), b);
        }

        @Override // com.nwd.can.service.impl.manager.nwd.CanGpsManager.OnGpsStatusChangeListener
        public void onLocationChanged(Location location) {
        }
    };
    public IVoiceCommandManager.IOnAcVoiceCommandReceiveListener mAcVoiceCmdLister = new IVoiceCommandManager.IOnAcVoiceCommandReceiveListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.10
        @Override // com.nwd.can.service.abs.manager.IVoiceCommandManager.IOnAcVoiceCommandReceiveListener
        public void onExecuteAcVoiceCommand(AirConditionState airConditionState) {
            CanProtocalUtil.requestAcVoiceSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), airConditionState);
        }
    };
    public IVoiceCommandManager.IOnCanVoiceCommandReceiveListener mCanVoiceCmdLister = new IVoiceCommandManager.IOnCanVoiceCommandReceiveListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.11
        @Override // com.nwd.can.service.abs.manager.IVoiceCommandManager.IOnCanVoiceCommandReceiveListener
        public void onExecuteVoiceCommand(String str, byte b, int i) {
            if (str.equals(CanVoiceCommand.ACTION_WINDOW_SPEECH)) {
                CanProtocalUtil.requestWindowSpeechSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), b, i);
            }
        }
    };
    public IReqDataManager.IReqCarTypeListener mIReqCarTypeListener = new IReqDataManager.IReqCarTypeListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.12
        @Override // com.nwd.can.service.abs.manager.IReqDataManager.IReqCarTypeListener
        public void onReqCarType(byte b) {
            CanProtocalUtil.requestCarTypeSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), b);
        }
    };
    public IReqDataManager.IReqTrackListener mIReqTrackListener = new IReqDataManager.IReqTrackListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.13
        @Override // com.nwd.can.service.abs.manager.IReqDataManager.IReqTrackListener
        public void onReqTrack() {
            AbsCanProtocalUtil.requestFrameData(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) -112, (byte) 41);
        }
    };
    public CommonUiOperationCallback mUiOperationCallback = new CommonUiOperationCallback() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.14
        @Override // com.nwd.can.setting.ui.common.callback.CommonUiOperationCallback
        public void onCameraChangeMode(byte b) {
            if (b != 4) {
                CanProtocalUtil.requestCameraModeSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), b, CanManager.this.mCarVersionKey);
                return;
            }
            BackLightChangeView backLightChangeView = new BackLightChangeView(CanManager.this.mContext);
            backLightChangeView.showView();
            backLightChangeView.setMax(10);
        }

        @Override // com.nwd.can.setting.ui.common.callback.CommonUiOperationCallback
        public void onTouchChange(int i, int i2) {
            CanProtocalUtil.requestTouchSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (i * 1024) / CanUtil.getDisplayMetricsWidth(CanManager.this.mContext), (i2 * 1000) / CanUtil.getDisplayMetricsHeight(CanManager.this.mContext));
        }
    };
    public IVoiceStatusManager.IVoiceStatusListener mVoiceStatusListener = new IVoiceStatusManager.IVoiceStatusListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.15
        @Override // com.nwd.can.service.abs.manager.IVoiceStatusManager.IVoiceStatusListener
        public void onVoiceStatusChange(byte b, boolean z) {
            if (b != 1) {
                return;
            }
            CanProtocalUtil.requestNaviSoundSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), z);
        }
    };
    public TimeTask mBtTimeTask = new TimeTask(new TimeTask.OnTimeChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda.raise.CanManager.16
        @Override // com.nwd.can.service.util.task.TimeTask.OnTimeChangeListener
        public void onTimeChange(int i, int i2, int i3, String[] strArr, String str) {
            // CB 07 (call duration) only while the i-MID is on the phone screen. A leftover chain in BT Audio mode
            // (C0 0B 30) would send CB frames there, which freezes the RAISE box.
            CanSourceManager sm = CanSourceManager.getInstance(CanManager.this.mContext);
            boolean onPhone = sm != null && sm.mPowerState != 0 && CanManager.this.isCallActive()
                    && CanManager.this.mLastSrc == -125;
            if (!onPhone) {
                CanManager.this.mBtTimeTask.stopTask();
                CanMonitorLogger.log("TX_BT", "call timer stopped (not on phone screen)");
                return;
            }
            CanProtocalUtil.requestBtTimeSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), i, i2, i3);
        }
    });

    // =====================================================================================================
    // BT device name on the i-MID in Bluetooth Audio ("BTA") mode.  EXPERIMENTAL - feature flag, OFF by default.
    //
    // Hypothesis under test (NOT confirmed by any code or hardware test): after C0 0B 30 (BT Music), a single
    // 0xCB type-1 frame (ASCII + 0x0F terminator) carrying the phone name makes the i-MID show it next to "BTA".
    //
    // Enable : create an empty file  Download/can_btname.on   on the head unit (internal storage) and re-select BT Music.
    // Disable: delete that file, or create  Download/can_btname.off  (OFF always wins over ON).
    // Default: BT_NAME_DEFAULT_ENABLED = false (no file => feature fully inert, no extra frame, no extra log).
    //
    // Never sends 0xC3, never sends 0xCB types 2/3/4/5, never loops: at most ONE frame per BT Music activation,
    // plus one more only if the name changes while BT Music stays selected.
    // =====================================================================================================
    private static final boolean BT_NAME_DEFAULT_ENABLED = false;
    private static final String BT_NAME_FLAG_ON = "can_btname.on";
    private static final String BT_NAME_FLAG_OFF = "can_btname.off";
    private static final int MSG_SEND_BT_NAME = 20;
    private static final int MSG_NAV_TEST = 21;
    private static final long BT_NAME_MIN_DELAY_MS = 400L;
    private static final int BT_NAME_MAX_CHARS = 15;
    private static final int[] BT_NAME_PROFILES = {11, 16, 2, 1}; // A2DP_SINK(hidden), HEADSET_CLIENT(hidden), A2DP, HEADSET
    private boolean mBtNameActive = false;
    private int mBtNameGen = 0;
    private long mBtNameSelTime = 0L;
    private String mBtNameLive = null;
    private String mBtNameStale = null;
    private String mBtNameSent = null;
    private String mBtNamePending = null;
    private String mBtNamePendingOrigin = "";
    private int mBtNamePrevState = 0;
    private boolean mBtNameProxyBusy = false;
    private long mBtNameProxyTs = 0L;

    // =====================================================================================================
    // BT Call / BT Music on the i-MID (native modes): phone screen C0 05 40, BT Audio C0 0B 30.
    // =====================================================================================================
    /** Last source frame family sent to the box (-125 phone, 21 BT Audio, 4 radio, -128/-127 USB/video, 255/-1 off). */
    int mLastSrc = -1;
    /** Last "state|caller" sent on the phone screen (dedups C3 + CB 1 across the many BT broadcasts of one call). */
    String mCallTxKey = null;
    boolean mCallDeferLogged = false;

    /** Ringing (2), dialing (3) or talking (4), read live from the single BT state owned by CanSourceManager. */
    boolean isCallActive() {
        try {
            CanSourceManager sm = CanSourceManager.getInstance(this.mContext);
            if (sm == null || sm.mBtInfo == null) {
                return false;
            }
            byte s = sm.mBtInfo.getmBtState();
            return s >= 2 && s <= 4;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * EXPERIMENT, OFF by default: "no phone connected" screen. Create Download/can_bt_nodev.on containing the C3 status
     * byte to try (decimal, e.g. "0" or "5"; empty file = 0). Used only when BT is disconnected (state 0) AND the i-MID
     * is on the phone screen (C0 05 40), where C3 is already accepted. Never in BT Audio mode. Returns -1 when off.
     */
    int btNoDeviceStatus() {
        try {
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File f = dir != null ? new File(dir, "can_bt_nodev.on") : null;
            if (f == null || !f.exists()) {
                return -1;
            }
            int v = 0;
            if (f.length() > 0 && f.length() < 32) {
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                try {
                    byte[] buf = new byte[(int) f.length()];
                    int n = in.read(buf);
                    String txt = n > 0 ? new String(buf, 0, n, "US-ASCII").trim() : "";
                    if (!txt.isEmpty()) {
                        v = Integer.parseInt(txt);
                    }
                } finally {
                    in.close();
                }
            }
            return (v >= 0 && v <= 255) ? v : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    void logCallDefer(int src) {
        if (!this.mCallDeferLogged) {
            this.mCallDeferLogged = true;
            CanMonitorLogger.log("SRC", "defer src=" + src + " (BT call on i-MID phone screen; restored when the call ends)");
        }
    }

    private boolean isBtNameEnabled() {
        try {
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (dir != null) {
                if (new File(dir, BT_NAME_FLAG_OFF).exists()) {
                    return false;
                }
                if (new File(dir, BT_NAME_FLAG_ON).exists()) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return BT_NAME_DEFAULT_ENABLED;
    }

    /** ASCII-only (0x20..0x7E), accents removed (NFD), no emoji/control chars, trimmed, max 15 chars. Null if empty. */
    static String sanitizeBtName(String raw) {
        return sanitizeAscii(raw, BT_NAME_MAX_CHARS);
    }

    /**
     * CB type 1 is ASCII: "João" used to go out as "Jo?o". Accents removed (NFD), only 0x20..0x7E kept, spaces
     * collapsed, trimmed, max chars. Null if nothing printable is left (e.g. the "  " placeholder of an idle BtInfo).
     */
    static String sanitizeAscii(String raw, int max) {
        if (raw == null) {
            return null;
        }
        String decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder();
        boolean lastSpace = true;
        for (int i = 0; i < decomposed.length(); i++) {
            char c = decomposed.charAt(i);
            int type = Character.getType(c);
            if (type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK || type == Character.ENCLOSING_MARK) {
                continue;
            }
            if (c == ' ' || c == '\t' || c == 160) {
                if (!lastSpace) {
                    sb.append(' ');
                    lastSpace = true;
                }
            } else if (c > ' ' && c <= '~') {
                sb.append(c);
                lastSpace = false;
            }
        }
        String out = sb.toString().trim();
        if (out.length() > max) {
            out = out.substring(0, max).trim();
        }
        return out.isEmpty() ? null : out;
    }

    /** Called from the BT-status branch of the source listener: keeps track of the phone name (broadcast origin). */
    private void observeBtDeviceName(BtInfo btInfo) {
        try {
            if (btInfo == null || !isBtNameEnabled()) {
                return;
            }
            int st = btInfo.getmBtState();
            String name = sanitizeBtName(btInfo.getmBtDeviceName());
            if (this.mBtNamePrevState >= 1 && st == 0) {
                // Real disconnection (HFP down). The name kept by CanBtStatusManager is stale from now on.
                this.mBtNameStale = this.mBtNameLive != null ? this.mBtNameLive : name;
                this.mBtNameLive = null;
                this.mBtNameSent = null;
                this.mBtNamePending = null;
                this.mHandler.removeMessages(MSG_SEND_BT_NAME);
                CanMonitorLogger.log("TX_BTNAME", "EVENT bt_disconnected state=" + this.mBtNamePrevState + "->0, name cleared, no frame sent");
            } else if (this.mBtNamePrevState == 0 && st >= 1) {
                this.mBtNameStale = null;
            }
            this.mBtNamePrevState = st;
            if (name == null || name.equals(this.mBtNameStale)) {
                return;
            }
            if (!name.equals(this.mBtNameLive)) {
                this.mBtNameLive = name;
                CanMonitorLogger.log("TX_BTNAME", "EVENT name_from_broadcast name=" + name + " btState=" + st + " btaActive=" + this.mBtNameActive);
                if (this.mBtNameActive) {
                    scheduleBtNameSend(name, "broadcast", this.mBtNameGen);
                }
            }
        } catch (Throwable t) {
            CanMonitorLogger.log("TX_BTNAME", "ERR observe " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    /** Called right after C0 0B 30 (source 21) was sent. */
    private void onBtMusicSourceSelected() {
        try {
            if (!isBtNameEnabled()) {
                this.mBtNameActive = false;
                return;
            }
            this.mBtNameActive = true;
            this.mBtNameGen++;
            this.mBtNameSent = null;
            this.mBtNamePending = null;
            this.mBtNameSelTime = SystemClock.uptimeMillis();
            this.mHandler.removeMessages(MSG_SEND_BT_NAME);
            CanMonitorLogger.log("TX_BTNAME", "EVENT bta_selected src=21 (C0 0B 30 already sent) gen=" + this.mBtNameGen);
            String name = this.mBtNameLive;
            if (name == null) {
                CanSourceManager sm = CanSourceManager.getInstance(this.mContext);
                if (sm != null && sm.mBtInfo != null) {
                    String fromInfo = sanitizeBtName(sm.mBtInfo.getmBtDeviceName());
                    if (fromInfo != null && !fromInfo.equals(this.mBtNameStale)) {
                        this.mBtNameLive = fromInfo;
                        name = fromInfo;
                    }
                }
            }
            if (name != null) {
                scheduleBtNameSend(name, "broadcast", this.mBtNameGen);
            } else {
                CanMonitorLogger.log("TX_BTNAME", "EVENT no_broadcast_name -> trying Android Bluetooth API");
                queryAndroidBtName(this.mBtNameGen, 0);
            }
        } catch (Throwable t) {
            CanMonitorLogger.log("TX_BTNAME", "ERR select " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    private void cancelBtNameSession(String reason) {
        try {
            this.mBtNameActive = false;
            this.mBtNameGen++;
            this.mBtNameSent = null;
            this.mBtNamePending = null;
            this.mHandler.removeMessages(MSG_SEND_BT_NAME);
            CanMonitorLogger.log("TX_BTNAME", "EVENT bta_left " + reason + " pending frame cancelled");
        } catch (Throwable ignored) {
        }
    }

    private void scheduleBtNameSend(String name, String origin, int gen) {
        this.mBtNamePending = name;
        this.mBtNamePendingOrigin = origin;
        long elapsed = SystemClock.uptimeMillis() - this.mBtNameSelTime;
        long delay = Math.max(BT_NAME_MIN_DELAY_MS - elapsed, 0L);
        this.mHandler.removeMessages(MSG_SEND_BT_NAME);
        this.mHandler.sendMessageDelayed(this.mHandler.obtainMessage(MSG_SEND_BT_NAME, gen, 0), delay);
        CanMonitorLogger.log("TX_BTNAME", "SCHEDULE origin=" + origin + " name=" + name + " delayMs=" + delay);
    }

    /** Handler target (MSG_SEND_BT_NAME). Sends one 0xCB type-1 frame, only if still in BT Music and the name changed. */
    private void sendBtDeviceName(int gen) {
        try {
            if (gen != this.mBtNameGen || !this.mBtNameActive) {
                CanMonitorLogger.log("TX_BTNAME", "SKIP stale message (left BT Music or new session)");
                return;
            }
            if (!isBtNameEnabled()) {
                CanMonitorLogger.log("TX_BTNAME", "SKIP flag turned OFF");
                return;
            }
            String name = this.mBtNamePending;
            if (name == null || name.isEmpty()) {
                CanMonitorLogger.log("TX_BTNAME", "SKIP empty name");
                return;
            }
            if (name.equals(this.mBtNameSent)) {
                CanMonitorLogger.log("TX_BTNAME", "SKIP unchanged name=" + name);
                return;
            }
            if (CanProtocalUtil.requestBtDeviceNameSetting(getUart4CanBox(), getCanProtocal(), name, this.mBtNamePendingOrigin)) {
                this.mBtNameSent = name;
            }
        } catch (Throwable t) {
            CanMonitorLogger.log("TX_BTNAME", "ERR send " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    /**
     * Fallback when no broadcast name exists: asks the Android Bluetooth stack for a connected device, trying
     * profiles in order A2DP_SINK(11), HEADSET_CLIENT(16), A2DP(2), HEADSET(1). Asynchronous, no timers; needs only
     * android.permission.BLUETOOTH (declared). On Android 12+ BLUETOOTH_CONNECT would be required (SecurityException
     * is caught and logged). On NWD units whose Bluetooth is an external module the stack may know no device at all.
     */
    private void queryAndroidBtName(final int gen, final int index) {
        try {
            if (index >= BT_NAME_PROFILES.length) {
                this.mBtNameProxyBusy = false;
                CanMonitorLogger.log("TX_BTNAME", "SKIP no connected device found via Android API");
                return;
            }
            long now = SystemClock.uptimeMillis();
            if (index == 0 && this.mBtNameProxyBusy && now - this.mBtNameProxyTs < 5000L) {
                CanMonitorLogger.log("TX_BTNAME", "SKIP android query already running");
                return;
            }
            final BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (adapter == null || !adapter.isEnabled()) {
                this.mBtNameProxyBusy = false;
                CanMonitorLogger.log("TX_BTNAME", "SKIP android BluetoothAdapter missing/disabled");
                return;
            }
            this.mBtNameProxyBusy = true;
            this.mBtNameProxyTs = now;
            final int profile = BT_NAME_PROFILES[index];
            boolean requested = adapter.getProfileProxy(this.mContext, new BluetoothProfile.ServiceListener() {
                @Override // android.bluetooth.BluetoothProfile.ServiceListener
                public void onServiceConnected(int p, BluetoothProfile proxy) {
                    String found = null;
                    try {
                        List<BluetoothDevice> devices = proxy.getConnectedDevices();
                        if (devices != null && !devices.isEmpty() && devices.get(0) != null) {
                            found = sanitizeBtName(devices.get(0).getName());
                        }
                    } catch (Throwable t) {
                        CanMonitorLogger.log("TX_BTNAME", "ERR android profile=" + p + " " + t.getClass().getSimpleName());
                    }
                    try {
                        adapter.closeProfileProxy(p, proxy);
                    } catch (Throwable ignored) {
                    }
                    final String result = found;
                    CanManager.this.mHandler.post(new Runnable() {
                        @Override // java.lang.Runnable
                        public void run() {
                            CanManager.this.onAndroidBtNameResult(gen, index, profile, result);
                        }
                    });
                }

                @Override // android.bluetooth.BluetoothProfile.ServiceListener
                public void onServiceDisconnected(int p) {
                }
            }, profile);
            if (!requested) {
                CanMonitorLogger.log("TX_BTNAME", "EVENT android profile=" + profile + " not available, next");
                queryAndroidBtName(gen, index + 1);
            }
        } catch (Throwable t) {
            this.mBtNameProxyBusy = false;
            CanMonitorLogger.log("TX_BTNAME", "ERR android query " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    private void onAndroidBtNameResult(int gen, int index, int profile, String name) {
        try {
            if (gen != this.mBtNameGen || !this.mBtNameActive) {
                this.mBtNameProxyBusy = false;
                return;
            }
            if (this.mBtNameLive != null) {
                this.mBtNameProxyBusy = false;
                CanMonitorLogger.log("TX_BTNAME", "SKIP android result ignored, broadcast name already known");
                return;
            }
            if (name != null && !name.equals(this.mBtNameStale)) {
                this.mBtNameProxyBusy = false;
                scheduleBtNameSend(name, "android_api:profile=" + profile, gen);
                return;
            }
            queryAndroidBtName(gen, index + 1);
        } catch (Throwable t) {
            this.mBtNameProxyBusy = false;
            CanMonitorLogger.log("TX_BTNAME", "ERR android result " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    private void saveCentralEnable() {
        String str;
        CentralState centralState = new CentralState();
        if (this.mCarVersionKey.contains("carversion_honda_accord_2016") || this.mCarVersionKey.contains("carversion_honda_accord_2014")) {
            centralState.mUser_SoundHornWithRemoteLower_cb = (byte) 1;
            centralState.mUser_SoundHornWithRemoteLower_cb_title = getString(R.string.central_fuel_consumption_display_background_lighting);
            centralState.mMeter_MeterLight_ls = (byte) 1;
            centralState.mMeter_MeterLight_ls_title = getString(R.string.mCamera_BrightnessControl_ls);
            centralState.mMeter_MeterLight_value = "-5,-4,-3,-2,-1,0,1,2,3,4,5:0,1,2,3,4,5,6,7,8,9,10";
            centralState.mMeter_WiperLightsDisplay_ls = (byte) 1;
            centralState.mMeter_WiperLightsDisplay_ls_title = getString(R.string.mCamera_ContrastControl_sb);
            centralState.mMeter_WiperLightsDisplay_ls_value = "-5,-4,-3,-2,-1,0,1,2,3,4,5:0,1,2,3,4,5,6,7,8,9,10";
            centralState.mMeter_IcyRoadWarning_ls = (byte) 1;
            centralState.mMeter_IcyRoadWarning_ls_title = getString(R.string.mCamera_SaturationControl_sb);
            centralState.mMeter_IcyRoadWarning_ls_value = "-5,-4,-3,-2,-1,0,1,2,3,4,5:0,1,2,3,4,5,6,7,8,9,10";
            centralState.mLock_TrunkAutoUnlockDistance_ls = (byte) 1;
            centralState.mLock_TrunkAutoUnlockDistance_ls_title = getString(R.string.central_voice_broadcast) + getString(R.string.amp_volume);
            StringBuilder sb = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_state_low, sb, ",", R.string.array_state_high);
            sb.append(":0,1");
            centralState.mLock_TrunkAutoUnlockDistance_value = sb.toString();
        } else {
            centralState.mVol_TipVol_ls = (byte) 1;
            StringBuilder sb2 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_state_low, sb2, ",", R.string.array_state_high);
            sb2.append(":0,1");
            centralState.mVol_TipVol_value = sb2.toString();
        }
        if (this.mCarVersionKey.equals(ICommonParams.CarVersions.HONDA_CIVIC_23_EHEV)) {
            centralState.mUser_TmpsAssist_cb = (byte) 1;
            centralState.mUser_TmpsAssist_cb_title = getString(R.string.central_predictive_energy_save);
        }
        centralState.mCon_TripB_ResetTiming_ls = (byte) 1;
        centralState.mCon_TripA_ResetTiming_ls = (byte) 1;
        centralState.mCon_AdjustOutsideTemp_ls = (byte) 1;
        centralState.mCon_AdjustOutsideTemp_value = "-3,-2,-1,0,1,2,3:2,3,4,5,6,7,8";
        centralState.mLight_HeadlightSensitivity_ls = (byte) 1;
        StringBuilder sb3 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_state_low_min, sb3, ",", R.string.array_state_low);
        GeneratedOutlineSupport.outline96(sb3, ",", this, R.string.array_state_middle, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_state_high, sb3, ",", R.string.array_state_high_max);
        sb3.append(":0,1,2,3,4");
        centralState.mLight_HeadlightSensitivity_value = sb3.toString();
        centralState.mLight_HeadlampAutoOffTime_ls = (byte) 1;
        StringBuilder sb4 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_second0, sb4, ",", R.string.array_second15);
        GeneratedOutlineSupport.outline96(sb4, ",", this, R.string.array_second30, ",");
        sb4.append(getString(R.string.array_second60));
        sb4.append(":0,1,2,3");
        centralState.mLight_HeadlampAutoOffTime_value = sb4.toString();
        centralState.mLight_CarLightDelay_ls = (byte) 1;
        StringBuilder sb5 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_second15, sb5, ",", R.string.array_second30);
        sb5.append(",");
        sb5.append(getString(R.string.array_second60));
        sb5.append(":0,1,2");
        centralState.mLight_CarLightDelay_value = sb5.toString();
        centralState.mLock_RemoteLockFeedBack_cb = (byte) 1;
        centralState.mLock_NoKeyUnlock_ls = (byte) 1;
        StringBuilder sb6 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_door_driver, sb6, ",", R.string.array_door_all);
        sb6.append(":0,1");
        centralState.mLock_NoKeyUnlock_value = sb6.toString();
        centralState.mLock_AutoLockTime_ls = (byte) 1;
        centralState.mLock_AutoLockTime_ls_title = getString(R.string.mLock_AutoReLockTime_ls);
        StringBuilder sb7 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_second30, sb7, ",", R.string.array_second60);
        sb7.append(",");
        sb7.append(getString(R.string.array_second90));
        sb7.append(":0,1,2");
        centralState.mLock_AutoLockTime_value = sb7.toString();
        centralState.mLock_AutoDoorUnLock_ls = (byte) 1;
        centralState.mLock_AutoLock_ls = (byte) 1;
        StringBuilder sb8 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_with_vehicle_speed, sb8, ",", R.string.array_with_shift_from_p);
        sb8.append(",");
        sb8.append(getString(R.string.array_state_close));
        sb8.append(":0,1,2");
        centralState.mLock_AutoLock_value = sb8.toString();
        centralState.mLock_KeyUnlockVolume_cb = (byte) 1;
        centralState.mLock_StartCarByRemote_cb = (byte) 1;
        centralState.mLock_UnLockMode_ls = (byte) 1;
        centralState.mLight_FlashLightLock_cb = (byte) 1;
        centralState.mLight_AutoLightingSensitivity_ls = (byte) 1;
        centralState.mVol_WarningTipVol_ls = (byte) 1;
        StringBuilder sb9 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_state_high, sb9, ",", R.string.array_state_middle);
        sb9.append(",");
        sb9.append(getString(R.string.array_state_low));
        sb9.append(":0,1,2");
        centralState.mVol_WarningTipVol_value = sb9.toString();
        centralState.mCon_FuelBacklight_cb = (byte) 1;
        centralState.mCon_NewMessageNotification_cb = (byte) 1;
        centralState.mUnit_Speed_ls = (byte) 1;
        centralState.mCon_Tachometer_cb = (byte) 1;
        centralState.mLock_AutoLockAfterLeave_cb = (byte) 1;
        centralState.mAss_WiperAutoStartLamp_cb = (byte) 1;
        centralState.mAss_EngineFunctionOnoff_cb = (byte) 1;
        centralState.mSafe_DetectionToneFrontCar_cb = (byte) 1;
        centralState.mCon_PauseLKASPrompt_cb = (byte) 1;
        centralState.mSafe_CollisionAssistAlarmSen_ls = (byte) 1;
        StringBuilder sb10 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_state_far, sb10, ",", R.string.array_state_middle);
        sb10.append(",");
        sb10.append(getString(R.string.array_state_near));
        sb10.append(":0,1,2");
        centralState.mSafe_CollisionAssistAlarmSen_value = sb10.toString();
        centralState.mSafe_LaneDepaAlarmSen_ls = (byte) 1;
        StringBuilder sb11 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_state_middle, sb11, ",", R.string.array_wide);
        sb11.append(",");
        sb11.append(getString(R.string.array_assist_warnning));
        sb11.append(":0,1,2");
        centralState.mSafe_LaneDepaAlarmSen_value = sb11.toString();
        centralState.mCon_TachometerSetting_cb = (byte) 1;
        centralState.mAss_DriverAttentionMonitor_ls = (byte) 1;
        centralState.mLock_RemoteSituationSet_ls = (byte) 1;
        centralState.mCon_OutHandleStart_ls = (byte) 1;
        centralState.mAss_TrafficSignRecognize_cb = (byte) 1;
        centralState.mAss_TrafficSignRecognize_cb_title = getString(R.string.mAss_TrafficSignRecognize_cb) + getString(R.string.icon);
        centralState.mSafe_TrafficCongestionAssistSystem_cb = (byte) 1;
        centralState.mSafe_TrafficCongestionAssistSystem_cb_title = getString(R.string.mAss_TrafficSignRecognize_cb);
        centralState.mCon_LookUpWarnning_cb = (byte) 1;
        centralState.mSeat_AutoMemoryRecall_cb = (byte) 1;
        centralState.mCamera_ElecWarnningSafeBelt_cb = (byte) 1;
        centralState.mCamera_StaticAssistLine_cb = (byte) 1;
        centralState.mCamera_MoveTraLine_cb = (byte) 1;
        centralState.mCamera_SingleWayBackImages_cb = (byte) 1;
        centralState.mCamera_SingleWayBackImages_cb_title = getString(R.string.mCamera_ShowCameraAfterReversing_cb);
        centralState.mCamera_CarLibWidth_ls = (byte) 1;
        centralState.mCamera_RearViewDynamicRemind_cb = (byte) 1;
        centralState.mUser_RearEntertainmentSystem_cb = (byte) 1;
        centralState.mVol_RadarAlarm_cb = (byte) 1;
        centralState.mLock_TrunkAutoOpen_cb = (byte) 1;
        centralState.mSeat_AutoMoveBackOut_cb = (byte) 1;
        centralState.mSeat_RearSeatReminder_cb = (byte) 1;
        centralState.mCamera_DefaultCameraMode_ls = (byte) 1;
        centralState.mCamera_CameraOpenBackView_ls = (byte) 1;
        centralState.mCamera_TurnSignalOpen360_cb = (byte) 1;
        centralState.mCamera_PresetParkingModeSetting_ls = (byte) 1;
        centralState.mCamera_BackParkingModeSetting_ls = (byte) 1;
        centralState.mCamera_CrossroadsMonitor_cb = (byte) 1;
        centralState.mLock_TrunkNokeyUnlock_cb = (byte) 1;
        centralState.mAss_AutoFoldMirror_cb = (byte) 1;
        centralState.mUser_TurningPointGuideSign_cb = (byte) 1;
        centralState.mMeter_MeterMode_ls = (byte) 1;
        StringBuilder sb12 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_close_display, sb12, ",", R.string.array_time_day);
        sb12.append(",");
        sb12.append(getString(R.string.array_time_night));
        sb12.append(":0,1,2");
        centralState.mMeter_MeterMode_value = sb12.toString();
        centralState.mMeter_MeterColor_ls = (byte) 1;
        StringBuilder sb13 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_color_blue, sb13, ",", R.string.array_color_amber);
        GeneratedOutlineSupport.outline96(sb13, ",", this, R.string.array_color_red, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_color_green, sb13, ",", R.string.array_color_violet);
        sb13.append(":0,1,2,3,4");
        centralState.mMeter_MeterColor_value = sb13.toString();
        centralState.mLock_RemoteWindowControl_cb = (byte) 1;
        centralState.mSafe_LineDrivAssisSettings_ls = (byte) 1;
        centralState.mLock_LockDelay_cb = (byte) 1;
        centralState.mLock_LockDelay_cb_title = getString(R.string.mLock_LockoutPreset_cb);
        centralState.mLight_HighBeamAssist_cb = (byte) 1;
        centralState.mLight_HighBeamAssist_cb_title = getString(R.string.mLight_AutoHighBeam_ls);
        centralState.mSafe_SpeedLimitAlarmValue_ls = 1;
        centralState.mSafe_SpeedLimitAlarmValue_value = "0km/h,5km/h,10km/h,15km/h:0,1,2,3";
        centralState.mSafe_LowSpeedWarning_ls = (byte) 1;
        centralState.mSafe_LowSpeedWarning_ls_title = getString(R.string.mSafe_SpeedLimitAlarmValue_ls);
        centralState.mSafe_LowSpeedWarning_value = "0km/h,3km/h,5km/h,10km/h:0,1,2,3";
        centralState.mSafe_FatigueDriveCheck_cb = (byte) 1;
        centralState.mSafe_FatigueDriveCheck_cb_title = getString(R.string.central_lockout_protection);
        centralState.mSafe_SpeedLimitAlarm_cb = (byte) 1;
        centralState.mReset_Maintain_bt = (byte) 1;
        centralState.mReset_All_bt = (byte) 1;
        centralState.mReset_Tpms_bt = (byte) 1;
        centralState.mMeter_BlindSpotView_ls = (byte) 1;
        centralState.mMeter_BlindSpotView_ls_title = getString(R.string.mSafe_BlindAreaCheck_cb);
        StringBuilder sb14 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_alarm_visual, sb14, ",", R.string.array_alarm_hear_visual);
        sb14.append(",");
        sb14.append(getString(R.string.array_state_close));
        sb14.append(":0,1,2");
        centralState.mMeter_BlindSpotView_ls_value = sb14.toString();
        centralState.mCamera_Reset_bt = (byte) 1;
        centralState.mMeter_MeterStyle_ls = (byte) 1;
        centralState.mMeter_MeterStyle_ls_title = getString(R.string.mMeter_MeterStyle_ls) + "-" + getString(R.string.array_adjust_add);
        StringBuilder sb15 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.item_mileage, sb15, ",", R.string.item_speed);
        GeneratedOutlineSupport.outline96(sb15, ",", this, R.string.array_state_close, ",");
        GeneratedOutlineSupport.outline69(this, R.string.item_turbo, sb15, ",", R.string.item_speeker);
        GeneratedOutlineSupport.outline96(sb15, ",", this, R.string.item_phone, ",");
        GeneratedOutlineSupport.outline69(this, R.string.sms_email, sb15, ",", R.string.tab_title_compass);
        sb15.append(",");
        sb15.append(getString(R.string.item_driving_support));
        sb15.append(":0,1,2,3,4,5,7,8,9");
        centralState.mMeter_MeterStyle_value = sb15.toString();
        centralState.mMeter_BackgroundLight_ls = (byte) 1;
        centralState.mMeter_BackgroundLight_ls_title = getString(R.string.mMeter_MeterStyle_ls) + "-" + getString(R.string.array_adjust_del);
        StringBuilder sb16 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.item_mileage, sb16, ",", R.string.item_speed);
        GeneratedOutlineSupport.outline96(sb16, ",", this, R.string.array_state_close, ",");
        GeneratedOutlineSupport.outline69(this, R.string.item_turbo, sb16, ",", R.string.item_speeker);
        GeneratedOutlineSupport.outline96(sb16, ",", this, R.string.item_phone, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_all, sb16, ",", R.string.sms_email);
        GeneratedOutlineSupport.outline96(sb16, ",", this, R.string.tab_title_compass, ",");
        sb16.append(getString(R.string.item_driving_support));
        sb16.append(":0,1,2,3,4,5,6,7,8,9");
        centralState.mMeter_BackgroundLight_value = sb16.toString();
        if (this.mCarVersionKey.equals(ICommonParams.CarVersions.HONDA_ACCORD_22)) {
            centralState.mAss_BackRadarSwitch_cb = (byte) 1;
            centralState.mAss_BackRadarSwitch_cb_title = getString(R.string.central_rear_parking_radar_sensor);
            centralState.mLamp_AmbientLightMode_ls = (byte) 1;
            StringBuilder sb17 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.central_recommended_color, sb17, ",", R.string.mMeter_ThemeColor_ls);
            sb17.append(":1,2");
            centralState.mLamp_AmbientLightMode_value = sb17.toString();
            centralState.mLamp_AmbientLighting_ls = (byte) 1;
            str = ":";
            centralState.mLamp_AmbientLighting_value = GeneratedOutlineSupport.outline25(1, 10, new StringBuilder(), ":", 1, 10);
            centralState.mLamp_AmbientStaticSetting_ls = 1;
            centralState.mLamp_AmbientStaticSetting_ls_title = getString(R.string.central_light_brightness);
            centralState.mLamp_AmbientStaticSetting_value = GeneratedOutlineSupport.outline25(1, 10, new StringBuilder(), ":", 1, 10);
            centralState.mLamp_AmbientColor_ls = 1;
            centralState.mLamp_AmbientColor_ls_title = getString(R.string.mMeter_ThemeColor_ls);
            StringBuilder sb18 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_color_hot_red, sb18, ",", R.string.array_color_warm_orange);
            GeneratedOutlineSupport.outline96(sb18, ",", this, R.string.array_color_bright_daylight, ",");
            GeneratedOutlineSupport.outline69(this, R.string.array_color_mountain_air, sb18, ",", R.string.array_color_arctic_ocean);
            GeneratedOutlineSupport.outline96(sb18, ",", this, R.string.array_color_blue_night, ",");
            GeneratedOutlineSupport.outline69(this, R.string.array_color_quiet_night_lavender, sb18, ",", R.string.array_color_milky_fog);
            GeneratedOutlineSupport.outline96(sb18, ",", this, R.string.array_color_pure_white, ",");
            sb18.append(getString(R.string.array_color_quiet_moonlight));
            sb18.append(str);
            centralState.mLamp_AmbientColor_value = GeneratedOutlineSupport.outline22(1, 10, sb18);
            centralState.mLamp_AmbientDynamicSwitch_cb = (byte) 1;
            centralState.mLamp_AmbientDynamicSwitch_cb_title = getString(R.string.central_recommended_color) + "-" + getString(R.string.array_color_red);
            centralState.mLamp_EnvironmentalLightSwitch_cb = (byte) 1;
            centralState.mLamp_EnvironmentalLightSwitch_cb_title = getString(R.string.central_recommended_color) + "-" + getString(R.string.array_color_orange);
            centralState.mLamp_AssociatedDrivingMode_cb = (byte) 1;
            centralState.mLamp_AssociatedDrivingMode_cb_title = getString(R.string.central_recommended_color) + "-" + getString(R.string.array_color_yellow);
            centralState.mLamp_MusicRhythm_cb = (byte) 1;
            centralState.mLamp_MusicRhythm_cb_title = getString(R.string.central_recommended_color) + "-" + getString(R.string.array_color_green);
            centralState.mLamp_BreathingLamp_cb = (byte) 1;
            centralState.mLamp_BreathingLamp_cb_title = getString(R.string.central_recommended_color) + "-" + getString(R.string.array_color_cyan);
            centralState.mLamp_LightDelay_cb = (byte) 1;
            centralState.mLamp_LightDelay_cb_title = getString(R.string.central_recommended_color) + "-" + getString(R.string.array_color_blue);
            centralState.mLamp_VehicleStart_cb = (byte) 1;
            centralState.mLamp_VehicleStart_cb_title = getString(R.string.central_recommended_color) + "-" + getString(R.string.array_color_purple);
            centralState.mUser_TouchPanelSensitivity_ls = (byte) 1;
            centralState.mUser_TouchPanelSensitivity_ls_title = getString(R.string.cockpit_automatic_cooling) + "-" + getString(R.string.icon);
            StringBuilder sb19 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_adjust_del, sb19, ",", R.string.array_adjust_add);
            sb19.append(":0,1");
            centralState.mUser_TouchPanelSensitivity_value = sb19.toString();
            centralState.mUser_SwcKeyDefine_ls = (byte) 1;
            centralState.mUser_SwcKeyDefine_ls_title = getString(R.string.cockpit_automatic_heating) + "-" + getString(R.string.icon);
            StringBuilder sb20 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_adjust_del, sb20, ",", R.string.array_adjust_add);
            sb20.append(":0,1");
            centralState.mUser_SwcKeyDefine_value = sb20.toString();
            centralState.mUser_CarType_ls = (byte) 1;
            centralState.mUser_CarType_ls_title = getString(R.string.cockpit_rapid_cooling) + "-" + getString(R.string.icon);
            StringBuilder sb21 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_adjust_del, sb21, ",", R.string.array_adjust_add);
            sb21.append(":0,1");
            centralState.mUser_CarType_value = sb21.toString();
            centralState.mUser_EngineGearbox_ls = (byte) 1;
            centralState.mUser_EngineGearbox_ls_title = getString(R.string.cockpit_quick_defrost) + "-" + getString(R.string.icon);
            StringBuilder sb22 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_adjust_del, sb22, ",", R.string.array_adjust_add);
            sb22.append(":0,1");
            centralState.mUser_EngineGearbox_value = sb22.toString();
            centralState.mUser_PanoramicSkylight_ls = 1;
            centralState.mUser_PanoramicSkylight_ls_title = getString(R.string.central_title_user) + " 1-" + getString(R.string.icon);
            StringBuilder sb23 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_adjust_del, sb23, ",", R.string.array_adjust_add);
            sb23.append(":0,1");
            centralState.mUser_PanoramicSkylight_value = sb23.toString();
            centralState.mUser_RemoteKeyControlSky_ls = (byte) 1;
            centralState.mUser_RemoteKeyControlSky_ls_title = getString(R.string.central_title_user) + " 2-" + getString(R.string.icon);
            StringBuilder sb24 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_adjust_del, sb24, ",", R.string.array_adjust_add);
            sb24.append(":0,1");
            centralState.mUser_RemoteKeyControlSky_value = sb24.toString();
            centralState.mUser_MovementEngineModel_ls = (byte) 1;
            centralState.mUser_MovementEngineModel_ls_title = getString(R.string.central_title_user) + " 3-" + getString(R.string.icon);
            StringBuilder sb25 = new StringBuilder();
            GeneratedOutlineSupport.outline69(this, R.string.array_adjust_del, sb25, ",", R.string.array_adjust_add);
            sb25.append(":0,1");
            centralState.mUser_MovementEngineModel_value = sb25.toString();
        } else {
            str = ":";
        }
        centralState.mAss_FrontRadarWarning_ls = (byte) 1;
        centralState.mAss_FrontRadarWarning_ls_title = getString(R.string.central_car_in_front_star_reminder);
        StringBuilder sb26 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_state_off, sb26, ",", R.string.array_state_advance);
        sb26.append(",");
        sb26.append(getString(R.string.array_normal));
        sb26.append(":0,1,2");
        centralState.mAss_FrontRadarWarning_ls_value = sb26.toString();
        centralState.mUnit_Oil_ls = (byte) 1;
        centralState.mUnit_Oil_value = "L/100km,km/L:0,1";
        centralState.mUser_DateFormat_ls = (byte) 1;
        centralState.mUser_DateFormat_ls_title = getString(R.string.central_car_left_right_rudder);
        StringBuilder sb27 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_left, sb27, ",", R.string.array_right);
        sb27.append(":0,1");
        centralState.mUser_DateFormat_ls_value = sb27.toString();
        centralState.mUser_LanguageSetting_ls = (byte) 1;
        StringBuilder sb28 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_language_chinese, sb28, ",", R.string.array_language_english);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_china_traditional, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_thailand, sb28, ",", R.string.array_language_malaysia);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_indonesian, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_korean, sb28, ",", R.string.array_language_german);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_italy, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_french, sb28, ",", R.string.array_language_spain);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_holland, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_sweden, sb28, ",", R.string.array_language_norwegian);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_denmark, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_portuguesa, sb28, ",", R.string.array_language_greek);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_poland, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_turkey, sb28, ",", R.string.array_language_russian);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_chech, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_hungarian, sb28, ",", R.string.array_language_romanian);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_slovenian, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_arabic, sb28, ",", R.string.array_language_bulgarian);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_hebrew, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_latvian, sb28, ",", R.string.array_language_lithuanian);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_serbian, ",");
        GeneratedOutlineSupport.outline69(this, R.string.array_language_croatian, sb28, ",", R.string.array_language_slovak);
        GeneratedOutlineSupport.outline96(sb28, ",", this, R.string.array_language_finland, str);
        centralState.mUser_LanguageSetting_ls_value = GeneratedOutlineSupport.outline22(0, 32, sb28);
        centralState.mUser_VentilationMode_cb = (byte) 1;
        centralState.mUser_VentilationMode_cb_title = getString(R.string.config_original_car_left_or_right_camera);
        centralState.mCamera_CameraMode_ls = (byte) 1;
        centralState.mCamera_CameraMode_ls_title = getString(R.string.array_host_source_state);
        centralState.mCamera_CameraMode_value = getString(R.string.array_not) + "AUX,AUX:0,1";
        centralState.mUnit_Temp_ls = (byte) 1;
        centralState.mUnit_Temp_value = "℃,℉:1,2";
        centralState.mUser_SOCBlance_ls = (byte) 1;
        centralState.mUser_SOCBlance_ls_title = getString(R.string.central_swc_mode) + "-" + getString(R.string.amp_volume);
        StringBuilder sb29 = new StringBuilder();
        GeneratedOutlineSupport.outline69(this, R.string.array_defalut, sb29, ",", R.string.key_press);
        sb29.append(",");
        sb29.append(getString(R.string.key_touch));
        sb29.append(":0,1,2");
        centralState.mUser_SOCBlance_value = sb29.toString();
        ShareUtil.saveCentralEnable(centralState, this.mContext);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public CanProducer getCanProducer() {
        return CanProducer.getInstance(CanProducer.ProtocalProducer.RAISE_2E, CanProducer.UART_BITRATE_38400);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public String getDataCategory(byte[] bArr) {
        if (bArr == null || getCanProtocal() == null) {
            return "";
        }
        byte dataType = getCanProtocal().getDataType(bArr);
        if (dataType != 3 && dataType != 4) {
            if (dataType != 20) {
                if (dataType != 38) {
                    if (dataType != 80) {
                        if (dataType != 123) {
                            if (dataType == 41) {
                                return getString(R.string.title_esp);
                            }
                            if (dataType == 42) {
                                return getString(R.string.title_panel);
                            }
                            if (dataType != 53 && dataType != 54) {
                                if (dataType != 119 && dataType != 120) {
                                    switch (dataType) {
                                        case -47:
                                            break;
                                        case -46:
                                            break;
                                        case -45:
                                            break;
                                        default:
                                            switch (dataType) {
                                                case 32:
                                                    return getString(R.string.title_swc);
                                                case 33:
                                                    return getString(R.string.title_ac);
                                                case 34:
                                                case 35:
                                                    return getString(R.string.title_radar);
                                                case 36:
                                                    return getString(R.string.title_door);
                                                default:
                                                    switch (dataType) {
                                                        case 48:
                                                            return getString(R.string.title_version);
                                                        case 49:
                                                            return getString(R.string.title_amp);
                                                        case 50:
                                                            break;
                                                        case 51:
                                                            return getString(R.string.title_trip);
                                                        default:
                                                            return "";
                                                    }
                                            }
                                    }
                                }
                            }
                        }
                    }
                    return getString(R.string.title_camera);
                }
            }
            return getString(R.string.title_setting);
        }
        return getString(R.string.title_media);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public Integer getMenusXmlResourceId() {
        return Integer.valueOf(R.xml.headers_menus_honda);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public List<String> getNotVisableHeaderIdsByCarVersion() {
        return ICommonParams.getNotVisbleMenus(this.mContext);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public byte[] getResponseDataType4Filter() {
        return ProtocalConst.ResponseType.responseDataTypes;
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public void initCanbusLink() {
        AbsCanProtocalUtil.requestCanBoxConnect(getUart4CanBox(), getCanProtocal(), (byte) -127, true);
        CanProtocalUtil.mCentralState.mUser_DateFormat_ls = ShareUtil.getData(this.mContext, "mUser_DateFormat_ls");
        CanProtocalUtil.mCentralState.mSettingType = 925;
        CanProtocalUtil.requestCentralSetting(getUart4CanBox(), getCanProtocal(), CanProtocalUtil.mCentralState, null);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public void initCarConfig() {
        if (this.mCarVersionKey != null && this.mCarVersionKey.contains(ICommonParams.CarVersions.HONDA_ACCORD)) {
            CanDBUtil.setCameraAngleModeString(this.mContext, "2131494180,2131494190,2131494161,2131494191,2131494160");
        } else {
            CanDBUtil.setCameraAngleModeString(this.mContext, "2131494180,2131494190,2131494161,2131494191");
        }
        CanDBUtil.setCameraModeEnable(this.mContext, true);
        if (!CanDBUtil.getCarConfigInit(this.mContext)) {
            CanDBUtil.setBackcarRadar(this.mContext, true);
            CanDBUtil.setCarConfigInit(this.mContext, true);
        }
        saveCentralEnable();
        ICommonParams.saveMediaVisibility(this.mContext);
        ICommonParams.setAirViewVisibility(this.mContext);
        ICommonParams.setAmpStateVisibility(this.mContext);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public void initManager(Context context) {
        CanMonitorLogger.init(this.mContext != null ? this.mContext : context);
        initCarConfig();
        CanSourceManager.sPowerHandler = this.mHandler;
        this.mHandler.removeMessages(MSG_NAV_TEST);
        this.mHandler.sendEmptyMessageDelayed(MSG_NAV_TEST, 5000L);
        this.mSafeAssistView = new SafeAssistView(context);
        this.mICameraManager = AbsManagerFactory.getInstance().getCameraManager(this.mContext, RemoteConstant.CameraSignal.DVR_DEFAULT, true);
        IKeyEventManager keyEventManager = AbsManagerFactory.getInstance().getKeyEventManager(this.mContext);
        this.mIKeyEventManager = keyEventManager;
        if (keyEventManager != null) {
            keyEventManager.setKeyDefine(ProtocalConst.SWCKeyMap, null, ProtocalConst.getMultiKeyDefine());
            this.mIKeyEventManager.setPanelKeyDefine(ProtocalConst.PanelKeyMap);
        }
        ISourceManager sourceManager = AbsManagerFactory.getInstance().getSourceManager(this.mContext);
        this.mISourceManager = sourceManager;
        if (sourceManager != null) {
            sourceManager.setSourceChangeListener(this.mSourceChangeListener);
        }
        IAirManager airManager = AbsManagerFactory.getInstance().getAirManager(this.mContext);
        this.mIAirManager = airManager;
        if (airManager != null) {
            airManager.setAcClickListener(this.mAirClickLister);
        }
        IDateTimeManager dateTimeManager = AbsManagerFactory.getInstance().getDateTimeManager(this.mContext);
        this.mIDateTimeManager = dateTimeManager;
        if (dateTimeManager != null) {
            dateTimeManager.setTimeChangeListener(true, this.mTimeLister);
        }
        IVolumeManager volumeManager = AbsManagerFactory.getInstance().getVolumeManager(this.mContext);
        this.mIVolumeManager = volumeManager;
        if (volumeManager != null) {
            volumeManager.setCanVolumeChangeListener(this.mVolumeChangeLister);
        }
        IStatusManager statusManager = AbsManagerFactory.getInstance().getStatusManager(this.mContext);
        this.mIStatusManager = statusManager;
        if (statusManager != null) {
            statusManager.setStatusChangeListener(this.mStatusLister);
        }
        IUiOperationManager uiOperationManager = AbsManagerFactory.getInstance().getUiOperationManager(this.mContext);
        this.mIUiOperationManager = uiOperationManager;
        if (uiOperationManager != null) {
            uiOperationManager.setCommonUiCallback(this.mUiOperationCallback);
        }
        IReqDataManager reqDataManager = AbsManagerFactory.getInstance().getReqDataManager(this.mContext);
        this.mIReqDataManager = reqDataManager;
        if (reqDataManager != null) {
            reqDataManager.setReqCarTypeListener(this.mIReqCarTypeListener, ProtocalConst.getCarType(this.mCarVersionKey, this.mContext));
            this.mIReqDataManager.setReqTrackListener(this.mIReqTrackListener);
        }
        IMapManager mapManager = AbsManagerFactory.getInstance().getMapManager(this.mContext);
        this.mIMapManager = mapManager;
        if (mapManager != null) {
            mapManager.setOnMapInfoChangedListener(this.onMapListener);
        }
        CanGpsManager canGpsManager = CanGpsManager.getInstance(this.mContext);
        this.mIGpsManager = canGpsManager;
        if (canGpsManager != null) {
            canGpsManager.setDirectionChangedListener(this.mGpsStatusLister);
        }
        IVoiceCommandManager voiceCommandManager = AbsManagerFactory.getInstance().getVoiceCommandManager(this.mContext);
        this.mIVoiceCommandManager = voiceCommandManager;
        if (voiceCommandManager != null) {
            voiceCommandManager.setOnAcVoiceCommandReceiveListener(this.mAcVoiceCmdLister);
            this.mIVoiceCommandManager.setOnCanVoiceCommandReceiveListener(this.mCanVoiceCmdLister);
        }
        IVoiceStatusManager voiceStatusManager = AbsManagerFactory.getInstance().getVoiceStatusManager(this.mContext);
        this.mIVoiceStatusManager = voiceStatusManager;
        if (voiceStatusManager != null) {
            voiceStatusManager.setVoiceListener(this.mVoiceStatusListener);
        }
        CanProtocalUtil.mCentralState.mUser_DateFormat_ls = ShareUtil.getData(this.mContext, "mUser_DateFormat_ls");
        CanProtocalUtil.mCentralState.mUser_LanguageSetting_ls = ShareUtil.getData(this.mContext, "mUser_LanguageSetting_ls");
        CanProtocalUtil.mCentralState.mUser_VentilationMode_cb = CanConfigUtil.getOriginalLeftOrRightCamera(this.mContext) ? (byte) 1 : (byte) 0;
        CanProtocalUtil.mCentralState.mUser_SOCBlance_ls = ShareUtil.getData(this.mContext, KEY_SWC_MODE);
        this.mCockpitWindow = new CockpitWindow(this.mContext);
    }

    @Override // com.nwd.can.service.abs.IAbsCanManager
    public void queryInfo(byte b) {
        setCanProtocal();
        if (b == 1) {
            AbsCanProtocalUtil.requestFrameData(getUart4CanBox(), getCanProtocal(), (byte) -112, (byte) 48);
            return;
        }
        if (b == 2) {
            AbsCanProtocalUtil.requestFrameData(getUart4CanBox(), getCanProtocal(), (byte) -112, (byte) 50);
            CanProtocalUtil.mCentralState.mMeter_MeterStyle_ls = ShareUtil.getData(this.mContext, "mMeter_MeterStyle_ls");
            CanProtocalUtil.mCentralState.mMeter_BackgroundLight_ls = ShareUtil.getData(this.mContext, "mMeter_BackgroundLight_ls");
            CanProtocalUtil.mCentralState.mUser_SoundHornWithRemoteLower_cb = ShareUtil.getData(this.mContext, "mUser_SoundHornWithRemoteLower_cb");
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCentralState(CanProtocalUtil.mCentralState);
                return;
            }
            return;
        }
        if (b == 5) {
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseTripInfo(CanProtocalUtil.mTripInfo);
                return;
            }
            return;
        }
        if (b == 12) {
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseMediaBoxInfo(CanProtocalUtil.mMediaBoxInfo);
                return;
            }
            return;
        }
        if (b == 21) {
            AbsCanProtocalUtil.requestFrameData(getUart4CanBox(), getCanProtocal(), (byte) -112, (byte) -46);
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCompassInfo(CanProtocalUtil.mCompassState);
                return;
            }
            return;
        }
        if (b == 7) {
            if (this.mIAirManager != null) {
                this.mIAirManager.setFullScreenAcShowing(true);
            }
            AbsCanProtocalUtil.requestFrameData(getUart4CanBox(), getCanProtocal(), (byte) -112, (byte) 33);
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseAcState(this.mAirConditionState);
                return;
            }
            return;
        }
        if (b == 8) {
            if (this.mIAirManager != null) {
                this.mIAirManager.setFullScreenAcShowing(false);
            }
            return;
        }
        if (b != 9) {
            return;
        }
        AbsCanProtocalUtil.requestFrameData(getUart4CanBox(), getCanProtocal(), (byte) -112, (byte) 3);
        AbsCanProtocalUtil.requestFrameData(getUart4CanBox(), getCanProtocal(), (byte) -112, (byte) 4);
        if (getCallBack4Ui() != null) {
            getCallBack4Ui().responseRadioInfo(CanProtocalUtil.mCarRadioInfo);
        }
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public void receive(byte[] bArr) {
        if (bArr == null) {
            return;
        }
        String rxHex = CanMonitorLogger.hex(bArr);
        if (!rxHex.equals(this.mLastRxHex)) {
            CanMonitorLogger.log("RX", rxHex + (this.mRxRepeat > 0 ? " (prev x" + (this.mRxRepeat + 1) + ")" : ""));
            this.mLastRxHex = rxHex;
            this.mRxRepeat = 0;
        } else {
            this.mRxRepeat++;
        }
        if (getCanProtocal() != null) {
            try {
                CanProtocalUtil.receive(getCanProtocal(), bArr, this.canProtocalCallback, this.mCarVersionKey);
            } catch (Exception e) {
                CanMonitorLogger.log("ERR_RX", e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
    }

    @Override // com.nwd.can.service.abs.IAbsCanManager
    public void registCallback(IAbsCanManager4UiCallback iAbsCanManager4UiCallback) {
        super.registUiCallback((ICanManager4UiCallback) iAbsCanManager4UiCallback);
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestAMPSetting(AMPState aMPState) {
        CanProtocalUtil.requestAMPStateSetting(getUart4CanBox(), getCanProtocal(), aMPState);
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestAcSetting(AirConditionState airConditionState) {
        if (CanUtil.isScreenPortraitStatus(this.mContext) || this.mCarVersionKey.equals(ICommonParams.CarVersions.HONDA_ACCORD_22)) {
            CanProtocalUtil.requestPortraitAcSetting(getUart4CanBox(), getCanProtocal(), airConditionState, this.mCarVersionKey);
        } else {
            CanProtocalUtil.requestAcSetting(this.mCarVersionKey, getUart4CanBox(), getCanProtocal(), airConditionState);
        }
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestBackLighSetting(BackLight backLight) {
        CanProtocalUtil.requestBackLightSetting(getUart4CanBox(), getCanProtocal(), backLight);
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestCentralSetting(CentralState centralState) {
        int i = centralState.mSettingType;
        if (i == 1110) {
            ShareUtil.saveData(this.mContext, "mMeter_MeterStyle_ls", centralState.mMeter_MeterStyle_ls);
            CanProtocalUtil.mCentralState.mMeter_MeterStyle_ls = centralState.mMeter_MeterStyle_ls;
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCentralState(CanProtocalUtil.mCentralState);
            }
        } else if (i == 1111) {
            ShareUtil.saveData(this.mContext, "mMeter_BackgroundLight_ls", centralState.mMeter_BackgroundLight_ls);
            CanProtocalUtil.mCentralState.mMeter_BackgroundLight_ls = centralState.mMeter_BackgroundLight_ls;
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCentralState(CanProtocalUtil.mCentralState);
            }
        } else if (i == 925) {
            ShareUtil.saveData(this.mContext, "mUser_DateFormat_ls", centralState.mUser_DateFormat_ls);
        } else if (i == 930) {
            ShareUtil.saveData(this.mContext, "mUser_LanguageSetting_ls", centralState.mUser_LanguageSetting_ls);
            CanProtocalUtil.mCentralState.mUser_LanguageSetting_ls = centralState.mUser_LanguageSetting_ls;
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCentralState(CanProtocalUtil.mCentralState);
            }
        } else if (i == 921) {
            ShareUtil.saveData(this.mContext, "mUser_SoundHornWithRemoteLower_cb", centralState.mUser_SoundHornWithRemoteLower_cb);
            CanProtocalUtil.mCentralState.mUser_SoundHornWithRemoteLower_cb = centralState.mUser_SoundHornWithRemoteLower_cb;
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCentralState(CanProtocalUtil.mCentralState);
            }
        } else if (i == 851) {
            CanConfigUtil.setOriginalLeftOrRightCamera(this.mContext, centralState.mUser_VentilationMode_cb == 1);
            CanProtocalUtil.mCentralState.mUser_VentilationMode_cb = centralState.mUser_VentilationMode_cb;
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCentralState(CanProtocalUtil.mCentralState);
            }
        } else if (i == 854) {
            ShareUtil.saveData(this.mContext, KEY_SWC_MODE, centralState.mUser_SOCBlance_ls);
            CanProtocalUtil.mCentralState.mUser_SOCBlance_ls = centralState.mUser_SOCBlance_ls;
            if (getCallBack4Ui() != null) {
                getCallBack4Ui().responseCentralState(CanProtocalUtil.mCentralState);
                return;
            }
            return;
        }
        CanProtocalUtil.requestCentralSetting(getUart4CanBox(), getCanProtocal(), centralState, this.mCarVersionKey);
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestCompassSetting(CompassState compassState) {
        CanProtocalUtil.requestCompassSetting(getUart4CanBox(), getCanProtocal(), compassState);
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestMediaBoxSetting(MediaBoxInfo mediaBoxInfo) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestPanelKey(String str, byte b) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestRadioSetting(CarRadioInfo carRadioInfo) {
        CanProtocalUtil.requestCarRadioSetting(getUart4CanBox(), getCanProtocal(), carRadioInfo);
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestTripSetting(TripInfo tripInfo) {
    }

    @Override // com.nwd.can.service.abs.IAbsCanManager
    public void unRegistCallback(IAbsCanManager4UiCallback iAbsCanManager4UiCallback) {
        super.unRegistUiCallback((ICanManager4UiCallback) iAbsCanManager4UiCallback);
    }
}
