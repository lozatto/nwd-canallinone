package com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld;

import com.android.utils.uart.UartCommunication;
import com.nwd.can.sdk.data.DoorInfo;
import com.nwd.can.sdk.data.RadarState;
import com.nwd.can.sdk.data.media.AbsMediaInfo;
import com.nwd.can.sdk.data.media.MediaInfo;
import com.nwd.can.sdk.util.ALog;
import com.nwd.can.sdk.util.JavaDecode;
import com.nwd.can.service.abs.AbsCanProtocal;
import com.nwd.can.service.abs.AbsCanProtocalUtil;
import com.nwd.can.service.data.TripInfo;
import com.nwd.can.service.util.DateUtil;
import java.io.UnsupportedEncodingException;

/* loaded from: classes.dex */
public class CanProtocalUtil extends AbsCanProtocalUtil {
    public static TripInfo mTripInfo = new TripInfo();
    public static RadarState radarState = new RadarState();

    public interface ICanProtocalCallback {
        void onGetCameraWork(boolean z);

        void onGetCanVersion(String str);

        void onGetDoorState(DoorInfo doorInfo);

        void onGetRadarState(RadarState radarState);

        void onGetSWCAngle(int i, float f);

        void onGetSWCKey(byte b, byte b2, byte b3);

        void onGetTripInfo(TripInfo tripInfo);
    }

    public static byte getRadarLevel(byte b) {
        if (b == 1) {
            return (byte) 10;
        }
        if (b == 2) {
            return (byte) 7;
        }
        if (b != 3) {
            return b != 4 ? (byte) 0 : (byte) 2;
        }
        return (byte) 5;
    }

    public static void queryInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(3, (byte) 106);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 5;
        generateNullProtocal[protocalStartOffset + 1] = 1;
        generateNullProtocal[protocalStartOffset + 2] = b;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void receive(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        byte dataType = absCanProtocal.getDataType(bArr);
        if (dataType == -24) {
            responseCameraInfo(absCanProtocal, bArr, iCanProtocalCallback);
            return;
        }
        if (dataType == -16) {
            responseCanVersionInfo(absCanProtocal, bArr, iCanProtocalCallback);
            return;
        }
        if (dataType == 65 || dataType == -41) {
            int radarOffset = (dataType == -41) ? absCanProtocal.getProtocalStartOffset() + 1 : absCanProtocal.getProtocalStartOffset();
            responseRadarState(absCanProtocal, bArr, iCanProtocalCallback, radarOffset);
            return;
        }
        if (dataType == 17) {
            responseCarBaseInfo(absCanProtocal, bArr, iCanProtocalCallback);
            return;
        }
        if (dataType == 18) {
            responseDoorInfo(absCanProtocal, bArr, iCanProtocalCallback);
        } else if (dataType == 22) {
            responseTripInfo(absCanProtocal, bArr, iCanProtocalCallback, (byte) 22);
        } else {
            if (dataType != 23) {
                return;
            }
            responseTripInfo(absCanProtocal, bArr, iCanProtocalCallback, (byte) 23);
        }
    }

