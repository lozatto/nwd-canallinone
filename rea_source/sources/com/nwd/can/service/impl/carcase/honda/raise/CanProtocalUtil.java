package com.nwd.can.service.impl.carcase.honda.raise;

import com.android.tools.r8.GeneratedOutlineSupport;
import com.android.utils.uart.UartCommunication;
import com.google.zxing.common.StringUtils;
import com.nwd.can.sdk.data.AirConditionState;
import com.nwd.can.sdk.data.CarInfo;
import com.nwd.can.sdk.data.DoorInfo;
import com.nwd.can.sdk.data.RadarState;
import com.nwd.can.sdk.data.media.BtInfo;
import com.nwd.can.sdk.data.media.MediaInfo;
import com.nwd.can.sdk.data.media.RadioInfo;
import com.nwd.can.sdk.util.JavaDecode;
import com.nwd.can.service.abs.AbsCanProtocal;
import com.nwd.can.service.abs.AbsCanProtocalUtil;
import com.nwd.can.service.data.AMPState;
import com.nwd.can.service.data.BackLight;
import com.nwd.can.service.data.CarRadioInfo;
import com.nwd.can.service.data.CentralState;
import com.nwd.can.service.data.CockpitStatus;
import com.nwd.can.service.data.CompassState;
import com.nwd.can.service.data.MediaBoxInfo;
import com.nwd.can.service.data.OriginalStatus;
import com.nwd.can.service.data.TripInfo;
import com.nwd.can.service.impl.carcase.honda.ICommonParams;
import com.nwd.can.service.impl.manager.nwd.CanMonitorLogger;
import com.nwd.can.service.util.AppUtil;
import com.nwd.can.service.util.DateUtil;
import java.io.UnsupportedEncodingException;

/* loaded from: classes.dex */
public class CanProtocalUtil extends AbsCanProtocalUtil {
    public static String mMenuFirst;
    public static String mMenuSecond;
    public static String mMenuThird;
    public static CarInfo mCarInfo = new CarInfo();
    public static AMPState ampState = new AMPState();
    public static TripInfo mTripInfo = new TripInfo();
    public static RadarState radarState = new RadarState();
    public static CompassState mCompassState = new CompassState();
    public static CentralState mCentralState = new CentralState();
    public static CarRadioInfo mCarRadioInfo = new CarRadioInfo();
    public static MediaBoxInfo mMediaBoxInfo = new MediaBoxInfo();
    public static OriginalStatus mOriginalStatus = new OriginalStatus();
    public static CockpitStatus mCockpitStatus = new CockpitStatus();
    public static AirConditionState mAcState = new AirConditionState();
    public static boolean rightCamera = false;

    public interface ICanProtocalCallback {
        void onGetACState(AirConditionState airConditionState);

        void onGetAMPState(AMPState aMPState);

        void onGetCameraWork(boolean z);

        void onGetCanVersion(String str);

        void onGetCarInfo(CarInfo carInfo);

        void onGetCentralState(CentralState centralState);

        void onGetCockpitStatus(CockpitStatus cockpitStatus);

        void onGetCompassInfo(CompassState compassState);

        void onGetDoorState(DoorInfo doorInfo);

        void onGetLightSignal(boolean z, boolean z2, boolean z3);

        void onGetMediaBoxInfo(MediaBoxInfo mediaBoxInfo);

        void onGetNaviKey(byte b);

        void onGetOriginalStatus(OriginalStatus originalStatus);

        void onGetRadarState(RadarState radarState);

        void onGetRadioInfo(CarRadioInfo carRadioInfo);

        void onGetSWCAngle(int i, float f);

        void onGetSWCKey(byte b, byte b2, byte b3);

        void onGetSafeInfo(boolean z, boolean z2);

        void onGetTripInfo(TripInfo tripInfo);

        void onGetVolumeInfo(boolean z, int i);
    }

    public static String getLeftAndRightTemp(byte b, byte b2) {
        if (b == 0) {
            return "Low";
        }
        if (b == -1) {
            return "High";
        }
        if (b2 != 0) {
            return GeneratedOutlineSupport.outline38(new StringBuilder(), b & 255, "℉");
        }
        return GeneratedOutlineSupport.outline18(b & 255, 2.0f, new StringBuilder(), "℃");
    }

    public static byte getRadarLevel(byte b) {
        if (b == 1) {
            return (byte) 1;
        }
        if (b == 2) {
            return (byte) 4;
        }
        if (b != 3) {
            return b != 4 ? (byte) 0 : (byte) 10;
        }
        return (byte) 7;
    }

