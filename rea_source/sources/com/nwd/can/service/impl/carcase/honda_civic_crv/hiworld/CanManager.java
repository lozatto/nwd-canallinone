package com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld;

import android.content.Context;
import com.android.tools.r8.GeneratedOutlineSupport;
import com.nwd.can.sdk.data.AirConditionState;
import com.nwd.can.sdk.data.DoorInfo;
import com.nwd.can.sdk.data.RadarState;
import com.nwd.can.sdk.data.define.CanProducer;
import com.nwd.can.sdk.data.media.AbsMediaInfo;
import com.nwd.can.sdk.data.media.BtInfo;
import com.nwd.can.sdk.data.media.MediaInfo;
import com.nwd.can.sdk.data.media.RadioInfo;
import com.nwd.can.sdk.outer.protocal.RemoteConstant;
import com.nwd.can.service.abs.AbsCanManager;
import com.nwd.can.service.abs.AbsCanProtocalUtil;
import com.nwd.can.service.abs.AbsSenderFactory;
import com.nwd.can.service.abs.IAbsCanManager4UiCallback;
import com.nwd.can.service.abs.manager.AbsManagerFactory;
import com.nwd.can.service.abs.manager.IDateTimeManager;
import com.nwd.can.service.abs.manager.IKeyEventManager;
import com.nwd.can.service.abs.manager.IReqDataManager;
import com.nwd.can.service.abs.manager.ISourceManager;
import com.nwd.can.service.abs.manager.IUiOperationManager;
import com.nwd.can.service.abs.manager.IVolumeManager;
import com.nwd.can.service.data.AMPState;
import com.nwd.can.service.data.BackLight;
import com.nwd.can.service.data.CarRadioInfo;
import com.nwd.can.service.data.CentralState;
import com.nwd.can.service.data.CompassState;
import com.nwd.can.service.data.MediaBoxInfo;
import com.nwd.can.service.data.TripInfo;
import com.nwd.can.service.impl.carcase.honda.ICanManager4UiCallback;
import com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface;
import com.nwd.can.service.impl.carcase.honda.ICommonParams;
import com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil;
import com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.ProtocalConst;
import com.nwd.can.service.util.CanDBUtil;
import com.nwd.can.service.util.DateUtil;
import com.nwd.can.service.util.task.TimeTask;
import com.nwd.can.setting.R;
import com.nwd.can.setting.ui.common.callback.CommonUiOperationCallback;
import com.nwd.kernel.source.SettingTableKey;
import java.util.List;