    public static final void requestBtInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, String str) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(32, (byte) -25);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = b;
        if (str != null) {
            try {
                byte[] bytes = str.getBytes("ascii");
                for (int i = 0; i < 30 && i < bytes.length; i++) {
                    generateNullProtocal[protocalStartOffset + i + 1] = bytes[i];
                }
                generateNullProtocal[protocalStartOffset + 31] = 0;
            } catch (UnsupportedEncodingException e) {
                ALog.print("requestBtInfo  throw e");
                e.printStackTrace();
            }
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestCameraModeSetting(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -14);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = b;
        generateNullProtocal[protocalStartOffset + 1] = -1;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestCanVersionInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal) {
        queryInfo(uartCommunication, absCanProtocal, (byte) -16);
    }

    public static void requestCarIncoState(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, boolean z, boolean z2, boolean z3, int i) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(10, (byte) -26);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = (byte) ((((z3 ? 1 : 0) * 32) + ((z2 ? 1 : 0) * 64) + ((z ? 1 : 0) * 128)) & 255);
        generateNullProtocal[protocalStartOffset + 4] = (byte) i;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestCarType(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) 45);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 2;
        generateNullProtocal[protocalStartOffset + 1] = b;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestCarTypePersist(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte carType) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) 0x24);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = carType;
        generateNullProtocal[protocalStartOffset + 1] = 2;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestID3AlbumName(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, String str) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(32, (byte) -29);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (str == null) {
            str = "";
        }
        try {
            byte[] bytes = str.getBytes("UnicodeBigUnmarked");
            for (int i = 0; i < 30 && i < bytes.length; i++) {
                generateNullProtocal[protocalStartOffset + i] = bytes[i];
            }
            for (int i2 = 0; i2 < 30 && i2 < str.length(); i2++) {
                generateNullProtocal[protocalStartOffset + i2] = bytes[i2];
            }
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
    }

    public static void requestID3ArtistName(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, String str) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(32, (byte) -28);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (str == null) {
            str = "";
        }
        try {
            byte[] bytes = str.getBytes("UnicodeBigUnmarked");
            for (int i = 0; i < 30 && i < bytes.length; i++) {
                generateNullProtocal[protocalStartOffset + i] = bytes[i];
            }
            for (int i2 = 0; i2 < 30 && i2 < str.length(); i2++) {
                generateNullProtocal[protocalStartOffset + i2] = bytes[i2];
            }
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
    }

    public static void requestID3FoldName(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, String str) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(32, (byte) -27);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (str == null) {
            str = "";
        }
        try {
            byte[] bytes = str.getBytes("UnicodeBigUnmarked");
            for (int i = 0; i < 30 && i < bytes.length; i++) {
                generateNullProtocal[protocalStartOffset + i] = bytes[i];
            }
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
    }

    public static void requestID3SetInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, AbsMediaInfo absMediaInfo) throws InterruptedException {
        if (absMediaInfo == null) {
            return;
        }
        if (!(absMediaInfo instanceof MediaInfo)) {
            requestID3TitleName(uartCommunication, absCanProtocal, "");
            requestID3ArtistName(uartCommunication, absCanProtocal, "");
            requestID3AlbumName(uartCommunication, absCanProtocal, "");
            requestID3FoldName(uartCommunication, absCanProtocal, "");
            return;
        }
        MediaInfo mediaInfo = (MediaInfo) absMediaInfo;
        requestID3FoldName(uartCommunication, absCanProtocal, mediaInfo.getFolderName());
        Thread.sleep(100L);
        requestID3TitleName(uartCommunication, absCanProtocal, mediaInfo.getMediaName());
        Thread.sleep(100L);
        requestID3ArtistName(uartCommunication, absCanProtocal, mediaInfo.getMediaArtist());
        Thread.sleep(100L);
        requestID3AlbumName(uartCommunication, absCanProtocal, mediaInfo.getMediaAlbum());
    }

    public static void requestID3TitleName(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, String str) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(32, (byte) -30);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (str == null) {
            str = "";
        }
        try {
            byte[] bytes = str.getBytes("UnicodeBigUnmarked");
            for (int i = 0; i < 30 && i < bytes.length; i++) {
                generateNullProtocal[protocalStartOffset + i] = bytes[i];
            }
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
    }

    public static void requestRightCameraStatusOpen(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, int i) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -14);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 7;
        generateNullProtocal[protocalStartOffset + 1] = 1;
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestSetTimeInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, DateUtil dateUtil) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(3, (byte) -75);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = (byte) dateUtil.getHour();
        generateNullProtocal[protocalStartOffset + 1] = (byte) dateUtil.getMinute();
        generateNullProtocal[protocalStartOffset + 2] = (byte) dateUtil.getSecond();
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        // Date for the i-MID: stock only sends B5 (h/m/s), so the i-MID date never changes. The honda/hiworld HDF3
        // profile's CB frame (0A CB 00 hh mm ss dow 00 yy mm dd 00) was confirmed in the car to update the i-MID
        // date through this Hiworld box, so send it too. Skipped while the system clock is still unsynced.
        if (dateUtil.getYear() >= 2026) {
            byte[] cb = absCanProtocal.generateNullProtocal(10, (byte) -53);
            cb[protocalStartOffset + 1] = (byte) dateUtil.getHour();
            cb[protocalStartOffset + 2] = (byte) dateUtil.getMinute();
            cb[protocalStartOffset + 3] = (byte) dateUtil.getSecond();
            cb[protocalStartOffset + 4] = (byte) dateUtil.getDayOfWeek();
            cb[protocalStartOffset + 6] = (byte) (dateUtil.getYear() - 2000);
            cb[protocalStartOffset + 7] = (byte) (dateUtil.getMonth() + 1);
            cb[protocalStartOffset + 8] = (byte) dateUtil.getDayOfMonth();
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, cb);
        }
    }

    public static void requestSettingInfo(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, byte b2) {
        if (b == 112) {
            byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, (byte) -14);
            int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
            generateNullProtocal[protocalStartOffset] = 6;
            generateNullProtocal[protocalStartOffset + 1] = -1;
            AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
        }
    }

    public static final void requestSourceInfoAndString(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, String str) {
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(13, (byte) -31);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = b;
        if (str != null) {
            try {
                byte[] bytes = str.getBytes("ascii");
                for (int i = 0; i < 12; i++) {
                    if (i >= bytes.length) {
                        break;
                    }
                    generateNullProtocal[protocalStartOffset + i + 1] = bytes[i];
                }
            } catch (UnsupportedEncodingException e) {
                ALog.print("requestSourceInfoAndString  throw e");
                e.printStackTrace();
            }
        }
        AbsCanProtocalUtil.addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void requestStartOrEnd(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal) {
    }

    public static final void requestVolumeStatus(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, boolean z, int i) {
    }

    public static void responseCameraInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        iCanProtocalCallback.onGetCameraWork(bArr[absCanProtocal.getProtocalStartOffset() + 2] == 1);
    }

    public static void responseCanVersionInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        iCanProtocalCallback.onGetCanVersion(new String(bArr, absCanProtocal.getProtocalStartOffset(), absCanProtocal.getProtocalLength(bArr)));
    }

    public static void responseCarBaseInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        int i = protocalStartOffset + 2;
        byte swcKey = ProtocalConst.getSwcKey(bArr[i]);
        byte b = bArr[protocalStartOffset + 3];
        if (bArr[i] == 0 && !AbsCanProtocalUtil.isRelease) {
            AbsCanProtocalUtil.isRelease = true;
            iCanProtocalCallback.onGetSWCKey(ProtocalConst.getSwcKey(AbsCanProtocalUtil.keycodeTemp), bArr[i], b);
        } else if (bArr[i] != 0) {
            AbsCanProtocalUtil.isRelease = false;
            AbsCanProtocalUtil.keycodeTemp = bArr[i];
            iCanProtocalCallback.onGetSWCKey(swcKey, bArr[i], b);
        }
        int i2 = bArr[protocalStartOffset + 7] & 255;
        int i3 = protocalStartOffset + 6;
        int i4 = (bArr[i3] & Byte.MAX_VALUE) * 256;
        iCanProtocalCallback.onGetSWCAngle(((bArr[i3] >> 7) & 1) == 1 ? 0 - (i2 + i4) : i2 + i4, 5200.0f);
    }

    public static void responseDoorInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        DoorInfo doorInfo = new DoorInfo();
        int i = protocalStartOffset + 2;
        doorInfo.mFrontLeftDoor = (byte) ((bArr[i] >> 7) & 1);
        doorInfo.mFrontRightDoor = (byte) ((bArr[i] >> 6) & 1);
        doorInfo.mBackLeftDoor = (byte) ((bArr[i] >> 5) & 1);
        doorInfo.mBackRightDoor = (byte) ((bArr[i] >> 4) & 1);
        doorInfo.mTrunk = (byte) ((bArr[i] >> 3) & 1);
        doorInfo.mFrontCover = (byte) ((bArr[i] >> 2) & 1);
        iCanProtocalCallback.onGetDoorState(doorInfo);
    }

    public static void responseRadarState(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback, int radarOffset) {
        radarState.mBackLeftDangerousLevel = getRadarLevel(bArr[radarOffset]);
        radarState.mBackLeftCenterDangerousLevel = getRadarLevel(bArr[radarOffset + 1]);
        radarState.mBackRightCenterDangerousLevel = getRadarLevel(bArr[radarOffset + 2]);
        radarState.mBackRightDangerousLevel = getRadarLevel(bArr[radarOffset + 3]);
        int i = radarOffset + 4;
        radarState.mFrontLeftDangerousLevel = getRadarLevel(bArr[i]);
        radarState.mFrontLeftCenterDangerousLevel = getRadarLevel(bArr[i]);
        int i2 = radarOffset + 7;
        radarState.mFrontRightCenterDangerousLevel = getRadarLevel(bArr[i2]);
        radarState.mFrontRightDangerousLevel = getRadarLevel(bArr[i2]);
        iCanProtocalCallback.onGetRadarState(radarState);
    }

    public static final void responseTripInfo(AbsCanProtocal absCanProtocal, byte[] bArr, ICanProtocalCallback iCanProtocalCallback, byte b) {
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        if (b == 22) {
            TripInfo tripInfo = mTripInfo;
            tripInfo.mInstantOilConsumption = bArr[protocalStartOffset];
            tripInfo.mCurrentAverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 1, 2, false) / 10.0f;
            mTripInfo.mHistoryAverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 3, 2, false) / 10.0f;
            mTripInfo.mAverageOilConsumption = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 5, 2, false) / 10.0f;
            mTripInfo.mTripA_DriverMileage = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 7, 3, false) / 10.0f;
            mTripInfo.mCanDriverMileage = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 10, 2, false);
            TripInfo tripInfo2 = mTripInfo;
            int i = protocalStartOffset + 12;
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
            switch (bArr[protocalStartOffset + 13]) {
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
                    mTripInfo.mOilConsumptionMileage = 70.0f;
                    break;
                case 8:
                    mTripInfo.mOilConsumptionMileage = 80.0f;
                    break;
                case 9:
                    mTripInfo.mOilConsumptionMileage = 90.0f;
                    break;
                case 10:
                    mTripInfo.mOilConsumptionMileage = 100.0f;
                    break;
            }
        } else if (b == 23) {
            mTripInfo.mTripA_DriverMileage1 = JavaDecode.byteArrToInt(bArr, protocalStartOffset, 3, false) / 10.0f;
            mTripInfo.mTripA_AverageOilConsumption1 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 3, 2, false) / 10.0f;
            mTripInfo.mTripA_DriverMileage2 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 5, 3, false) / 10.0f;
            mTripInfo.mTripA_AverageOilConsumption2 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 8, 2, false) / 10.0f;
            mTripInfo.mTripA_DriverMileage3 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 10, 3, false) / 10.0f;
            mTripInfo.mTripA_AverageOilConsumption3 = JavaDecode.byteArrToInt(bArr, protocalStartOffset + 13, 2, false) / 10.0f;
        }
        iCanProtocalCallback.onGetTripInfo(mTripInfo);
    }
}