    public static final void receive(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback, String str) {
        if (absCanProtocal == null || bArr == null || iCanProtocalCallback == null) {
            return;
        }
        try {
            byte dataType = absCanProtocal.getDataType(bArr);
            if (dataType == 3) {
                responseCarRadioInfo(absCanProtocal, bArr, iCanProtocalCallback, (byte) 3);
            }
            if (dataType == 4) {
                responseCarRadioInfo(absCanProtocal, bArr, iCanProtocalCallback, (byte) 4);
                return;
            }
            if (dataType == 20) {
                responseCentralState(absCanProtocal, bArr, iCanProtocalCallback, (byte) 20, str);
                return;
            }
            if (dataType == 80) {
                responseCameraInfo(absCanProtocal, bArr, iCanProtocalCallback, (byte) 80);
                return;
            }
            if (dataType == 123) {
                responseMediaBoxInfo(absCanProtocal, bArr, iCanProtocalCallback);
                return;
            }
            if (dataType == 41) {
                responseSWCAngle(absCanProtocal, bArr, iCanProtocalCallback);
                return;
            }
            if (dataType == 42) {
                responsePanelKey(absCanProtocal, bArr, iCanProtocalCallback);
                return;
            }
            if (dataType == 53) {
                responseAmbientInfo(absCanProtocal, bArr, iCanProtocalCallback);
                return;
            }
            if (dataType == 54) {
                responseCockpitState(absCanProtocal, bArr, iCanProtocalCallback);
                return;
            }
            if (dataType == 119) {
                responseMenuInfo(absCanProtocal, bArr, iCanProtocalCallback);
                return;
            }
            if (dataType == 120) {
                responseVolumeInfo(absCanProtocal, bArr, iCanProtocalCallback);
                return;
            }
            switch (dataType) {
                case -47:
                    responseCameraInfo(absCanProtocal, bArr, iCanProtocalCallback, (byte) -47);
                    break;
                case -46:
                    responseCompassInfo(absCanProtocal, bArr, iCanProtocalCallback);
                    break;
                case -45:
                    responseSourceKey(absCanProtocal, bArr, iCanProtocalCallback);
                    break;
                default:
                    switch (dataType) {
                        case 32:
                            responseSWCKey(absCanProtocal, bArr, iCanProtocalCallback);
                            break;
                        case 33:
                            responseACState(absCanProtocal, bArr, iCanProtocalCallback);
                            break;
                        case 34:
                            responseRadarState(absCanProtocal, bArr, iCanProtocalCallback, (byte) 34);
                            break;
                        case 35:
                            responseRadarState(absCanProtocal, bArr, iCanProtocalCallback, (byte) 35);
                            break;
                        case 36:
                            responseCarDoorInfo(absCanProtocal, bArr, iCanProtocalCallback);
                            break;
                        case 37:
                            responseParkingAssist(absCanProtocal, bArr, iCanProtocalCallback);
                            break;
                        case 38:
                            responseInstrumentKey(absCanProtocal, bArr, iCanProtocalCallback);
                            break;
                        default:
                            switch (dataType) {
                                case 48:
                                    responseCanVersion(absCanProtocal, bArr, iCanProtocalCallback);
                                    break;
                                case 49:
                                    responseAMPState(absCanProtocal, bArr, iCanProtocalCallback);
                                    break;
                                case 50:
                                    responseCentralState(absCanProtocal, bArr, iCanProtocalCallback, (byte) 50, str);
                                    break;
                                case 51:
                                    responseTripInfo(absCanProtocal, bArr, iCanProtocalCallback);
                                    break;
                            }
                    }
            }
        } catch (Exception e) {
            CanMonitorLogger.log("ERR_RX", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    public static final void requestAMPStateSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, AMPState aMPState) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -124);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b = aMPState.mSettingType;
        if (b == 30) {
            generateNullProtocal[protocalStartOffset] = 8;
            generateNullProtocal[protocalStartOffset + 1] = aMPState.mSoundEffect;
        } else if (b == 31) {
            generateNullProtocal[protocalStartOffset] = 7;
            generateNullProtocal[protocalStartOffset + 1] = aMPState.mAsl;
        } else if (b != 77) {
            switch (b) {
                case 2:
                case 3:
                case 4:
                    generateNullProtocal[protocalStartOffset] = 1;
                    generateNullProtocal[protocalStartOffset + 1] = (byte) (18 - aMPState.mFader);
                    break;
                case 5:
                case 6:
                case 7:
                    generateNullProtocal[protocalStartOffset] = 2;
                    generateNullProtocal[protocalStartOffset + 1] = aMPState.mBalance;
                    break;
                case 8:
                case 9:
                case 10:
                    generateNullProtocal[protocalStartOffset] = 9;
                    generateNullProtocal[protocalStartOffset + 1] = aMPState.mVolume;
                    break;
                case 11:
                case 12:
                case 13:
                    generateNullProtocal[protocalStartOffset] = 3;
                    generateNullProtocal[protocalStartOffset + 1] = aMPState.mTreble;
                    break;
                case 14:
                case 15:
                case 16:
                    generateNullProtocal[protocalStartOffset] = 4;
                    generateNullProtocal[protocalStartOffset + 1] = aMPState.mMiddle;
                    break;
                case 17:
                case 18:
                case 19:
                    generateNullProtocal[protocalStartOffset] = 5;
                    generateNullProtocal[protocalStartOffset + 1] = aMPState.mBass;
                    break;
                case 20:
                case 21:
                case 22:
                    generateNullProtocal[protocalStartOffset] = 6;
                    generateNullProtocal[protocalStartOffset + 1] = aMPState.mWeightBass;
                    break;
                default:
                    return;
            }
        } else {
            generateNullProtocal[protocalStartOffset] = 10;
            generateNullProtocal[protocalStartOffset + 1] = 0;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestAcSetting(String str, UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, AirConditionState airConditionState) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        switch (airConditionState.mSettingType) {
            case 1:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 17;
                break;
            case 2:
                if (!str.equals(ICommonParams.CarVersions.HONDA_ACCORD_22)) {
                    generateNullProtocal[protocalStartOffset] = -84;
                    generateNullProtocal[protocalStartOffset + 1] = airConditionState.mACMode ? (byte) 2 : (byte) 1;
                    break;
                } else {
                    generateNullProtocal[protocalStartOffset] = -84;
                    generateNullProtocal[protocalStartOffset + 1] = 39;
                    break;
                }
            case 3:
            case 8:
            case 10:
            case 11:
            case 12:
            case 13:
            case 14:
            case 18:
            case 20:
            case 23:
            case 26:
            case 29:
            case 30:
            default:
                return;
            case 4:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 37;
                break;
            case 5:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 35;
                break;
            case 6:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 36;
                break;
            case 7:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 41;
                break;
            case 9:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 32;
                break;
            case 15:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 3;
                break;
            case 16:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 5;
                break;
            case 17:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 4;
                break;
            case 19:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 6;
                break;
            case 21:
                if (!str.equals(ICommonParams.CarVersions.HONDA_ACCORD_22)) {
                    generateNullProtocal[protocalStartOffset] = -83;
                    int i = protocalStartOffset + 1;
                    generateNullProtocal[i] = (byte) (airConditionState.mAirSpeedLevel + 1);
                    if (generateNullProtocal[i] > 7) {
                        generateNullProtocal[i] = 7;
                        break;
                    }
                } else {
                    generateNullProtocal[protocalStartOffset] = -84;
                    generateNullProtocal[protocalStartOffset + 1] = 26;
                    break;
                }
                break;
            case 22:
                if (!str.equals(ICommonParams.CarVersions.HONDA_ACCORD_22)) {
                    generateNullProtocal[protocalStartOffset] = -83;
                    int i2 = protocalStartOffset + 1;
                    generateNullProtocal[i2] = (byte) (airConditionState.mAirSpeedLevel - 1);
                    if (generateNullProtocal[i2] < 0) {
                        generateNullProtocal[i2] = 0;
                        break;
                    }
                } else {
                    generateNullProtocal[protocalStartOffset] = -84;
                    generateNullProtocal[protocalStartOffset + 1] = 25;
                    break;
                }
                break;
            case 24:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 19;
                break;
            case 25:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 18;
                break;
            case 27:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 21;
                break;
            case 28:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 20;
                break;
            case 31:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 27;
                break;
            case 32:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 29;
                break;
            case 33:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 28;
                break;
            case 34:
                generateNullProtocal[protocalStartOffset] = -84;
                generateNullProtocal[protocalStartOffset + 1] = 30;
                break;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestAcVoiceSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, AirConditionState airConditionState) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -121);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b = airConditionState.mSettingType;
        if (b == 1) {
            generateNullProtocal[protocalStartOffset] = 7;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mACSwitch ? (byte) 1 : (byte) 0;
        } else if (b == 2) {
            generateNullProtocal[protocalStartOffset] = 8;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mACMode ? (byte) 1 : (byte) 0;
        } else if (b == 4) {
            generateNullProtocal[protocalStartOffset] = 15;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mAuto ? (byte) 1 : (byte) 0;
        } else if (b == 5) {
            generateNullProtocal[protocalStartOffset] = 17;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mFrontWindowDefog ? (byte) 1 : (byte) 0;
        } else if (b == 6) {
            generateNullProtocal[protocalStartOffset] = 18;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mBackWindowDefog ? (byte) 1 : (byte) 0;
        } else if (b == 7) {
            generateNullProtocal[protocalStartOffset] = 16;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mInsideOrOutSideRoot ? (byte) 1 : (byte) 0;
        } else if (b == 9) {
            generateNullProtocal[protocalStartOffset] = 19;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mDual ? (byte) 1 : (byte) 0;
        } else if (b == 19) {
            generateNullProtocal[protocalStartOffset] = 20;
            generateNullProtocal[protocalStartOffset + 1] = 3;
        } else if (b == 39) {
            generateNullProtocal[protocalStartOffset] = 21;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mBackAirLock ? (byte) 1 : (byte) 0;
        } else if (b == 114) {
            generateNullProtocal[protocalStartOffset] = 25;
            byte b2 = airConditionState.mBackSideTemperature;
            if (b2 == 50) {
                generateNullProtocal[protocalStartOffset + 1] = 31;
            } else {
                generateNullProtocal[protocalStartOffset + 1] = b2;
            }
        } else if (b != 115) {
            switch (b) {
                case 15:
                    generateNullProtocal[protocalStartOffset] = 20;
                    generateNullProtocal[protocalStartOffset + 1] = 0;
                    break;
                case 16:
                    generateNullProtocal[protocalStartOffset] = 20;
                    generateNullProtocal[protocalStartOffset + 1] = 2;
                    break;
                case 17:
                    generateNullProtocal[protocalStartOffset] = 20;
                    generateNullProtocal[protocalStartOffset + 1] = 1;
                    break;
                default:
                    switch (b) {
                        case 21:
                            generateNullProtocal[protocalStartOffset] = 9;
                            generateNullProtocal[protocalStartOffset + 1] = 1;
                            break;
                        case 22:
                            generateNullProtocal[protocalStartOffset] = 9;
                            generateNullProtocal[protocalStartOffset + 1] = 0;
                            break;
                        case 23:
                            generateNullProtocal[protocalStartOffset] = 10;
                            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mAirSpeedLevel;
                            break;
                        case 24:
                            generateNullProtocal[protocalStartOffset] = 11;
                            generateNullProtocal[protocalStartOffset + 1] = 1;
                            break;
                        case 25:
                            generateNullProtocal[protocalStartOffset] = 11;
                            generateNullProtocal[protocalStartOffset + 1] = 0;
                            break;
                        case 26:
                            generateNullProtocal[protocalStartOffset] = 12;
                            float f = airConditionState.mLeftSideTemperature;
                            if (f != 50.0f) {
                                generateNullProtocal[protocalStartOffset + 1] = (byte) f;
                                break;
                            } else {
                                generateNullProtocal[protocalStartOffset + 1] = -1;
                                break;
                            }
                        case 27:
                            generateNullProtocal[protocalStartOffset] = 13;
                            generateNullProtocal[protocalStartOffset + 1] = 1;
                            break;
                        case 28:
                            generateNullProtocal[protocalStartOffset] = 13;
                            generateNullProtocal[protocalStartOffset + 1] = 0;
                            break;
                        case 29:
                            generateNullProtocal[protocalStartOffset] = 14;
                            float f2 = airConditionState.mRightSideTemperature;
                            if (f2 != 50.0f) {
                                generateNullProtocal[protocalStartOffset + 1] = (byte) f2;
                                break;
                            } else {
                                generateNullProtocal[protocalStartOffset + 1] = -1;
                                break;
                            }
                        default:
                            switch (b) {
                                case 31:
                                    generateNullProtocal[protocalStartOffset] = 32;
                                    generateNullProtocal[protocalStartOffset + 1] = airConditionState.mLeftSeatHeat;
                                    break;
                                case 32:
                                    generateNullProtocal[protocalStartOffset] = 34;
                                    generateNullProtocal[protocalStartOffset + 1] = airConditionState.mRightSeatHeat;
                                    break;
                                case 33:
                                    generateNullProtocal[protocalStartOffset] = 33;
                                    generateNullProtocal[protocalStartOffset + 1] = airConditionState.mLeftSeatCold;
                                    break;
                                case 34:
                                    generateNullProtocal[protocalStartOffset] = 35;
                                    generateNullProtocal[protocalStartOffset + 1] = airConditionState.mRightSeatCold;
                                    break;
                                default:
                                    switch (b) {
                                        case 47:
                                            generateNullProtocal[protocalStartOffset] = 22;
                                            generateNullProtocal[protocalStartOffset + 1] = 1;
                                            break;
                                        case 48:
                                            generateNullProtocal[protocalStartOffset] = 22;
                                            generateNullProtocal[protocalStartOffset + 1] = 0;
                                            break;
                                        case 49:
                                            generateNullProtocal[protocalStartOffset] = 24;
                                            generateNullProtocal[protocalStartOffset + 1] = 1;
                                            break;
                                        case 50:
                                            generateNullProtocal[protocalStartOffset] = 24;
                                            generateNullProtocal[protocalStartOffset + 1] = 0;
                                            break;
                                        default:
                                            return;
                                    }
                            }
                    }
            }
        } else {
            generateNullProtocal[protocalStartOffset] = 23;
            generateNullProtocal[protocalStartOffset + 1] = airConditionState.mBackAirSpeedLevel;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestBackLightSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, BackLight backLight) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b = backLight.mSettingType;
        if (b == 1) {
            generateNullProtocal[protocalStartOffset] = 67;
            generateNullProtocal[protocalStartOffset + 1] = backLight.mBrightness;
        } else if (b == 2) {
            generateNullProtocal[protocalStartOffset] = 69;
            generateNullProtocal[protocalStartOffset + 1] = backLight.mChroma;
        } else if (b == 3) {
            generateNullProtocal[protocalStartOffset] = 68;
            generateNullProtocal[protocalStartOffset + 1] = backLight.mContrast;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    /* JADX WARN: Code restructure failed: missing block: B:13:0x0023, code lost:
    
        if (r7 != 5) goto L21;
     */
    public static final void requestBtStatusSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, BtInfo btInfo) {
        if (uartCommunication == null || absCanProtocal == null || btInfo == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(6, (byte) -61);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte btState = btInfo.getmBtState();
        byte status = 4;
        if (btState == 2) {
            status = 1;
        } else if (btState == 3) {
            status = 2;
        } else if (btState == 4) {
            status = 3;
        }
        generateNullProtocal[protocalStartOffset] = status;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        CanMonitorLogger.log("TX_BT", "rawState=" + btState + " status=" + status + " bytes=" + CanMonitorLogger.hex(generateNullProtocal));
    }

    /**
     * EXPERIMENT (can_bt_nodev.on): same 0xC3 6-byte frame as requestBtStatusSetting, with an explicit status byte.
     * Stock only uses 1 (ringing), 2 (dialing), 3 (talking) and 4 (idle, also used for "disconnected"); the value that
     * makes the i-MID show its native "no phone connected" screen is NOT known. Only ever sent on the phone screen.
     */
    public static final void requestBtStatusRaw(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte status) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(6, (byte) -61);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = status;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        CanMonitorLogger.log("TX_BT", "NODEV-EXPERIMENT status=" + (status & 255) + " bytes=" + CanMonitorLogger.hex(generateNullProtocal));
    }

    public static final void requestBtTimeSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, int i, int i2, int i3) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(33, (byte) -53);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 7;
        generateNullProtocal[protocalStartOffset + 1] = (byte) i;
        generateNullProtocal[protocalStartOffset + 2] = (byte) i2;
        generateNullProtocal[protocalStartOffset + 3] = (byte) i3;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestCameraModeSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, String str) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 64;
        if (ICommonParams.CarVersions.HONDA_CRV_12_OVERSEA.equals(str)) {
            if (b == 0) {
                b = 2;
            } else if (b == 2) {
                b = 0;
            }
        }
        generateNullProtocal[protocalStartOffset + 1] = b;
        CanMonitorLogger.log("TX_CAM_MODE", "mode=" + b + " bytes=" + CanMonitorLogger.hex(generateNullProtocal));
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestCarRadioSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, CarRadioInfo carRadioInfo) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -125);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        switch (carRadioInfo.mSettingType) {
            case 1:
                generateNullProtocal[protocalStartOffset] = 1;
                break;
            case 2:
                generateNullProtocal[protocalStartOffset] = 2;
                break;
            case 3:
                generateNullProtocal[protocalStartOffset] = 3;
                break;
            case 4:
                generateNullProtocal[protocalStartOffset] = 4;
                break;
            case 5:
                generateNullProtocal[protocalStartOffset] = 5;
                break;
            case 6:
                generateNullProtocal[protocalStartOffset] = 8;
                break;
            case 7:
                generateNullProtocal[protocalStartOffset] = 9;
                break;
            case 8:
                generateNullProtocal[protocalStartOffset] = 10;
                generateNullProtocal[protocalStartOffset + 1] = 1;
                break;
            case 9:
                generateNullProtocal[protocalStartOffset] = 10;
                generateNullProtocal[protocalStartOffset + 1] = 0;
                break;
            case 10:
                generateNullProtocal[protocalStartOffset] = 6;
                generateNullProtocal[protocalStartOffset + 1] = carRadioInfo.mPlayPrefebNum;
                break;
            case 11:
                generateNullProtocal[protocalStartOffset] = 7;
                generateNullProtocal[protocalStartOffset + 1] = carRadioInfo.mPlayPrefebNum;
                break;
            default:
                return;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestCarTypeSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(1, (byte) -30);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = b;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestCentralSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, CentralState centralState, String str) {
        if (uartCommunication == null || absCanProtocal == null || centralState == null) {
            return;
        }
        byte b;
        byte b2;
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        switch (centralState.mSettingType) {
            case 2:
                generateNullProtocal[protocalStartOffset] = 7;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_AutoLock_ls;
                break;
            case 4:
                generateNullProtocal[protocalStartOffset] = 11;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_AutoLockTime_ls;
                break;
            case 6:
                generateNullProtocal[protocalStartOffset] = 8;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_AutoDoorUnLock_ls;
                break;
            case 7:
                generateNullProtocal[protocalStartOffset] = 25;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_UnLockMode_ls;
                break;
            case 14:
                generateNullProtocal[protocalStartOffset] = 9;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_NoKeyUnlock_ls;
                break;
            case 16:
                generateNullProtocal[protocalStartOffset] = 13;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_KeyUnlockVolume_cb;
                break;
            case 18:
                generateNullProtocal[protocalStartOffset] = 75;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_LockDelay_cb;
                break;
            case 20:
                generateNullProtocal[protocalStartOffset] = 10;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_RemoteLockFeedBack_cb;
                break;
            case 25:
                generateNullProtocal[protocalStartOffset] = 23;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_AutoLockAfterLeave_cb;
                break;
            case 26:
                generateNullProtocal[protocalStartOffset] = 51;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_TrunkAutoOpen_cb;
                break;
            case 29:
                generateNullProtocal[protocalStartOffset] = 12;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_TrunkAutoUnlockDistance_ls;
                break;
            case 30:
                generateNullProtocal[protocalStartOffset] = 70;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_TrunkNokeyUnlock_cb;
                break;
            case 41:
                generateNullProtocal[protocalStartOffset] = 24;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_StartCarByRemote_cb;
                break;
            case 44:
                generateNullProtocal[protocalStartOffset] = 81;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_RemoteWindowControl_cb;
                break;
            case 56:
                generateNullProtocal[protocalStartOffset] = 37;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLock_RemoteSituationSet_ls;
                break;
            case 117:
                generateNullProtocal[protocalStartOffset] = 5;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLight_HeadlampAutoOffTime_ls;
                break;
            case CentralState.SettingType.mLight_CarLightDelay_ls /* 138 */:
                generateNullProtocal[protocalStartOffset] = 4;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLight_CarLightDelay_ls;
                break;
            case CentralState.SettingType.mLight_FlashLightLock_cb /* 144 */:
                generateNullProtocal[protocalStartOffset] = 26;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLight_FlashLightLock_cb;
                break;
            case 146:
                generateNullProtocal[protocalStartOffset] = 6;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLight_HeadlightSensitivity_ls;
                break;
            case 150:
                generateNullProtocal[protocalStartOffset] = 27;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLight_AutoLightingSensitivity_ls;
                break;
            case CentralState.SettingType.mLight_HighBeamAssist_cb /* 161 */:
                generateNullProtocal[protocalStartOffset] = 76;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLight_HighBeamAssist_cb;
                break;
            case CentralState.SettingType.mLamp_AmbientLightMode_ls /* 209 */:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 1;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLamp_AmbientLightMode_ls;
                break;
            case CentralState.SettingType.mLamp_AmbientLighting_ls /* 211 */:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 2;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mLamp_AmbientLighting_ls;
                break;
            case CentralState.SettingType.mLamp_AmbientColor_ls /* 213 */:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 48;
                generateNullProtocal[protocalStartOffset + 1] = (byte) centralState.mLamp_AmbientColor_ls;
                break;
            case CentralState.SettingType.mLamp_AmbientStaticSetting_ls /* 215 */:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 3;
                generateNullProtocal[protocalStartOffset + 1] = (byte) centralState.mLamp_AmbientStaticSetting_ls;
                break;
            case CentralState.SettingType.mLamp_AmbientDynamicSwitch_cb /* 218 */:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 16;
                generateNullProtocal[protocalStartOffset + 1] = (byte) (centralState.mLamp_AmbientDynamicSwitch_cb != 1 ? 1 : 2);
                break;
            case CentralState.SettingType.mLamp_EnvironmentalLightSwitch_cb /* 223 */:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 17;
                generateNullProtocal[protocalStartOffset + 1] = (byte) (centralState.mLamp_EnvironmentalLightSwitch_cb != 1 ? 1 : 2);
                break;
            case 228:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 18;
                generateNullProtocal[protocalStartOffset + 1] = (byte) (centralState.mLamp_AssociatedDrivingMode_cb != 1 ? 1 : 2);
                break;
            case 229:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 19;
                generateNullProtocal[protocalStartOffset + 1] = (byte) (centralState.mLamp_MusicRhythm_cb != 1 ? 1 : 2);
                break;
            case 231:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 20;
                generateNullProtocal[protocalStartOffset + 1] = (byte) (centralState.mLamp_BreathingLamp_cb != 1 ? 1 : 2);
                break;
            case 239:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 22;
                generateNullProtocal[protocalStartOffset + 1] = (byte) (centralState.mLamp_VehicleStart_cb != 1 ? 1 : 2);
                break;
            case CentralState.SettingType.mLamp_LightDelay_cb /* 243 */:
                generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -56);
                generateNullProtocal[protocalStartOffset] = 21;
                generateNullProtocal[protocalStartOffset + 1] = (byte) (centralState.mLamp_LightDelay_cb != 1 ? 1 : 2);
                break;
            case CentralState.SettingType.mCon_TripA_ResetTiming_ls /* 269 */:
                generateNullProtocal[protocalStartOffset] = 2;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_TripA_ResetTiming_ls;
                break;
            case 270:
                generateNullProtocal[protocalStartOffset] = 3;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_TripB_ResetTiming_ls;
                break;
            case CentralState.SettingType.mCon_AdjustOutsideTemp_ls /* 271 */:
                generateNullProtocal[protocalStartOffset] = 0;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_AdjustOutsideTemp_ls;
                break;
            case CentralState.SettingType.mCon_FuelBacklight_cb /* 272 */:
                generateNullProtocal[protocalStartOffset] = 19;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_FuelBacklight_cb;
                break;
            case CentralState.SettingType.mCon_PauseLKASPrompt_cb /* 273 */:
                generateNullProtocal[protocalStartOffset] = 33;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_PauseLKASPrompt_cb;
                break;
            case CentralState.SettingType.mCon_NewMessageNotification_cb /* 274 */:
                generateNullProtocal[protocalStartOffset] = 20;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_NewMessageNotification_cb;
                break;
            case CentralState.SettingType.mCon_Tachometer_cb /* 275 */:
                generateNullProtocal[protocalStartOffset] = 22;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_Tachometer_cb;
                break;
            case CentralState.SettingType.mCon_TachometerSetting_cb /* 276 */:
                generateNullProtocal[protocalStartOffset] = 35;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_TachometerSetting_cb;
                break;
            case CentralState.SettingType.mCon_OutHandleStart_ls /* 277 */:
                generateNullProtocal[protocalStartOffset] = 38;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_OutHandleStart_ls;
                break;
            case CentralState.SettingType.mCon_LookUpWarnning_cb /* 278 */:
                generateNullProtocal[protocalStartOffset] = 40;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCon_LookUpWarnning_cb;
                break;
            case CentralState.SettingType.mSafe_CollisionAssistAlarmSen_ls /* 357 */:
                generateNullProtocal[protocalStartOffset] = 31;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_CollisionAssistAlarmSen_ls;
                break;
            case CentralState.SettingType.mSafe_LaneDepaAlarmSen_ls /* 362 */:
                generateNullProtocal[protocalStartOffset] = 34;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_LaneDepaAlarmSen_ls;
                break;
            case CentralState.SettingType.mSafe_TrafficCongestionAssistSystem_cb /* 377 */:
                generateNullProtocal[protocalStartOffset] = 77;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_TrafficCongestionAssistSystem_cb;
                break;
            case CentralState.SettingType.mSafe_SpeedLimitAlarm_cb /* 378 */:
                generateNullProtocal[protocalStartOffset] = 78;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_SpeedLimitAlarm_cb;
                break;
            case CentralState.SettingType.mSafe_SpeedLimitAlarmValue_ls /* 379 */:
                generateNullProtocal[protocalStartOffset] = 79;
                generateNullProtocal[protocalStartOffset + 1] = (byte) centralState.mSafe_SpeedLimitAlarmValue_ls;
                break;
            case CentralState.SettingType.mSafe_LowSpeedWarning_ls /* 380 */:
                generateNullProtocal[protocalStartOffset] = 86;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_LowSpeedWarning_ls;
                break;
            case CentralState.SettingType.mSafe_FatigueDriveCheck_cb /* 382 */:
                generateNullProtocal[protocalStartOffset] = 87;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_FatigueDriveCheck_cb;
                break;
            case CentralState.SettingType.mSafe_DetectionToneFrontCar_cb /* 384 */:
                generateNullProtocal[protocalStartOffset] = 32;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_DetectionToneFrontCar_cb;
                break;
            case CentralState.SettingType.mSafe_LineDrivAssisSettings_ls /* 395 */:
                generateNullProtocal[protocalStartOffset] = 73;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSafe_LineDrivAssisSettings_ls;
                break;
            case CentralState.SettingType.mAss_WiperAutoStartLamp_cb /* 455 */:
                generateNullProtocal[protocalStartOffset] = 28;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mAss_WiperAutoStartLamp_cb;
                break;
            case CentralState.SettingType.mAss_AutoFoldMirror_cb /* 462 */:
                generateNullProtocal[protocalStartOffset] = 71;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mAss_AutoFoldMirror_cb;
                break;
            case CentralState.SettingType.mAss_BackRadarSwitch_cb /* 485 */:
                generateNullProtocal[protocalStartOffset] = 59;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mAss_BackRadarSwitch_cb;
                break;
            case CentralState.SettingType.mAss_EngineFunctionOnoff_cb /* 487 */:
                generateNullProtocal[protocalStartOffset] = 29;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mAss_EngineFunctionOnoff_cb;
                break;
            case CentralState.SettingType.mAss_DriverAttentionMonitor_ls /* 503 */:
                generateNullProtocal[protocalStartOffset] = 36;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mAss_DriverAttentionMonitor_ls;
                break;
            case CentralState.SettingType.mAss_TrafficSignRecognize_cb /* 504 */:
                generateNullProtocal[protocalStartOffset] = 39;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mAss_TrafficSignRecognize_cb;
                break;
            case CentralState.SettingType.mAss_FrontRadarWarning_ls /* 537 */:
                generateNullProtocal[protocalStartOffset] = 60;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mAss_FrontRadarWarning_ls;
                break;
            case CentralState.SettingType.mVol_WarningTipVol_ls /* 657 */:
                generateNullProtocal[protocalStartOffset] = 18;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mVol_WarningTipVol_ls;
                break;
            case CentralState.SettingType.mVol_RadarAlarm_cb /* 658 */:
                generateNullProtocal[protocalStartOffset] = 50;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mVol_RadarAlarm_cb;
                break;
            case CentralState.SettingType.mVol_TipVol_ls /* 660 */:
                generateNullProtocal[protocalStartOffset] = 30;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mVol_TipVol_ls;
                break;
            case CentralState.SettingType.mUnit_Temp_ls /* 702 */:
                generateNullProtocal[protocalStartOffset] = 84;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUnit_Temp_ls;
                break;
            case CentralState.SettingType.mUnit_Oil_ls /* 703 */:
                generateNullProtocal[protocalStartOffset] = 61;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUnit_Oil_ls;
                break;
            case CentralState.SettingType.mUnit_Speed_ls /* 705 */:
                generateNullProtocal[protocalStartOffset] = 21;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUnit_Speed_ls;
                break;
            case CentralState.SettingType.mSeat_AutoMoveBackOut_cb /* 756 */:
                generateNullProtocal[protocalStartOffset] = 52;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSeat_AutoMoveBackOut_cb;
                break;
            case CentralState.SettingType.mSeat_AutoMemoryRecall_cb /* 766 */:
                generateNullProtocal[protocalStartOffset] = 41;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSeat_AutoMemoryRecall_cb;
                break;
            case CentralState.SettingType.mSeat_RearSeatReminder_cb /* 805 */:
                generateNullProtocal[protocalStartOffset] = 74;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mSeat_RearSeatReminder_cb;
                break;
            case CentralState.SettingType.mUser_TouchPanelSensitivity_ls /* 855 */:
                generateNullProtocal[protocalStartOffset] = -32;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_TouchPanelSensitivity_ls;
                break;
            case CentralState.SettingType.mUser_SwcKeyDefine_ls /* 856 */:
                generateNullProtocal[protocalStartOffset] = -31;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_SwcKeyDefine_ls;
                break;
            case CentralState.SettingType.mUser_CarType_ls /* 866 */:
                generateNullProtocal[protocalStartOffset] = -30;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_CarType_ls;
                break;
            case CentralState.SettingType.mUser_EngineGearbox_ls /* 867 */:
                generateNullProtocal[protocalStartOffset] = -29;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_EngineGearbox_ls;
                break;
            case CentralState.SettingType.mUser_PanoramicSkylight_ls /* 872 */:
                generateNullProtocal[protocalStartOffset] = -28;
                generateNullProtocal[protocalStartOffset + 1] = (byte) centralState.mUser_PanoramicSkylight_ls;
                break;
            case CentralState.SettingType.mUser_RemoteKeyControlSky_ls /* 873 */:
                generateNullProtocal[protocalStartOffset] = -27;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_RemoteKeyControlSky_ls;
                break;
            case CentralState.SettingType.mUser_MovementEngineModel_ls /* 877 */:
                generateNullProtocal[protocalStartOffset] = -26;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_MovementEngineModel_ls;
                break;
            case CentralState.SettingType.mUser_TurningPointGuideSign_cb /* 889 */:
                generateNullProtocal[protocalStartOffset] = 72;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_TurningPointGuideSign_cb;
                break;
            case CentralState.SettingType.mUser_RearEntertainmentSystem_cb /* 910 */:
                generateNullProtocal[protocalStartOffset] = 49;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_RearEntertainmentSystem_cb;
                break;
            case CentralState.SettingType.mUser_TmpsAssist_cb /* 917 */:
                generateNullProtocal[protocalStartOffset] = 83;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_TmpsAssist_cb;
                break;
            case CentralState.SettingType.mUser_SoundHornWithRemoteLower_cb /* 921 */:
                generateNullProtocal[protocalStartOffset] = 1;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_SoundHornWithRemoteLower_cb;
                break;
            case 925:
                generateNullProtocal[protocalStartOffset] = 113;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_DateFormat_ls;
                break;
            case CentralState.SettingType.mUser_LanguageSetting_ls /* 930 */:
                generateNullProtocal[protocalStartOffset] = 85;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mUser_LanguageSetting_ls;
                break;
            case CentralState.SettingType.mCamera_TurnSignalOpen360_cb /* 952 */:
                generateNullProtocal[protocalStartOffset] = 55;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_TurnSignalOpen360_cb;
                break;
            case CentralState.SettingType.mCamera_StaticAssistLine_cb /* 956 */:
                generateNullProtocal[protocalStartOffset] = 43;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_StaticAssistLine_cb;
                break;
            case CentralState.SettingType.mCamera_MoveTraLine_cb /* 957 */:
                generateNullProtocal[protocalStartOffset] = 44;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_MoveTraLine_cb;
                break;
            case CentralState.SettingType.mCamera_SingleWayBackImages_cb /* 960 */:
                generateNullProtocal[protocalStartOffset] = 45;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_SingleWayBackImages_cb;
                break;
            case CentralState.SettingType.mCamera_ElecWarnningSafeBelt_cb /* 970 */:
                generateNullProtocal[protocalStartOffset] = 42;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_ElecWarnningSafeBelt_cb;
                break;
            case CentralState.SettingType.mCamera_CarLibWidth_ls /* 971 */:
                generateNullProtocal[protocalStartOffset] = 46;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_CarLibWidth_ls;
                break;
            case CentralState.SettingType.mCamera_RearViewDynamicRemind_cb /* 972 */:
                generateNullProtocal[protocalStartOffset] = 47;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_RearViewDynamicRemind_cb;
                break;
            case CentralState.SettingType.mCamera_DefaultCameraMode_ls /* 974 */:
                generateNullProtocal[protocalStartOffset] = 53;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_DefaultCameraMode_ls;
                break;
            case CentralState.SettingType.mCamera_CameraOpenBackView_ls /* 975 */:
                generateNullProtocal[protocalStartOffset] = 54;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_CameraOpenBackView_ls;
                break;
            case CentralState.SettingType.mCamera_PresetParkingModeSetting_ls /* 976 */:
                generateNullProtocal[protocalStartOffset] = 56;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_PresetParkingModeSetting_ls;
                break;
            case CentralState.SettingType.mCamera_BackParkingModeSetting_ls /* 977 */:
                generateNullProtocal[protocalStartOffset] = 57;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_BackParkingModeSetting_ls;
                break;
            case CentralState.SettingType.mCamera_CrossroadsMonitor_cb /* 978 */:
                generateNullProtocal[protocalStartOffset] = 58;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mCamera_CrossroadsMonitor_cb;
                break;
            case CentralState.SettingType.mCamera_Reset_bt /* 995 */:
                generateNullProtocal[protocalStartOffset] = 48;
                generateNullProtocal[protocalStartOffset + 1] = 0;
                break;
            case CentralState.SettingType.mMeter_MeterMode_ls /* 1101 */:
                generateNullProtocal[protocalStartOffset] = 66;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mMeter_MeterMode_ls;
                break;
            case CentralState.SettingType.mMeter_MeterColor_ls /* 1104 */:
                generateNullProtocal[protocalStartOffset] = 65;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mMeter_MeterColor_ls;
                break;
            case CentralState.SettingType.mMeter_MeterLight_ls /* 1105 */:
                generateNullProtocal[protocalStartOffset] = 67;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mMeter_MeterLight_ls;
                break;
            case CentralState.SettingType.mMeter_MeterStyle_ls /* 1110 */:
                switch (centralState.mMeter_MeterStyle_ls) {
                    case 1:
                        b = -15;
                        break;
                    case 2:
                        b = -14;
                        break;
                    case 3:
                        b = -13;
                        break;
                    case 4:
                        b = -12;
                        break;
                    case 5:
                        b = -11;
                        break;
                    case 6:
                    default:
                        b = -16;
                        break;
                    case 7:
                        b = -9;
                        break;
                    case 8:
                        b = -8;
                        break;
                }
                generateNullProtocal[protocalStartOffset] = b;
                generateNullProtocal[protocalStartOffset + 1] = 1;
                break;
            case CentralState.SettingType.mMeter_BackgroundLight_ls /* 1111 */:
                switch (centralState.mMeter_BackgroundLight_ls) {
                    case 1:
                        b2 = -15;
                        break;
                    case 2:
                        b2 = -14;
                        break;
                    case 3:
                        b2 = -13;
                        break;
                    case 4:
                        b2 = -12;
                        break;
                    case 5:
                        b2 = -11;
                        break;
                    case 6:
                        b2 = -10;
                        break;
                    case 7:
                        b2 = -9;
                        break;
                    case 8:
                        b2 = -8;
                        break;
                    default:
                        b2 = -16;
                        break;
                }
                generateNullProtocal[protocalStartOffset] = b2;
                generateNullProtocal[protocalStartOffset + 1] = 0;
                break;
            case CentralState.SettingType.mMeter_WiperLightsDisplay_ls /* 1115 */:
                generateNullProtocal[protocalStartOffset] = 68;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mMeter_WiperLightsDisplay_ls;
                break;
            case CentralState.SettingType.mMeter_BlindSpotView_ls /* 1117 */:
                generateNullProtocal[protocalStartOffset] = 82;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mMeter_BlindSpotView_ls;
                break;
            case CentralState.SettingType.mMeter_IcyRoadWarning_ls /* 1118 */:
                generateNullProtocal[protocalStartOffset] = 69;
                generateNullProtocal[protocalStartOffset + 1] = centralState.mMeter_IcyRoadWarning_ls;
                break;
            case CentralState.SettingType.mReset_All_bt /* 1201 */:
                generateNullProtocal[protocalStartOffset] = 15;
                break;
            case CentralState.SettingType.mReset_Tpms_bt /* 1202 */:
                generateNullProtocal[protocalStartOffset] = 17;
                break;
            case CentralState.SettingType.mReset_Maintain_bt /* 1206 */:
                generateNullProtocal[protocalStartOffset] = 14;
                break;
            case CentralState.SettingType.mReset_Camera_bt /* 1207 */:
                generateNullProtocal[protocalStartOffset] = 48;
                break;
            default:
                return;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestCompassSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, CompassState compassState) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b = compassState.mSettingType;
        if (b == 1) {
            generateNullProtocal[protocalStartOffset] = -63;
            generateNullProtocal[protocalStartOffset + 1] = compassState.mArea;
        } else {
            if (b != 2) {
                return;
            }
            generateNullProtocal[protocalStartOffset] = -64;
            generateNullProtocal[protocalStartOffset + 1] = 1;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestDirectionSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 90;
        switch (b) {
            case 0:
                generateNullProtocal[protocalStartOffset + 1] = 0;
                break;
            case 1:
                generateNullProtocal[protocalStartOffset + 1] = 1;
                break;
            case 2:
                generateNullProtocal[protocalStartOffset + 1] = 4;
                break;
            case 3:
                generateNullProtocal[protocalStartOffset + 1] = 6;
                break;
            case 4:
                generateNullProtocal[protocalStartOffset + 1] = 8;
                break;
            case 5:
                generateNullProtocal[protocalStartOffset + 1] = 10;
                break;
            case 6:
                generateNullProtocal[protocalStartOffset + 1] = 12;
                break;
            case 7:
                generateNullProtocal[protocalStartOffset + 1] = 14;
                break;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestID3Setting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, int i, String str, String str2) {
        if (uartCommunication == null || absCanProtocal == null || str == null || str.isEmpty()) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(33, (byte) -53);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = (byte) i;
        byte[] bArr = null;
        if (i == 1) {
            try {
                bArr = str.getBytes("ASCII");
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
            }
            if (bArr != null) {
                int copyLen = Math.min(bArr.length, 31);
                System.arraycopy(bArr, 0, generateNullProtocal, protocalStartOffset + 1, copyLen);
                generateNullProtocal[protocalStartOffset + 1 + copyLen] = 15;
            }
        } else if (i == 2 || i == 3 || i == 4 || i == 5) {
            String ver = str2 != null ? str2 : "";
            String enc = (ver.contains(ICommonParams.CarVersions.HONDA_CRV_17) || ver.contains(ICommonParams.CarVersions.HONDA_AVANCIER_17)) ? "UTF-8" : ver.contains(ICommonParams.CarVersions.HONDA_CIVIC_21) ? StringUtils.GB2312 : "UnicodeLittleUnmarked";
            try {
                bArr = str.getBytes(enc);
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
            }
            if (bArr != null) {
                // Cap at 30 bytes (15 UTF-16LE chars) so trailing 0x00 0x00 terminator is always preserved.
                int copyLen2 = Math.min(bArr.length, 30);
                // Never cut a surrogate pair in half: if the last kept UTF-16LE code unit is a high surrogate whose low
                // surrogate was truncated away, drop that unit too (only when truncation actually happened).
                if ("UnicodeLittleUnmarked".equals(enc) && bArr.length > copyLen2 && copyLen2 >= 2
                        && Character.isHighSurrogate((char) ((bArr[copyLen2 - 2] & 255) | ((bArr[copyLen2 - 1] & 255) << 8)))) {
                    copyLen2 -= 2;
                }
                System.arraycopy(bArr, 0, generateNullProtocal, protocalStartOffset + 1, copyLen2);
            }
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        // Logged AFTER the write: addCheckSumAndWriteData2Uart4CanBox fills in the checksum byte (before, the log showed 00).
        CanMonitorLogger.log("TX_ID3", "type=" + i + " str=" + str + " bytes=" + CanMonitorLogger.hex(generateNullProtocal));
        if (i >= 2 && i <= 5) {
            CanMonitorLogger.log("MEDIA_TX", "seq=" + CanMonitorLogger.sQueuedSeq + " cb=" + i + " chars=" + str.length() + " sentBytes=" + Math.min(str.length() * 2, 30) + (str.length() > 15 ? " TRUNCATED" : "") + " tag=" + CanMonitorLogger.tag(str));
        }
    }

    /**
     * BT device name feature (isolated, feature-flagged in CanManager).
     * Builds the 0xCB type-1 frame (ASCII + 0x0F terminator) with EXACTLY the same layout used by
     * requestID3Setting(type 1): generateNullProtocal(33, 0xCB), payload[0]=1, up to 31 ASCII bytes, then 0x0F.
     * Returns null if the name is not strictly printable ASCII (0x20..0x7E) or is empty. The checksum byte is
     * NOT filled here: it is computed by AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox.
     */
    public static byte[] buildBtDeviceNameFrame(AbsCanProtocal absCanProtocal, String str) {
        if (absCanProtocal == null || str == null || str.isEmpty()) {
            return null;
        }
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c < ' ' || c > '~') {
                return null;
            }
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(33, (byte) -53);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 1;
        int copyLen = Math.min(str.length(), 31);
        for (int i2 = 0; i2 < copyLen; i2++) {
            generateNullProtocal[protocalStartOffset + 1 + i2] = (byte) str.charAt(i2);
        }
        generateNullProtocal[protocalStartOffset + 1 + copyLen] = 15;
        return generateNullProtocal;
    }

    /** Sends the BT device name frame (0xCB type 1) once. Returns true if the frame was handed to the UART writer. */
    public static final boolean requestBtDeviceNameSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, String str, String str2) {
        if (uartCommunication == null || absCanProtocal == null) {
            CanMonitorLogger.log("TX_BTNAME", "SKIP uart/protocal null origin=" + str2);
            return false;
        }
        if (AbsCanProtocalUtil.isUpdateCan) {
            CanMonitorLogger.log("TX_BTNAME", "SKIP CAN update in progress origin=" + str2);
            return false;
        }
        byte[] buildBtDeviceNameFrame = buildBtDeviceNameFrame(absCanProtocal, str);
        if (buildBtDeviceNameFrame == null) {
            CanMonitorLogger.log("TX_BTNAME", "SKIP invalid/empty name origin=" + str2);
            return false;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, buildBtDeviceNameFrame);
        // Logged AFTER the write so that the checksum byte filled in by calCheckSumAndWrite is visible.
        CanMonitorLogger.log("TX_BTNAME", "SENT cmd=CB type=1 src=21 origin=" + str2 + " name=" + str + " bytes=" + CanMonitorLogger.hex(buildBtDeviceNameFrame));
        return true;
    }

    public static final void requestMediaInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, MediaInfo mediaInfo, String str) {
        if (uartCommunication == null || absCanProtocal == null || mediaInfo == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(6, (byte) -61);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (CanMonitorLogger.fyt(CanMonitorLogger.FYT_C3)) {
            // FYT layout: total as 16-bit little endian (FYT never sends total < current track).
            int total = Math.max(mediaInfo.getTotalNum(), mediaInfo.getCurNum());
            generateNullProtocal[protocalStartOffset] = (byte) (total & 255);
            generateNullProtocal[protocalStartOffset + 1] = (byte) ((total >> 8) & 255);
        } else {
            generateNullProtocal[protocalStartOffset] = (byte) (mediaInfo.getTotalNum() <= 99 ? mediaInfo.getTotalNum() : 99);
            generateNullProtocal[protocalStartOffset + 1] = 1;
        }
        generateNullProtocal[protocalStartOffset + 2] = (byte) (mediaInfo.getCurNum() & 255);
        generateNullProtocal[protocalStartOffset + 3] = (byte) ((mediaInfo.getCurNum() >> 8) & 255);
        generateNullProtocal[protocalStartOffset + 4] = (byte) mediaInfo.getCurMinute();
        generateNullProtocal[protocalStartOffset + 5] = (byte) mediaInfo.getCurSecond();
        if (str != null && str.contains(ICommonParams.CarVersions.HONDA_CIVIC_16_H)) {
            return;
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        if (mediaInfo.getCurSecond() == 0 || mediaInfo.getCurSecond() % 15 == 0) {
            CanMonitorLogger.log("TX_MEDIA", CanMonitorLogger.hex(generateNullProtocal));
        }
    }

    public static final void requestNaviSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, int i, int i2) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(8, (byte) -100);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        switch (i) {
            case 2:
                generateNullProtocal[protocalStartOffset] = 3;
                break;
            case 3:
                generateNullProtocal[protocalStartOffset] = 7;
                break;
            case 4:
                generateNullProtocal[protocalStartOffset] = 2;
                break;
            case 5:
                generateNullProtocal[protocalStartOffset] = 8;
                break;
            case 6:
                generateNullProtocal[protocalStartOffset] = 4;
                break;
            case 7:
                generateNullProtocal[protocalStartOffset] = 6;
                break;
            case 8:
                generateNullProtocal[protocalStartOffset] = 5;
                break;
            case 9:
                generateNullProtocal[protocalStartOffset] = 1;
                break;
            case 10:
            default:
                generateNullProtocal[protocalStartOffset] = 1;
                break;
            case 11:
                generateNullProtocal[protocalStartOffset] = 33;
                break;
        }
        int i3 = i2 * 10;
        generateNullProtocal[protocalStartOffset + 2] = (byte) ((i3 >> 8) & 255);
        generateNullProtocal[protocalStartOffset + 3] = (byte) (i3 & 255);
        generateNullProtocal[protocalStartOffset + 4] = 1;
    }

    public static final void requestNaviSoundSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, boolean z) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(1, (byte) -99);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = z ? (byte) 1 : (byte) 0;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestPortraitAcSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, AirConditionState airConditionState, String str) {
        byte b;
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -32);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b2 = airConditionState.mSettingType;
        if (b2 != 1) {
            if (b2 == 2) {
                generateNullProtocal[protocalStartOffset] = 23;
            } else if (b2 == 3) {
                generateNullProtocal[protocalStartOffset] = 24;
            } else if (b2 == 4) {
                generateNullProtocal[protocalStartOffset] = 21;
            } else if (b2 == 5) {
                generateNullProtocal[protocalStartOffset] = 19;
            } else if (b2 != 6) {
                if (b2 != 7) {
                    if (b2 != 12) {
                        if (b2 != 13) {
                            if (b2 == 21) {
                                generateNullProtocal[protocalStartOffset] = 10;
                            } else if (b2 == 22) {
                                generateNullProtocal[protocalStartOffset] = 9;
                            } else if (b2 == 24) {
                                generateNullProtocal[protocalStartOffset] = 3;
                            } else if (b2 == 25) {
                                generateNullProtocal[protocalStartOffset] = 2;
                            } else if (b2 == 27) {
                                generateNullProtocal[protocalStartOffset] = 5;
                            } else if (b2 == 28) {
                                generateNullProtocal[protocalStartOffset] = 4;
                            } else if (b2 == 74) {
                                generateNullProtocal[protocalStartOffset] = 66;
                            } else if (b2 != 75) {
                                switch (b2) {
                                    case 7:
                                        break;
                                    case 9:
                                        generateNullProtocal[protocalStartOffset] = 16;
                                        break;
                                    case 19:
                                        generateNullProtocal[protocalStartOffset] = 32;
                                        break;
                                    case 39:
                                        generateNullProtocal[protocalStartOffset] = 44;
                                        break;
                                    case 41:
                                        generateNullProtocal[protocalStartOffset] = 45;
                                        break;
                                    case 123:
                                        generateNullProtocal[protocalStartOffset] = 42;
                                        break;
                                    default:
                                        switch (b2) {
                                            case 15:
                                                generateNullProtocal[protocalStartOffset] = 7;
                                                break;
                                            case 16:
                                                generateNullProtocal[protocalStartOffset] = 8;
                                                break;
                                            case 17:
                                                generateNullProtocal[protocalStartOffset] = 33;
                                                break;
                                            default:
                                                switch (b2) {
                                                    case 31:
                                                        generateNullProtocal[protocalStartOffset] = 11;
                                                        break;
                                                    case 32:
                                                        generateNullProtocal[protocalStartOffset] = 13;
                                                        break;
                                                    case 33:
                                                        generateNullProtocal[protocalStartOffset] = 12;
                                                        break;
                                                    case 34:
                                                        generateNullProtocal[protocalStartOffset] = 14;
                                                        break;
                                                    default:
                                                        switch (b2) {
                                                            case 43:
                                                            case 44:
                                                            case 45:
                                                                generateNullProtocal[protocalStartOffset] = 43;
                                                                break;
                                                            default:
                                                                switch (b2) {
                                                                    case 47:
                                                                        generateNullProtocal[protocalStartOffset] = 41;
                                                                        break;
                                                                    case 48:
                                                                        generateNullProtocal[protocalStartOffset] = 40;
                                                                        break;
                                                                    case 49:
                                                                        generateNullProtocal[protocalStartOffset] = 39;
                                                                        break;
                                                                    case 50:
                                                                        generateNullProtocal[protocalStartOffset] = 38;
                                                                        break;
                                                                    default:
                                                                        return;
                                                                }
                                                        }
                                                }
                                        }
                                }
                            } else {
                                generateNullProtocal[protocalStartOffset] = 65;
                            }
                        } else if (!str.equals(ICommonParams.CarVersions.HONDA_AVANCIER_17) && !str.equals(ICommonParams.CarVersions.HONDA_URV_17)) {
                            return;
                        } else {
                            generateNullProtocal[protocalStartOffset] = 37;
                        }
                    } else if (!str.equals(ICommonParams.CarVersions.HONDA_AVANCIER_17) && !str.equals(ICommonParams.CarVersions.HONDA_URV_17)) {
                        return;
                    } else {
                        generateNullProtocal[protocalStartOffset] = 36;
                    }
                }
                if (str.equals(ICommonParams.CarVersions.HONDA_AVANCIER_17) || str.equals(ICommonParams.CarVersions.HONDA_URV_17)) {
                    generateNullProtocal[protocalStartOffset] = (byte) (mAcState.mInsideOrOutSideRoot ? 35 : 34);
                } else {
                    generateNullProtocal[protocalStartOffset] = 25;
                }
            } else {
                generateNullProtocal[protocalStartOffset] = 20;
            }
            b = 1;
        } else {
            b = 1;
            generateNullProtocal[protocalStartOffset] = 1;
        }
        int i = protocalStartOffset + b;
        generateNullProtocal[i] = b;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        try {
            Thread.sleep(50L);
            generateNullProtocal[i] = 0;
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public static final void requestRadioSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, RadioInfo radioInfo) {
        if (uartCommunication == null || absCanProtocal == null || radioInfo == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(4, (byte) -62);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        boolean fyt = CanMonitorLogger.fyt(CanMonitorLogger.FYT_RADIO);
        if (radioInfo.getBandType() < 3) {
            // FYT (com.syu.ms k0/c0.f): FM1=1, FM2=2, FM3=0. NWD stock: FM3=3.
            int band = radioInfo.getBandType() + 1;
            if (fyt && band == 3) {
                band = 0;
            }
            generateNullProtocal[protocalStartOffset] = (byte) band;
        } else {
            generateNullProtocal[protocalStartOffset] = 16;
        }
        generateNullProtocal[protocalStartOffset + 1] = (byte) (radioInfo.getFrequency() & 255);
        generateNullProtocal[protocalStartOffset + 2] = (byte) ((radioInfo.getFrequency() >> 8) & 255);
        int preset = radioInfo.getPrefebNumber() & 255;
        if (fyt && preset > 0) {
            // FYT: preset folded into 1..6 (7 -> 1, 12 -> 6); 0 = no preset.
            int r = preset % 6;
            preset = r == 0 ? 6 : r;
        }
        generateNullProtocal[protocalStartOffset + 3] = (byte) preset;
        CanMonitorLogger.log("TX_RADIO", "band=" + radioInfo.getBandType() + " freq=" + radioInfo.getFrequency() + " bytes=" + CanMonitorLogger.hex(generateNullProtocal));
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestSettingInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, byte b2) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = b;
        generateNullProtocal[protocalStartOffset + 1] = b2;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestSourceSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(1, (byte) -126);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = b;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        CanMonitorLogger.log("TX_SRC", CanMonitorLogger.hex(generateNullProtocal));
    }

    public static final void requestSourceSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, byte b2) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -64);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = b;
        generateNullProtocal[protocalStartOffset + 1] = b2;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        CanMonitorLogger.log("TX_SRC", CanMonitorLogger.hex(generateNullProtocal));
    }

    private static int sLastLogMin = -1;

    public static void resetDateCache() {
    }

    public static final void requestTimeSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, DateUtil dateUtil) {
        if (uartCommunication == null || absCanProtocal == null || dateUtil == null) {
            return;
        }
        // Boot log showed "TX_TIME 25-6-10 2:35:10" (unsynced RTC default) ~13 s before the real time arrived,
        // pushing a wrong clock to the i-MID. Skip until the system clock is plausible (synced by GPS/NTP/user).
        if (dateUtil.getYear() < 2026) {
            return;
        }
        int year2d = dateUtil.getYear() % 100;
        int month = dateUtil.getMonth() + 1;
        int day = dateUtil.getDayOfMonth();
        int minute = dateUtil.getMinute();
        int second = dateUtil.getSecond();
        boolean is24 = dateUtil.is24();

        // Frame 0xC6 (Subcmd 0x50): Time (Hour, Minute, Second) — native Raise command
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(4, (byte) -58);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte hour = (byte) dateUtil.getHour();
        if (!is24 && hour > 12) {
            hour = (byte) (hour - 12);
        }
        if (!is24) {
            hour = (byte) (hour | 128);
        }
        generateNullProtocal[protocalStartOffset] = 80;
        generateNullProtocal[protocalStartOffset + 1] = hour;
        generateNullProtocal[protocalStartOffset + 2] = (byte) minute;
        generateNullProtocal[protocalStartOffset + 3] = (byte) second;
        boolean logNow = minute != sLastLogMin;
        if (logNow) {
            sLastLogMin = minute;
            CanMonitorLogger.log("TX_TIME", year2d + "-" + month + "-" + day + " " + dateUtil.getHour() + ":" + minute + ":" + second);
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        if (CanMonitorLogger.fyt(CanMonitorLogger.FYT_CLOCK)) {
            // FYT RAISE Civic 2012/2014 clock (j0/j3$g): C8 04 00 [12h?1:0] [hour 0..23] [minute]. Sub 0x00 is not
            // one of the C8 ambient-light sub-commands (1,2,3,16..22,48). Sent in addition to C6 50 (opt-in).
            byte[] c8 = absCanProtocal.generateNullProtocal(4, (byte) -56);
            int o = absCanProtocal.getProtocalStartOffset();
            c8[o] = 0;
            c8[o + 1] = (byte) (is24 ? 0 : 1);
            c8[o + 2] = (byte) dateUtil.getHour();
            c8[o + 3] = (byte) minute;
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, c8);
            if (logNow) {
                CanMonitorLogger.log("TX_TIME", "FYT C8 " + CanMonitorLogger.hex(c8));
            }
        }
    }

    /** Raw RAISE frame "cmd len data" (FYT ports: 81 ACC state, 90 data requests). Logged as TX_FYT. */
    public static final void requestRawFrame(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte cmd, byte... data) {
        if (uartCommunication == null || absCanProtocal == null || data == null) {
            return;
        }
        byte[] frame = absCanProtocal.generateNullProtocal(data.length, cmd);
        System.arraycopy(data, 0, frame, absCanProtocal.getProtocalStartOffset(), data.length);
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, frame);
        CanMonitorLogger.log("TX_FYT", CanMonitorLogger.hex(frame));
    }

    public static void requestTouchSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, int i, int i2) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(6, (byte) -104);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 1;
        generateNullProtocal[protocalStartOffset + 1] = (byte) ((i >> 8) & 255);
        generateNullProtocal[protocalStartOffset + 2] = (byte) (i & 255);
        generateNullProtocal[protocalStartOffset + 3] = (byte) ((i2 >> 8) & 255);
        generateNullProtocal[protocalStartOffset + 4] = (byte) (i2 & 255);
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        try {
            Thread.sleep(100L);
            generateNullProtocal[protocalStartOffset] = 0;
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        } catch (Exception unused) {
        }
    }

    public static final void requestValumeInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(1, (byte) -60);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = b;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestWindowSpeechSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, int i) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -121);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        switch (b) {
            case 11:
                generateNullProtocal[protocalStartOffset] = 6;
                break;
            case 12:
                generateNullProtocal[protocalStartOffset] = 2;
                break;
            case 13:
                generateNullProtocal[protocalStartOffset] = 3;
                break;
            case 14:
                generateNullProtocal[protocalStartOffset] = 4;
                break;
            case 15:
                generateNullProtocal[protocalStartOffset] = 5;
                break;
            case 16:
                generateNullProtocal[protocalStartOffset] = 1;
                break;
            case 18:
                generateNullProtocal[protocalStartOffset] = 80;
                break;
        }
        generateNullProtocal[protocalStartOffset + 1] = (byte) i;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void responseACState(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        mAcState.mACSwitch = ((bArr[protocalStartOffset] >> 7) & 1) == 1;
        mAcState.mACMode = ((bArr[protocalStartOffset] >> 6) & 1) == 1;
        mAcState.mInsideOrOutSideRoot = ((bArr[protocalStartOffset] >> 5) & 1) == 1;
        mAcState.mSync = ((bArr[protocalStartOffset] >> 4) & 1) == 1;
        mAcState.mAuto = ((bArr[protocalStartOffset] >> 3) & 1) == 1;
        mAcState.mDual = ((bArr[protocalStartOffset] >> 2) & 1) == 1;
        mAcState.mBackWindowDefog = ((bArr[protocalStartOffset] >> 1) & 1) == 1;
        int i = protocalStartOffset + 1;
        mAcState.mAirMode_Up = ((bArr[i] >> 7) & 1) == 1;
        mAcState.mAirMode_Parallel = ((bArr[i] >> 6) & 1) == 1;
        mAcState.mAirMode_Down = ((bArr[i] >> 5) & 1) == 1;
        AirConditionState airConditionState = mAcState;
        airConditionState.mAirSpeedLevel = (byte) (bArr[i] & 15);
        int i2 = protocalStartOffset + 4;
        airConditionState.mStrLeftSideTemperature = getLeftAndRightTemp(bArr[protocalStartOffset + 2], (byte) (bArr[i2] & 1));
        mAcState.mStrRightSideTemperature = getLeftAndRightTemp(bArr[protocalStartOffset + 3], (byte) (bArr[i2] & 1));
        mAcState.mFrontWindowDefog = ((bArr[i2] >> 7) & 1) == 1;
        mAcState.mClimate = ((bArr[i2] >> 6) & 1) == 1;
        mAcState.mBackAirState = ((bArr[i2] >> 2) & 1) == 1;
        mAcState.mHandstate = ((bArr[i2] >> 1) & 1) == 1;
        int i3 = protocalStartOffset + 5;
        mAcState.mMaxAc = ((bArr[i3] >> 6) & 1) == 1;
        mAcState.mAirMode_RightUp = ((bArr[i3] >> 2) & 1) == 1;
        mAcState.mAirMode_RightParallel = ((bArr[i3] >> 1) & 1) == 1;
        mAcState.mAirMode_RightDown = (bArr[i3] & 1) == 1;
        mAcState.mStrBackSideTemperature = getLeftAndRightTemp(bArr[protocalStartOffset + 6], (byte) (bArr[i2] & 1));
        int i4 = protocalStartOffset + 7;
        mAcState.mBackAirMode_Up = ((bArr[i4] >> 7) & 1) == 1;
        mAcState.mBackAirMode_Parallel = ((bArr[i4] >> 6) & 1) == 1;
        mAcState.mBackAirMode_Down = ((bArr[i4] >> 5) & 1) == 1;
        AirConditionState airConditionState2 = mAcState;
        airConditionState2.mBackAirSpeedLevel = (byte) (bArr[i4] & 15);
        airConditionState2.mBackAirMode_Auto = ((bArr[protocalStartOffset + 8] >> 7) & 1) == 1;
        AirConditionState airConditionState3 = mAcState;
        int i5 = protocalStartOffset + 9;
        airConditionState3.mLeftSeatCold = (byte) ((bArr[i5] >> 6) & 3);
        airConditionState3.mLeftSeatHeat = (byte) ((bArr[i5] >> 4) & 3);
        airConditionState3.mRightSeatCold = (byte) ((bArr[i5] >> 2) & 3);
        airConditionState3.mRightSeatHeat = (byte) (bArr[i5] & 3);
        iCanProtocalCallback.onGetACState(airConditionState3);
        CentralState centralState = mCentralState;
        centralState.mUnit_Temp_ls = (byte) (bArr[i2] & 1);
        iCanProtocalCallback.onGetCentralState(centralState);
    }

    public static final void responseAMPState(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        AMPState aMPState = ampState;
        aMPState.mVolume = bArr[protocalStartOffset];
        aMPState.mFader = (byte) (18 - bArr[protocalStartOffset + 1]);
        aMPState.mBalance = bArr[protocalStartOffset + 2];
        aMPState.mTreble = bArr[protocalStartOffset + 3];
        aMPState.mMiddle = bArr[protocalStartOffset + 4];
        aMPState.mBass = bArr[protocalStartOffset + 5];
        aMPState.mWeightBass = bArr[protocalStartOffset + 6];
        aMPState.mAsl = (byte) (bArr[protocalStartOffset + 7] & 3);
        aMPState.mSoundEffect = (byte) (bArr[protocalStartOffset + 8] & 1);
        iCanProtocalCallback.onGetAMPState(aMPState);
    }

    public static void responseAmbientInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        CentralState centralState = mCentralState;
        centralState.mLamp_AmbientLightMode_ls = (byte) (bArr[protocalStartOffset] & 15);
        centralState.mLamp_AmbientLighting_ls = bArr[protocalStartOffset + 1];
        centralState.mLamp_AmbientStaticSetting_ls = bArr[protocalStartOffset + 2];
        centralState.mLamp_AmbientColor_ls = bArr[protocalStartOffset + 4];
        int i = protocalStartOffset + 3;
        centralState.mLamp_AmbientDynamicSwitch_cb = (byte) ((bArr[i] >> 7) & 1);
        centralState.mLamp_EnvironmentalLightSwitch_cb = (byte) ((bArr[i] >> 6) & 1);
        centralState.mLamp_AssociatedDrivingMode_cb = (byte) ((bArr[i] >> 5) & 1);
        centralState.mLamp_MusicRhythm_cb = (byte) ((bArr[i] >> 4) & 1);
        centralState.mLamp_BreathingLamp_cb = (byte) ((bArr[i] >> 3) & 1);
        centralState.mLamp_LightDelay_cb = (byte) ((bArr[i] >> 2) & 1);
        centralState.mLamp_VehicleStart_cb = (byte) ((bArr[i] >> 1) & 1);
        iCanProtocalCallback.onGetCentralState(centralState);
    }

    public static void responseCameraInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback, byte b) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (b != -47) {
            if (b != 80) {
                return;
            }
            if (bArr[protocalStartOffset] == 1 || bArr[protocalStartOffset] == 2 || bArr[protocalStartOffset] == 3) {
                iCanProtocalCallback.onGetCameraWork(true);
                return;
            } else {
                if (bArr[protocalStartOffset] == 0) {
                    iCanProtocalCallback.onGetCameraWork(false);
                    return;
                }
                return;
            }
        }
        if (!rightCamera) {
            int i = protocalStartOffset + 1;
            iCanProtocalCallback.onGetLightSignal(((bArr[i] >> 3) & 1) == 1, ((bArr[i] >> 7) & 1) == 1, ((bArr[i] >> 2) & 1) == 1);
        }
        if (((byte) ((bArr[protocalStartOffset + 1] >> 6) & 1)) == 1) {
            if (rightCamera) {
                rightCamera = false;
                iCanProtocalCallback.onGetCameraWork(false);
            } else {
                rightCamera = true;
                iCanProtocalCallback.onGetCameraWork(true);
            }
        }
    }

    public static final void responseCanVersion(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        iCanProtocalCallback.onGetCanVersion(new String(bArr, absCanProtocal.getProtocalStartOffset(), absCanProtocal.getProtocalLength(bArr)));
    }

    public static final void responseCarDoorInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        DoorInfo doorInfo = new DoorInfo();
        doorInfo.mFrontRightDoor = (byte) ((bArr[protocalStartOffset] >> 7) & 1);
        doorInfo.mFrontLeftDoor = (byte) ((bArr[protocalStartOffset] >> 6) & 1);
        doorInfo.mBackRightDoor = (byte) ((bArr[protocalStartOffset] >> 5) & 1);
        doorInfo.mBackLeftDoor = (byte) ((bArr[protocalStartOffset] >> 4) & 1);
        doorInfo.mTrunk = (byte) ((bArr[protocalStartOffset] >> 3) & 1);
        doorInfo.mFrontCover = (byte) ((bArr[protocalStartOffset] >> 2) & 1);
        iCanProtocalCallback.onGetDoorState(doorInfo);
        mCentralState.mUser_DateFormat_ls = (byte) ((bArr[protocalStartOffset] >> 5) & 1);
    }

    public static final void responseCarRadioInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback, byte b) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (b == 3) {
            int i = (bArr[protocalStartOffset] >> 7) & 1;
            if (i == 0) {
                mCarRadioInfo.mBandType = (byte) 0;
            } else if (i == 1) {
                mCarRadioInfo.mBandType = (byte) 16;
            }
            mCarRadioInfo.mSTState = ((bArr[protocalStartOffset] >> 6) & 1) == 1;
            mCarRadioInfo.mRadioState = ((bArr[protocalStartOffset] >> 5) & 1) != 1 ? (byte) 0 : (byte) 6;
            CarRadioInfo carRadioInfo = mCarRadioInfo;
            carRadioInfo.mCurrentPrefebIndex = (byte) (bArr[protocalStartOffset] & 15);
            if (carRadioInfo.mBandType < 16) {
                carRadioInfo.mCurrentFrequencyStr = AppUtil.getFreq(JavaDecode.byteArrToInt(bArr, protocalStartOffset + 1, 2, false) / 10.0f);
            } else {
                carRadioInfo.mCurrentFrequencyStr = GeneratedOutlineSupport.outline26(protocalStartOffset, 1, bArr, 2, false, new StringBuilder(), "");
            }
        } else if (b == 4) {
            byte b2 = (byte) ((bArr[protocalStartOffset] >> 7) & 1);
            if (b2 == 1) {
                mCarRadioInfo.mPrefebArray = new String[6];
                for (int i2 = 0; i2 < 6; i2++) {
                    mCarRadioInfo.mPrefebArray[i2] = GeneratedOutlineSupport.outline21(i2, 2, protocalStartOffset + 1, bArr, 2, false, new StringBuilder(), "");
                }
            } else if (b2 == 0) {
                mCarRadioInfo.mPrefebArray = new String[12];
                for (int i3 = 0; i3 < 12; i3++) {
                    mCarRadioInfo.mPrefebArray[i3] = AppUtil.getFreq(GeneratedOutlineSupport.outline1(i3, 2, protocalStartOffset + 1, bArr, 2, false) / 10.0f);
                }
            }
        }
        iCanProtocalCallback.onGetRadioInfo(mCarRadioInfo);
    }

    public static final void responseCentralState(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback, byte b, String str) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (b == 20) {
            CentralState centralState = mCentralState;
            centralState.mMeter_MeterMode_ls = bArr[protocalStartOffset + 1];
            centralState.mMeter_MeterColor_ls = bArr[protocalStartOffset + 2];
            centralState.mMeter_MeterLight_ls = bArr[protocalStartOffset + 3];
            centralState.mMeter_WiperLightsDisplay_ls = bArr[protocalStartOffset + 4];
            centralState.mMeter_IcyRoadWarning_ls = bArr[protocalStartOffset + 5];
        } else if (b == 50) {
            CentralState centralState2 = mCentralState;
            centralState2.mCon_TripB_ResetTiming_ls = (byte) ((bArr[protocalStartOffset] >> 6) & 3);
            centralState2.mCon_TripA_ResetTiming_ls = (byte) ((bArr[protocalStartOffset] >> 4) & 3);
            centralState2.mCon_AdjustOutsideTemp_ls = (byte) (bArr[protocalStartOffset] & 15);
            int i = protocalStartOffset + 1;
            centralState2.mLight_HeadlightSensitivity_ls = (byte) ((bArr[i] >> 4) & 7);
            centralState2.mLight_HeadlampAutoOffTime_ls = (byte) ((bArr[i] >> 2) & 3);
            centralState2.mLight_CarLightDelay_ls = (byte) (bArr[i] & 3);
            int i2 = protocalStartOffset + 2;
            centralState2.mLock_RemoteLockFeedBack_cb = (byte) ((bArr[i2] >> 7) & 1);
            centralState2.mLock_NoKeyUnlock_ls = (byte) ((bArr[i2] >> 6) & 1);
            centralState2.mLock_AutoLockTime_ls = (byte) ((bArr[i2] >> 4) & 3);
            centralState2.mLock_AutoDoorUnLock_ls = (byte) ((bArr[i2] >> 2) & 3);
            centralState2.mLock_AutoLock_ls = (byte) (bArr[i2] & 3);
            int i3 = protocalStartOffset + 3;
            centralState2.mLock_KeyUnlockVolume_cb = (byte) ((bArr[i3] >> 6) & 1);
            centralState2.mLock_StartCarByRemote_cb = (byte) ((bArr[i3] >> 5) & 1);
            centralState2.mLock_UnLockMode_ls = (byte) ((bArr[i3] >> 4) & 1);
            centralState2.mLight_FlashLightLock_cb = (byte) ((bArr[i3] >> 3) & 1);
            centralState2.mLight_AutoLightingSensitivity_ls = (byte) (bArr[i3] & 7);
            int i4 = protocalStartOffset + 4;
            centralState2.mVol_WarningTipVol_ls = (byte) ((bArr[i4] >> 6) & 3);
            centralState2.mCon_FuelBacklight_cb = (byte) ((bArr[i4] >> 5) & 1);
            centralState2.mCon_NewMessageNotification_cb = (byte) ((bArr[i4] >> 4) & 1);
            centralState2.mUnit_Speed_ls = (byte) ((bArr[i4] >> 3) & 1);
            centralState2.mCon_Tachometer_cb = (byte) ((bArr[i4] >> 2) & 1);
            centralState2.mLock_AutoLockAfterLeave_cb = (byte) ((bArr[i4] >> 1) & 1);
            centralState2.mAss_WiperAutoStartLamp_cb = (byte) (bArr[i4] & 1);
            int i5 = protocalStartOffset + 5;
            centralState2.mVol_TipVol_ls = (byte) ((bArr[i5] >> 7) & 1);
            centralState2.mLock_TrunkAutoUnlockDistance_ls = (byte) ((bArr[i5] >> 7) & 1);
            centralState2.mAss_EngineFunctionOnoff_cb = (byte) ((bArr[i5] >> 6) & 1);
            centralState2.mSafe_DetectionToneFrontCar_cb = (byte) ((bArr[i5] >> 5) & 1);
            centralState2.mCon_PauseLKASPrompt_cb = (byte) ((bArr[i5] >> 4) & 1);
            centralState2.mSafe_CollisionAssistAlarmSen_ls = (byte) ((bArr[i5] >> 2) & 3);
            centralState2.mSafe_LaneDepaAlarmSen_ls = (byte) (bArr[i5] & 3);
            int i6 = protocalStartOffset + 6;
            centralState2.mCon_TachometerSetting_cb = (byte) ((bArr[i6] >> 7) & 1);
            centralState2.mAss_DriverAttentionMonitor_ls = (byte) ((bArr[i6] >> 5) & 3);
            centralState2.mLock_RemoteSituationSet_ls = (byte) ((bArr[i6] >> 4) & 1);
            centralState2.mCon_OutHandleStart_ls = (byte) ((bArr[i6] >> 3) & 1);
            centralState2.mAss_TrafficSignRecognize_cb = (byte) ((bArr[i6] >> 2) & 1);
            centralState2.mCon_LookUpWarnning_cb = (byte) ((bArr[i6] >> 1) & 1);
            centralState2.mSeat_AutoMemoryRecall_cb = (byte) (bArr[i6] & 1);
            int i7 = protocalStartOffset + 7;
            centralState2.mCamera_ElecWarnningSafeBelt_cb = (byte) ((bArr[i7] >> 7) & 1);
            centralState2.mCamera_StaticAssistLine_cb = (byte) ((bArr[i7] >> 6) & 1);
            centralState2.mCamera_MoveTraLine_cb = (byte) ((bArr[i7] >> 5) & 1);
            centralState2.mCamera_SingleWayBackImages_cb = (byte) ((bArr[i7] >> 4) & 1);
            centralState2.mCamera_CarLibWidth_ls = (byte) ((bArr[i7] >> 3) & 1);
            centralState2.mCamera_RearViewDynamicRemind_cb = (byte) ((bArr[i7] >> 2) & 1);
            centralState2.mUser_RearEntertainmentSystem_cb = (byte) ((bArr[i7] >> 1) & 1);
            centralState2.mVol_RadarAlarm_cb = (byte) (bArr[i7] & 1);
            int i8 = protocalStartOffset + 8;
            centralState2.mLock_TrunkAutoOpen_cb = (byte) ((bArr[i8] >> 7) & 1);
            centralState2.mSeat_AutoMoveBackOut_cb = (byte) ((bArr[i8] >> 6) & 1);
            centralState2.mSeat_RearSeatReminder_cb = (byte) ((bArr[i8] >> 5) & 1);
            centralState2.mLock_RemoteWindowControl_cb = (byte) ((bArr[i8] >> 4) & 1);
            centralState2.mAss_BackRadarSwitch_cb = (byte) ((bArr[i8] >> 3) & 1);
            centralState2.mAss_FrontRadarWarning_ls = (byte) (bArr[i8] & 3);
            int i9 = protocalStartOffset + 9;
            centralState2.mCamera_DefaultCameraMode_ls = (byte) ((bArr[i9] >> 6) & 3);
            centralState2.mCamera_CameraOpenBackView_ls = (byte) ((bArr[i9] >> 4) & 3);
            centralState2.mCamera_TurnSignalOpen360_cb = (byte) ((bArr[i9] >> 3) & 1);
            centralState2.mCamera_PresetParkingModeSetting_ls = (byte) ((bArr[i9] >> 2) & 1);
            centralState2.mCamera_BackParkingModeSetting_ls = (byte) ((bArr[i9] >> 1) & 1);
            centralState2.mCamera_CrossroadsMonitor_cb = (byte) (bArr[i9] & 1);
            int i10 = protocalStartOffset + 10;
            centralState2.mLock_TrunkNokeyUnlock_cb = (byte) ((bArr[i10] >> 7) & 1);
            centralState2.mAss_AutoFoldMirror_cb = (byte) ((bArr[i10] >> 6) & 1);
            centralState2.mUser_TurningPointGuideSign_cb = (byte) ((bArr[i10] >> 5) & 1);
            centralState2.mSafe_LineDrivAssisSettings_ls = (byte) ((bArr[i10] >> 4) & 1);
            centralState2.mLock_LockDelay_cb = (byte) ((bArr[i10] >> 3) & 1);
            centralState2.mLight_HighBeamAssist_cb = (byte) ((bArr[i10] >> 2) & 1);
            centralState2.mUnit_Oil_ls = (byte) (bArr[i10] & 3);
            int i11 = protocalStartOffset + 11;
            centralState2.mSafe_SpeedLimitAlarmValue_ls = (byte) ((bArr[i11] >> 5) & 7);
            centralState2.mSafe_TrafficCongestionAssistSystem_cb = (byte) ((bArr[i11] >> 4) & 1);
            centralState2.mSafe_SpeedLimitAlarm_cb = (byte) ((bArr[i11] >> 3) & 1);
            centralState2.mUser_TmpsAssist_cb = (byte) (bArr[i11] & 1);
            int i12 = protocalStartOffset + 12;
            centralState2.mMeter_BlindSpotView_ls = (byte) ((bArr[i12] >> 6) & 3);
            centralState2.mSafe_LowSpeedWarning_ls = (byte) ((bArr[i12] >> 4) & 3);
            centralState2.mSafe_FatigueDriveCheck_cb = (byte) ((bArr[i12] >> 3) & 1);
        }
        iCanProtocalCallback.onGetCentralState(mCentralState);
    }

    public static void responseCockpitState(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        CockpitStatus cockpitStatus = mCockpitStatus;
        cockpitStatus.clock = (byte) ((bArr[protocalStartOffset] >> 7) & 1);
        cockpitStatus.autoRecommendation = (byte) ((bArr[protocalStartOffset] >> 6) & 1);
        cockpitStatus.ac = (byte) ((bArr[protocalStartOffset] >> 5) & 1);
        cockpitStatus.setting = (byte) ((bArr[protocalStartOffset] >> 4) & 1);
        cockpitStatus.add = (byte) ((bArr[protocalStartOffset] >> 3) & 1);
        cockpitStatus.autoCooling = (byte) ((bArr[protocalStartOffset] >> 2) & 1);
        cockpitStatus.autoHeating = (byte) ((bArr[protocalStartOffset] >> 1) & 1);
        cockpitStatus.rapidCooling = (byte) (bArr[protocalStartOffset] & 1);
        int i = protocalStartOffset + 1;
        cockpitStatus.quickDefrost = (byte) ((bArr[i] >> 7) & 1);
        cockpitStatus.choice1 = (byte) ((bArr[i] >> 6) & 1);
        cockpitStatus.choice2 = (byte) ((bArr[i] >> 5) & 1);
        cockpitStatus.choice3 = (byte) ((bArr[i] >> 4) & 1);
        cockpitStatus.currentIndex = bArr[protocalStartOffset + 2];
        cockpitStatus.show = ((bArr[protocalStartOffset + 3] >> 7) & 1) == 1;
        CentralState centralState = mCentralState;
        CockpitStatus cockpitStatus2 = mCockpitStatus;
        centralState.mUser_TouchPanelSensitivity_ls = cockpitStatus2.autoCooling;
        centralState.mUser_SwcKeyDefine_ls = cockpitStatus2.autoHeating;
        centralState.mUser_CarType_ls = cockpitStatus2.rapidCooling;
        centralState.mUser_EngineGearbox_ls = cockpitStatus2.quickDefrost;
        centralState.mUser_PanoramicSkylight_ls = cockpitStatus2.choice1;
        centralState.mUser_RemoteKeyControlSky_ls = cockpitStatus2.choice2;
        centralState.mUser_MovementEngineModel_ls = cockpitStatus2.choice3;
        iCanProtocalCallback.onGetCockpitStatus(cockpitStatus2);
        iCanProtocalCallback.onGetCentralState(mCentralState);
    }

    public static final void responseCompassInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        CompassState compassState = mCompassState;
        compassState.mCalibration = (byte) ((bArr[protocalStartOffset] >> 7) & 1);
        compassState.mArea = (byte) (bArr[protocalStartOffset] & 15);
        compassState.mAngle = ((bArr[protocalStartOffset + 1] & 255) * 3) / 2;
        iCanProtocalCallback.onGetCompassInfo(compassState);
    }

    public static final void responseInstrumentKey(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b = bArr[protocalStartOffset];
        if (b == 80 || b == 82) {
            iCanProtocalCallback.onGetNaviKey(b);
            return;
        }
        iCanProtocalCallback.onGetSWCKey(ProtocalConst.getSwcKey(bArr[protocalStartOffset]), bArr[protocalStartOffset], bArr[protocalStartOffset + 1]);
    }

    public static final void responseMediaBoxInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        switch (bArr[protocalStartOffset]) {
            case 0:
                mOriginalStatus.mState = (byte) 0;
                break;
            case 1:
            case 2:
            case 3:
                mOriginalStatus.mState = (byte) 1;
                break;
            case 4:
                mOriginalStatus.mState = (byte) 2;
                MediaBoxInfo mediaBoxInfo = mMediaBoxInfo;
                mediaBoxInfo.mMediaType = (byte) 0;
                mediaBoxInfo.mCurrentDisk = bArr[protocalStartOffset + 1];
                mediaBoxInfo.mTrackCount = GeneratedOutlineSupport.outline38(new StringBuilder(), bArr[protocalStartOffset + 2], "");
                int i = protocalStartOffset + 3;
                mMediaBoxInfo.mRptPlay = (byte) (bArr[i] == 0 ? 1 : 0);
                mMediaBoxInfo.mSinglePlay = (byte) (bArr[i] == 1 ? 1 : 0);
                mMediaBoxInfo.mRandomPlay = (byte) (bArr[i] == 2 ? 1 : 0);
                mMediaBoxInfo.mScan = (byte) (bArr[i] == 3 ? 1 : 0);
                mMediaBoxInfo.mDiskScan = (byte) (bArr[i] == 4 ? 1 : 0);
                MediaBoxInfo mediaBoxInfo2 = mMediaBoxInfo;
                mediaBoxInfo2.mSixDisk = bArr[protocalStartOffset + 4];
                mediaBoxInfo2.mPlayTime = ((bArr[protocalStartOffset + 5] & 255) * 60) + (bArr[protocalStartOffset + 6] & 255);
                byte b = bArr[protocalStartOffset + 7];
                if (b == 0) {
                    mediaBoxInfo2.mWorkStatus = (byte) 0;
                } else if (b == 1) {
                    mediaBoxInfo2.mWorkStatus = (byte) 3;
                } else if (b == 2) {
                    mediaBoxInfo2.mWorkStatus = (byte) 17;
                } else if (b == 3) {
                    mediaBoxInfo2.mWorkStatus = (byte) 5;
                }
                iCanProtocalCallback.onGetMediaBoxInfo(mMediaBoxInfo);
                break;
            case 5:
                return;
            case 6:
                mOriginalStatus.mState = (byte) 3;
                MediaBoxInfo mediaBoxInfo3 = mMediaBoxInfo;
                mediaBoxInfo3.mMediaType = (byte) 1;
                mediaBoxInfo3.mCurrentDisk = bArr[protocalStartOffset + 1];
                mediaBoxInfo3.mTrackCount = GeneratedOutlineSupport.outline38(new StringBuilder(), bArr[protocalStartOffset + 2], "");
                int i2 = protocalStartOffset + 3;
                mMediaBoxInfo.mRptPlay = (byte) (bArr[i2] == 0 ? 1 : 0);
                mMediaBoxInfo.mSinglePlay = (byte) (bArr[i2] == 1 ? 1 : 0);
                mMediaBoxInfo.mRandomPlay = (byte) (bArr[i2] == 2 ? 1 : 0);
                mMediaBoxInfo.mScan = (byte) (bArr[i2] == 3 ? 1 : 0);
                mMediaBoxInfo.mDiskScan = (byte) (bArr[i2] == 4 ? 1 : 0);
                MediaBoxInfo mediaBoxInfo4 = mMediaBoxInfo;
                mediaBoxInfo4.mPlayTime = ((bArr[protocalStartOffset + 5] & 255) * 60) + (bArr[protocalStartOffset + 6] & 255);
                byte b2 = bArr[protocalStartOffset + 7];
                if (b2 == 0) {
                    mediaBoxInfo4.mWorkStatus = (byte) 0;
                } else if (b2 == 1) {
                    mediaBoxInfo4.mWorkStatus = (byte) 12;
                } else if (b2 == 2) {
                    mediaBoxInfo4.mWorkStatus = (byte) 11;
                } else if (b2 == 3) {
                    mediaBoxInfo4.mWorkStatus = (byte) 3;
                }
                iCanProtocalCallback.onGetMediaBoxInfo(mMediaBoxInfo);
                break;
        }
        iCanProtocalCallback.onGetOriginalStatus(mOriginalStatus);
    }

    public static void responseMenuInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b = bArr[protocalStartOffset];
        byte b2 = bArr[protocalStartOffset + 1];
        byte b3 = bArr[protocalStartOffset + 2];
        int length = bArr.length - 27;
        byte[] bArr2 = new byte[length];
        System.arraycopy(bArr, protocalStartOffset + 3, bArr2, 0, length);
        if (b == 1) {
            mMenuFirst = new String(bArr2);
        } else if (b == 2) {
            mMenuSecond = new String(bArr2);
        } else if (b == 3) {
            mMenuThird = new String(bArr2);
        }
        MediaBoxInfo mediaBoxInfo = mMediaBoxInfo;
        mediaBoxInfo.mAirtstName = mMenuFirst;
        mediaBoxInfo.mAlbumName = mMenuSecond;
        mediaBoxInfo.mTrackName = mMenuThird;
        iCanProtocalCallback.onGetMediaBoxInfo(mediaBoxInfo);
    }

    public static final void responsePanelKey(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte panelKey = ProtocalConst.getPanelKey(bArr[protocalStartOffset]);
        byte b = bArr[protocalStartOffset + 1];
        if (bArr[protocalStartOffset] != 1 && bArr[protocalStartOffset] != 2 && bArr[protocalStartOffset] != 3 && bArr[protocalStartOffset] != 4) {
            if (bArr[protocalStartOffset] == 0 && b == 0 && !AbsCanProtocalUtil.isReleasePanel) {
                AbsCanProtocalUtil.isReleasePanel = true;
                panelKey = ProtocalConst.getPanelKey(AbsCanProtocalUtil.keycodeTempPanel);
            } else if (bArr[protocalStartOffset] != 0) {
                AbsCanProtocalUtil.isReleasePanel = false;
                AbsCanProtocalUtil.keycodeTempPanel = bArr[protocalStartOffset];
            }
            iCanProtocalCallback.onGetSWCKey(panelKey, bArr[protocalStartOffset], b);
            return;
        }
        if (b > 5) {
            b = 5;
        }
        for (int i = 0; i < b; i++) {
            iCanProtocalCallback.onGetSWCKey(panelKey, bArr[protocalStartOffset], (byte) 1);
            try {
                Thread.sleep(50L);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            iCanProtocalCallback.onGetSWCKey(panelKey, bArr[protocalStartOffset], (byte) 0);
            try {
                Thread.sleep(50L);
            } catch (InterruptedException e2) {
                e2.printStackTrace();
            }
        }
    }

    public static final void responseParkingAssist(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        boolean z = true;
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset() + 1;
        boolean z2 = ((bArr[protocalStartOffset] >> 6) & 3) == 1 || ((bArr[protocalStartOffset] >> 6) & 3) == 3;
        if (((bArr[protocalStartOffset] >> 6) & 3) != 2 && ((bArr[protocalStartOffset] >> 6) & 3) != 3) {
            z = false;
        }
        iCanProtocalCallback.onGetSafeInfo(z2, z);
    }

    public static final void responseRadarState(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback, byte b) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (b == 34) {
            radarState.mBackLeftDangerousLevel = getRadarLevel(bArr[protocalStartOffset]);
            radarState.mBackLeftCenterDangerousLevel = getRadarLevel(bArr[protocalStartOffset + 1]);
            radarState.mBackRightCenterDangerousLevel = getRadarLevel(bArr[protocalStartOffset + 2]);
            radarState.mBackRightDangerousLevel = getRadarLevel(bArr[protocalStartOffset + 3]);
        } else if (b == 35) {
            radarState.mFrontLeftDangerousLevel = getRadarLevel(bArr[protocalStartOffset]);
            radarState.mFrontLeftCenterDangerousLevel = getRadarLevel(bArr[protocalStartOffset + 1]);
            radarState.mFrontRightCenterDangerousLevel = getRadarLevel(bArr[protocalStartOffset + 2]);
            radarState.mFrontRightDangerousLevel = getRadarLevel(bArr[protocalStartOffset + 3]);
        }
        iCanProtocalCallback.onGetRadarState(radarState);
    }

    private static int sLastLoggedSwcAngle = Integer.MIN_VALUE;

    public static final void responseSWCAngle(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        int byteArrToInt = JavaDecode.byteArrToInt(bArr, protocalStartOffset, 1, false);
        int i = protocalStartOffset + 1;
        int byteArrToInt2 = JavaDecode.byteArrToInt(bArr, i, 1, false) * 256;
        int angle = ((bArr[i] >> 7) & 1) == 1 ? (byteArrToInt + byteArrToInt2) - 65536 : byteArrToInt + byteArrToInt2;
        if (sLastLoggedSwcAngle == Integer.MIN_VALUE || Math.abs(angle - sLastLoggedSwcAngle) >= 10) {
            sLastLoggedSwcAngle = angle;
            CanMonitorLogger.log("SWC_ANGLE", "FOUND angle=" + angle + " raw=" + CanMonitorLogger.hex(bArr));
        }
        iCanProtocalCallback.onGetSWCAngle(angle, 5370.0f);
    }

    public static final void responseSWCKey(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte swcKey = ProtocalConst.getSwcKey(bArr[protocalStartOffset]);
        byte b = bArr[protocalStartOffset + 1];
        int i = bArr[protocalStartOffset] & 255;
        byte b2 = mCentralState.mUser_SOCBlance_ls;
        if (b2 == 1) {
            if (i == 129 || i == 130 || i == 134) {
                return;
            }
        } else if (b2 == 2 && (i == 1 || i == 2 || i == 48)) {
            return;
        }
        if (bArr[protocalStartOffset] == 0 && b == 0 && !AbsCanProtocalUtil.isRelease) {
            AbsCanProtocalUtil.isRelease = true;
            swcKey = ProtocalConst.getSwcKey(AbsCanProtocalUtil.keycodeTemp);
        } else if (bArr[protocalStartOffset] != 0) {
            AbsCanProtocalUtil.isRelease = false;
            AbsCanProtocalUtil.keycodeTemp = bArr[protocalStartOffset];
        }
        iCanProtocalCallback.onGetSWCKey(swcKey, bArr[protocalStartOffset], b);
    }

    public static final void responseSourceKey(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        byte sourceKey = ProtocalConst.getSourceKey(bArr[absCanProtocal.getProtocalStartOffset()]);
        iCanProtocalCallback.onGetSWCKey(sourceKey, (byte) 0, (byte) 1);
        try {
            Thread.sleep(50L);
            iCanProtocalCallback.onGetSWCKey(sourceKey, (byte) 0, (byte) 0);
        } catch (Exception unused) {
        }
    }

    public static final void responseTripInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        byte b = bArr[protocalStartOffset];
        if (b == 1) {
            TripInfo tripInfo = mTripInfo;
            tripInfo.mInstantOilConsumption = bArr[protocalStartOffset + 1];
            tripInfo.mCurrentAverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 2, 2, false) / 10.0f;
            mTripInfo.mHistoryAverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 4, 2, false) / 10.0f;
            mTripInfo.mAverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 6, 2, false) / 10.0f;
            mTripInfo.mTripA_DriverMileage = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 8, 3, false) / 10.0f;
            mTripInfo.mCanDriverMileage = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 11, 2, false);
            TripInfo tripInfo2 = mTripInfo;
            int i = protocalStartOffset + 13;
            tripInfo2.mMileageUnit = (byte) ((bArr[i] >> 7) & 1);
            int i2 = (bArr[i] >> 4) & 3;
            if (i2 == 0) {
                tripInfo2.mAverageOilUnit = (byte) 2;
            } else if (i2 == 1) {
                tripInfo2.mAverageOilUnit = (byte) 1;
            } else if (i2 == 2) {
                tripInfo2.mAverageOilUnit = (byte) 0;
            }
            int i3 = bArr[i] & 3;
            if (i3 == 0) {
                mTripInfo.mInstantOilUnit = (byte) 2;
            } else if (i3 == 1) {
                mTripInfo.mInstantOilUnit = (byte) 1;
            } else if (i3 == 2) {
                mTripInfo.mInstantOilUnit = (byte) 0;
            }
            switch (bArr[protocalStartOffset + 14]) {
                case 0:
                    mTripInfo.mOilConsumptionMileage = 60.0f;
                    break;
                case 1:
                    mTripInfo.mOilConsumptionMileage = 10.0f;
                    break;
                case 2:
                    mTripInfo.mOilConsumptionMileage = 12.0f;
                    break;
                case 3:
                    mTripInfo.mOilConsumptionMileage = 20.0f;
                    break;
                case 4:
                    mTripInfo.mOilConsumptionMileage = 30.0f;
                    break;
                case 5:
                    mTripInfo.mOilConsumptionMileage = 40.0f;
                    break;
                case 6:
                    mTripInfo.mOilConsumptionMileage = 50.0f;
                    break;
                case 7:
                    mTripInfo.mOilConsumptionMileage = 60.0f;
                    break;
                case 8:
                    mTripInfo.mOilConsumptionMileage = 70.0f;
                    break;
                case 9:
                    mTripInfo.mOilConsumptionMileage = 80.0f;
                    break;
                case 10:
                    mTripInfo.mOilConsumptionMileage = 90.0f;
                    break;
                case 11:
                    mTripInfo.mOilConsumptionMileage = 100.0f;
                    break;
            }
        } else if (b == 2) {
            mTripInfo.mTripA_DriverMileage1 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 1, 3, false) / 10.0f;
            mTripInfo.mTripA_AverageOilConsumption1 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 4, 2, false) / 10.0f;
            mTripInfo.mTripA_DriverMileage2 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 6, 3, false) / 10.0f;
            mTripInfo.mTripA_AverageOilConsumption2 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 9, 2, false) / 10.0f;
            mTripInfo.mTripA_DriverMileage3 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 11, 3, false) / 10.0f;
            mTripInfo.mTripA_AverageOilConsumption3 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 14, 2, false) / 10.0f;
        } else if (b == 3) {
            mTripInfo.mBatteryLevel = GeneratedOutlineSupport.outline26(protocalStartOffset, 1, bArr, 1, false, new StringBuilder(), "%");
        } else if (b == 4) {
            mTripInfo.mTripA_AverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 1, 2, false) / 10.0f;
            mTripInfo.mTripB_AverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 3, 2, false) / 10.0f;
            mTripInfo.mAverageSpeed = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 5, 1, false);
            mTripInfo.mDriverTime = GeneratedOutlineSupport.outline27(protocalStartOffset, 6, bArr, 1, false, new StringBuilder(), ":", protocalStartOffset, 7, bArr, 1, false);
        } else if (b == 5) {
            mTripInfo.mTripB_DriverMileage = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 1, 3, false) / 10.0f;
            mTripInfo.mTripB_AverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 4, 2, false) / 10.0f;
            switch (bArr[protocalStartOffset + 22]) {
                case 0:
                    mTripInfo.mOilConsumptionMileage = 60.0f;
                    break;
                case 1:
                    mTripInfo.mOilConsumptionMileage = 10.0f;
                    break;
                case 2:
                    mTripInfo.mOilConsumptionMileage = 12.0f;
                    break;
                case 3:
                    mTripInfo.mOilConsumptionMileage = 20.0f;
                    break;
                case 4:
                    mTripInfo.mOilConsumptionMileage = 30.0f;
                    break;
                case 5:
                    mTripInfo.mOilConsumptionMileage = 40.0f;
                    break;
                case 6:
                    mTripInfo.mOilConsumptionMileage = 50.0f;
                    break;
                case 7:
                    mTripInfo.mOilConsumptionMileage = 60.0f;
                    break;
                case 8:
                    mTripInfo.mOilConsumptionMileage = 70.0f;
                    break;
                case 9:
                    mTripInfo.mOilConsumptionMileage = 80.0f;
                    break;
                case 10:
                    mTripInfo.mOilConsumptionMileage = 90.0f;
                    break;
                case 11:
                    mTripInfo.mOilConsumptionMileage = 100.0f;
                    break;
            }
        }
        iCanProtocalCallback.onGetTripInfo(mTripInfo);
    }

    public static final void responseVolumeInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        iCanProtocalCallback.onGetVolumeInfo(bArr[protocalStartOffset] == 1, bArr[protocalStartOffset + 1] & 255);
    }
}