/* loaded from: classes.dex */
public class CanManager extends AbsCanManager<ICanManager4UiCallback> implements ICanManager4UiInterface {
    public static byte mLastSource;
    public RightCameraStatusOpenTask mCameraOpenTask;
    public int mvol = -1;
    public boolean mIsMute = false;
    public boolean mIsUSB = false;
    public boolean mIsBtConnect = false;
    public CanProtocalUtil.ICanProtocalCallback canProtocalCallback = new CanProtocalUtil.ICanProtocalCallback() { // from class: com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanManager.1
        @Override // com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil.ICanProtocalCallback
        public void onGetCameraWork(boolean z) {
            CanManager.this.mICameraManager.openCamera4App(z);
        }

        @Override // com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil.ICanProtocalCallback
        public void onGetCanVersion(String str) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseVersionInfo(str);
            }
        }

        @Override // com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil.ICanProtocalCallback
        public void onGetDoorState(DoorInfo doorInfo) {
            AbsSenderFactory.getDataSender().showCarDoor(CanManager.this.mContext, doorInfo);
        }

        @Override // com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil.ICanProtocalCallback
        public void onGetRadarState(RadarState radarState) {
            AbsSenderFactory.getDataSender().showRadar(CanManager.this.mContext, radarState);
        }

        @Override // com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil.ICanProtocalCallback
        public void onGetSWCAngle(int i, float f) {
            AbsSenderFactory.getDataSender().sendSWCAngle(CanManager.this.mContext, i, f);
        }

        @Override // com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil.ICanProtocalCallback
        public void onGetSWCKey(byte b, byte b2, byte b3) {
            CanManager.this.mIKeyEventManager.handleKeyEvent4Hiworld(b, b2, b3);
        }

        @Override // com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanProtocalUtil.ICanProtocalCallback
        public void onGetTripInfo(TripInfo tripInfo) {
            if (CanManager.this.getCallBack4Ui() != null) {
                CanManager.this.getCallBack4Ui().responseTripInfo(tripInfo);
            }
        }
    };
    public ISourceManager.ICanSourceChangeListener mSourceChangeListener = new ISourceManager.ICanSourceChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanManager.2
        @Override // com.nwd.can.service.abs.manager.ISourceManager.ICanSourceChangeListener
        public void onCanSourceChange(int i) {
            // Leaving USB clears the music dedup (classes2 helper) so the text is resent when the app returns.
            com.nwd.can.service.impl.manager.nwd.CanMonitorLogger.hwMedia(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), i, null);
            if (i == -128 || i == -127) {
                if (CanManager.mLastSource != 13) {
                    byte unused = CanManager.mLastSource = (byte) 13;
                    CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 13, "");
                }
                if (CanManager.this.mIsUSB) {
                    return;
                }
                CanManager.this.mIsUSB = true;
                CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                return;
            }
            if (i == -125) {
                if (CanManager.mLastSource != 10) {
                    byte unused2 = CanManager.mLastSource = (byte) 10;
                    CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 10, "");
                }
                if (CanManager.this.mIsUSB) {
                    CanManager.this.mIsUSB = false;
                    CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                    return;
                }
                return;
            }
            if (i == 7) {
                CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 12, "");
                if (CanManager.this.mIsUSB) {
                    CanManager.this.mIsUSB = false;
                    CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                    return;
                }
                return;
            }
            if (i == 21) {
                CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 10, "");
                if (CanManager.this.mIsUSB) {
                    CanManager.this.mIsUSB = false;
                    CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                    return;
                }
                return;
            }
            if (i == 1) {
                if (CanManager.mLastSource != 7) {
                    byte unused3 = CanManager.mLastSource = (byte) 7;
                    CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 7, "");
                }
                if (CanManager.this.mIsUSB) {
                    CanManager.this.mIsUSB = false;
                    CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                    return;
                }
                return;
            }
            if (i == 2) {
                CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 11, null);
                if (CanManager.this.mIsUSB) {
                    CanManager.this.mIsUSB = false;
                    CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                    return;
                }
                return;
            }
            if (i == 4) {
                if (CanManager.this.mIsUSB) {
                    CanManager.this.mIsUSB = false;
                    CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                    return;
                }
                return;
            }
            if (i != 5) {
                return;
            }
            CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 8, "");
            if (CanManager.this.mIsUSB) {
                CanManager.this.mIsUSB = false;
                CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
            }
        }

        @Override // com.nwd.can.service.abs.manager.ISourceManager.ICanSourceChangeListener
        public void onCanSourceChange(int i, AbsMediaInfo absMediaInfo) {
            String outline35;
            if (i == -128 || i == -127) {
                // Music apps (MediaSessionWatcher) / USB: deduplicated E1 0D line + one-shot ID3, see CanMonitorLogger.hwMedia.
                com.nwd.can.service.impl.manager.nwd.CanMonitorLogger.hwMedia(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), i, absMediaInfo);
                return;
            }
            try {
                CanProtocalUtil.requestID3SetInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), absMediaInfo);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            byte b = 2;
            boolean z = false;
            if (i != -125) {
                if (i == 4 && (absMediaInfo instanceof RadioInfo)) {
                    RadioInfo radioInfo = (RadioInfo) absMediaInfo;
                    byte bandType = radioInfo.getBandType();
                    if (bandType == 0) {
                        b = 1;
                    } else if (bandType != 1) {
                        b = bandType != 2 ? bandType != 3 ? bandType != 4 ? (byte) 0 : (byte) 5 : (byte) 4 : (byte) 3;
                    }
                    int frequency = radioInfo.getFrequency();
                    byte prefebNumber = radioInfo.getPrefebNumber();
                    String format = prefebNumber == 0 ? "   " : String.format("%02d ", Byte.valueOf(prefebNumber));
                    if (b <= 3) {
                        // Locale-free "98.1": String.format("%.1f") gave "98,1" with pt_BR and the i-MID showed no frequency.
                        String format2 = (frequency / 100) + "." + ((frequency % 100) / 10);
                        outline35 = format2.length() >= 5 ? format + format2 : format + " " + format2;
                    } else {
                        outline35 = format + frequency;
                    }
                    CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), b, outline35);
                    return;
                }
                return;
            }
            if (absMediaInfo instanceof BtInfo) {
                CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 10, "");
                BtInfo btInfo = (BtInfo) absMediaInfo;
                if (btInfo != null) {
                    byte b2 = btInfo.getmBtState();
                    if (b2 != 0) {
                        if (b2 == 2) {
                            b = 1;
                        } else if (b2 != 3) {
                            b = b2 != 4 ? b2 != 5 ? (byte) 0 : (byte) 4 : (byte) 3;
                        }
                        z = true;
                    } else {
                        b = 0;
                    }
                    if (z) {
                        CanProtocalUtil.requestBtInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), b, btInfo.getmNumber());
                    } else {
                        CanProtocalUtil.requestBtInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), b, "");
                    }
                    if (CanManager.this.mIsBtConnect != z) {
                        CanManager.this.mIsBtConnect = z;
                        CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
                    }
                }
            }
        }
    };
    public IDateTimeManager.ITimeChangeListener mTimeLister = new IDateTimeManager.ITimeChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanManager.3
        @Override // com.nwd.can.service.abs.manager.IDateTimeManager.ITimeChangeListener
        public void onTimeChange() {
            CanProtocalUtil.requestSetTimeInfo(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), DateUtil.getInstance(CanManager.this.mContext));
        }
    };
    public IReqDataManager.IReqTrackListener mIReqTrackListener = new IReqDataManager.IReqTrackListener() { // from class: com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanManager.4
        @Override // com.nwd.can.service.abs.manager.IReqDataManager.IReqTrackListener
        public void onReqTrack() {
            AbsCanProtocalUtil.requestFrameData4HW(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 106, (byte) 17);
        }
    };
    public IVolumeManager.ICanVolumeChangeListener mVolumeChangeLister = new IVolumeManager.ICanVolumeChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanManager.5
        @Override // com.nwd.can.service.abs.manager.IVolumeManager.ICanVolumeChangeListener
        public void onVolumeStatusChange(boolean z, int i) {
            if (CanManager.this.mvol != i) {
                CanManager.this.mvol = i;
                CanManager.this.mIsMute = z;
                CanProtocalUtil.requestCarIncoState(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), CanManager.this.mIsUSB, CanManager.this.mIsBtConnect, CanManager.this.mIsMute, CanManager.this.mvol);
            }
        }
    };
    public TimeTask mBtTimeTask = new TimeTask(new TimeTask.OnTimeChangeListener() { // from class: com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanManager.6
        @Override // com.nwd.can.service.util.task.TimeTask.OnTimeChangeListener
        public void onTimeChange(int i, int i2, int i3, String[] strArr, String str) {
            CanProtocalUtil.requestSourceInfoAndString(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) 10, String.format("    %02d%02d", Integer.valueOf(i2), Integer.valueOf(i3)));
        }
    });
    public CommonUiOperationCallback mUiOperationCallback = new CommonUiOperationCallback() { // from class: com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld.CanManager.7
        @Override // com.nwd.can.setting.ui.common.callback.CommonUiOperationCallback
        public void onCameraChangeMode(byte b) {
            CanProtocalUtil.requestCameraModeSetting(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), (byte) (b + 1));
        }
    };

    public class RightCameraStatusOpenTask extends Thread {
        public RightCameraStatusOpenTask() {
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            super.run();
            while (true) {
                CanManager.this.setCanProtocal();
                CanProtocalUtil.requestRightCameraStatusOpen(CanManager.this.getUart4CanBox(), CanManager.this.getCanProtocal(), 1);
                try {
                    Thread.sleep(2000L); // ItemTouchHelper.Callback.DRAG_SCROLL_ACCELERATION_LIMIT_TIME_MS
                } catch (InterruptedException unused) {
                }
            }
        }
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public CanProducer getCanProducer() {
        return CanProducer.getInstance(CanProducer.ProtocalProducer.HIWORLD_5AA5, CanProducer.UART_BITRATE_38400);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public String getDataCategory(byte[] bArr) {
        byte dataType = getCanProtocal().getDataType(bArr);
        return dataType != -24 ? dataType != -16 ? dataType != 65 ? dataType != 17 ? dataType != 18 ? (dataType == 22 || dataType == 23) ? getString(R.string.title_trip) : super.getDataCategory(bArr) : getString(R.string.title_door) : getString(R.string.title_swc) : getString(R.string.title_radar) : getString(R.string.title_version) : getString(R.string.title_camera);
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
        setCanProtocal();
        try {
            Thread.sleep(100L);
            CanProtocalUtil.requestCanVersionInfo(getUart4CanBox(), getCanProtocal());
            boolean z = true;
            if (SettingTableKey.getIntValue(this.mContext.getContentResolver(), SettingTableKey.AudioSettingTable.MUTE_STATE) != 1) {
                z = false;
            }
            this.mIsMute = z;
            this.mvol = SettingTableKey.getIntValue(this.mContext.getContentResolver(), SettingTableKey.AudioSettingTable.SYSTEM_VOLUME);
            CanProtocalUtil.requestCarIncoState(getUart4CanBox(), getCanProtocal(), this.mIsUSB, this.mIsBtConnect, this.mIsMute, this.mvol);
            RightCameraStatusOpenTask rightCameraStatusOpenTask = new RightCameraStatusOpenTask();
            this.mCameraOpenTask = rightCameraStatusOpenTask;
            rightCameraStatusOpenTask.start();
            CanProtocalUtil.requestCarType(getUart4CanBox(), getCanProtocal(), (byte) 11);
            CanProtocalUtil.requestSetTimeInfo(getUart4CanBox(), getCanProtocal(), DateUtil.getInstance(this.mContext));
            CanProtocalUtil.requestSourceInfoAndString(getUart4CanBox(), getCanProtocal(), (byte) -122, "");
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public void initCarConfig() {
        CanDBUtil.setCameraAngleModeString(this.mContext, "2131494190,2131494180,2131494161");
        if (!CanDBUtil.getCarConfigInit(this.mContext)) {
            CanDBUtil.setBackcarRadar(this.mContext, true);
            CanDBUtil.setCameraModeEnable(this.mContext, true);
            CanDBUtil.setCarConfigInit(this.mContext, true);
        }
        ICommonParams.setAirViewVisibility(this.mContext);
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public void initManager(Context context) {
        initCarConfig();
        this.mICameraManager = AbsManagerFactory.getInstance().getCameraManager(this.mContext, RemoteConstant.CameraSignal.DVR_DEFAULT, false);
        IKeyEventManager keyEventManager = AbsManagerFactory.getInstance().getKeyEventManager(this.mContext);
        this.mIKeyEventManager = keyEventManager;
        keyEventManager.setKeyDefine(ProtocalConst.SWCKeyMap, null, ProtocalConst.getMultiKeyDefine());
        ISourceManager sourceManager = AbsManagerFactory.getInstance().getSourceManager(this.mContext);
        this.mISourceManager = sourceManager;
        sourceManager.setSourceChangeListener(this.mSourceChangeListener);
        IVolumeManager volumeManager = AbsManagerFactory.getInstance().getVolumeManager(this.mContext);
        this.mIVolumeManager = volumeManager;
        volumeManager.setCanVolumeChangeListener(this.mVolumeChangeLister);
        IDateTimeManager dateTimeManager = AbsManagerFactory.getInstance().getDateTimeManager(this.mContext);
        this.mIDateTimeManager = dateTimeManager;
        dateTimeManager.setTimeChangeListener(this.mTimeLister);
        IReqDataManager reqDataManager = AbsManagerFactory.getInstance().getReqDataManager(this.mContext);
        this.mIReqDataManager = reqDataManager;
        reqDataManager.setReqTrackListener(this.mIReqTrackListener);
        IUiOperationManager uiOperationManager = AbsManagerFactory.getInstance().getUiOperationManager(this.mContext);
        this.mIUiOperationManager = uiOperationManager;
        uiOperationManager.setCommonUiCallback(this.mUiOperationCallback);
    }

    @Override // com.nwd.can.service.abs.IAbsCanManager
    public void queryInfo(byte b) {
        setCanProtocal();
        if (b == 5 && getCallBack4Ui() != null) {
            getCallBack4Ui().responseTripInfo(CanProtocalUtil.mTripInfo);
        }
    }

    @Override // com.nwd.can.service.abs.AbsCanManager
    public void receive(byte[] bArr) {
        if (getCanProtocal() != null) {
            CanProtocalUtil.receive(getCanProtocal(), bArr, this.canProtocalCallback);
        }
    }

    @Override // com.nwd.can.service.abs.IAbsCanManager
    public void registCallback(IAbsCanManager4UiCallback iAbsCanManager4UiCallback) {
        super.registUiCallback((ICanManager4UiCallback) iAbsCanManager4UiCallback);
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestAMPSetting(AMPState aMPState) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestAcSetting(AirConditionState airConditionState) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestBackLighSetting(BackLight backLight) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestCentralSetting(CentralState centralState) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestCompassSetting(CompassState compassState) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestMediaBoxSetting(MediaBoxInfo mediaBoxInfo) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestPanelKey(String str, byte b) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestRadioSetting(CarRadioInfo carRadioInfo) {
    }

    @Override // com.nwd.can.service.impl.carcase.honda.ICanManager4UiInterface
    public void requestTripSetting(TripInfo tripInfo) {
    }

    @Override // com.nwd.can.service.abs.IAbsCanManager
    public void unRegistCallback(IAbsCanManager4UiCallback iAbsCanManager4UiCallback) {
        super.unRegistUiCallback((ICanManager4UiCallback) iAbsCanManager4UiCallback);
    }
}
