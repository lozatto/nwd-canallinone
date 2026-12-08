package com.nwd.can.service.protocal.hiworld;

import android.text.TextUtils;
import com.nwd.can.sdk.data.define.CanConfig;
import com.nwd.can.service.abs.AbsCanProtocal;
import com.nwd.can.service.abs.AbsCommonProtocalUtil;
import com.nwd.can.service.data.CentralState;
import com.nwd.can.setting.ui.app.canupdate.CanBoxBean;

/* loaded from: classes2.dex */
public class HWCanProtocal5AA5 extends AbsCanProtocal {
    public static final byte MIN_LENGTH_PROTOCAL = 5;
    public static final int OFFSET = 4;
    public static final byte SOF1 = 90;
    public static final byte SOF2 = -91;
    public int mFrameSize = CentralState.SettingType.mLight_DayRunLight_cb;
    public String mUpdateFileName = "can_app.iap";

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public byte calCheckSum(byte[] bArr, int i, int i2) {
        byte b = 0;
        for (int i3 = i + 1; i3 < i2 - 1; i3++) {
            b = (byte) (b + bArr[i3]);
        }
        return (byte) ((b - 1) & 255);
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public void calCheckSumAndWrite(byte[] bArr) {
        bArr[bArr.length - 1] = calCheckSum(bArr, 1, bArr.length);
    }

    @Override // com.android.utils.uart.IUartProtocal
    public int checkCompleteProtocal(byte[] bArr, int i, int i2) {
        byte b = bArr[i];
        if (isCanUpdateData(bArr, i)) {
            return 1;
        }
        if (b != 90) {
            return -2;
        }
        if (i2 < 5) {
            return -1;
        }
        int protocalLength = getProtocalLength(bArr);
        if (protocalLength > 100) {
            return -2;
        }
        if (protocalLength != i2 - 5) {
            return -1;
        }
        byte b2 = bArr[(i + i2) - 1];
        int i3 = i + 1;
        boolean ok = b2 == calCheckSum(bArr, i3, i2) && bArr[i3] == -91;
        if (ok) {
            // Diagnostics: every complete Hiworld frame received from the CAN box (dedup per cmd/sub).
            try {
                com.nwd.can.service.impl.manager.nwd.CanMonitorLogger.frame("RX", java.util.Arrays.copyOfRange(bArr, i, i + i2));
            } catch (Throwable ignored) {
            }
        }
        return ok ? 1 : -2;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public byte[] generateAckProtocal(byte[] bArr) {
        byte[] generateNullProtocal = generateNullProtocal(1, (byte) -1);
        generateNullProtocal[4] = bArr[3];
        calCheckSumAndWrite(generateNullProtocal);
        return generateNullProtocal;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public byte[] generateNullProtocal(int i, byte b) {
        int i2 = i & 255;
        byte[] bArr = new byte[i2 + 5];
        bArr[0] = 90;
        bArr[1] = -91;
        bArr[2] = (byte) i2;
        bArr[3] = b;
        return bArr;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public CanBoxBean getCanIapBean(String str) {
        if (TextUtils.isEmpty(str)) {
            return null;
        }
        CanBoxBean canBoxBean = new CanBoxBean();
        try {
            String[] split = str.split("-");
            canBoxBean.setCanBox(split[0]);
            canBoxBean.setVerCode(String.valueOf(Integer.parseInt(split[1])));
            canBoxBean.setCanBoxVer(str);
            return canBoxBean;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public AbsCommonProtocalUtil getCommonProtocalUtil() {
        return HWCommonCanProtocalUtil.getInstance();
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public byte getDataType(byte[] bArr) {
        return bArr[3];
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public boolean getIsWriteACK() {
        return false;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public int getProtocalLength(byte[] bArr) {
        return bArr[2] & 255;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public int getProtocalStartOffset() {
        return 4;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public int getProtocalUartBitrate() {
        return this.mUartBitrate;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public String getUpdateFileName() {
        return this.mUpdateFileName;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public int getUpdateFrameSize() {
        return this.mFrameSize;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public boolean isCanUpdateData(byte[] bArr, int i) {
        return bArr[i] == 85 || bArr[i] == 69 || bArr[i] == 82 || bArr[i] == 83 || bArr[i] == 66;
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public boolean isCommonData(CanConfig canConfig, byte[] bArr) {
        if (bArr[3] == 26 || bArr[3] == -41) {
            return true;
        }
        if (bArr[3] == 33 && CanConfig.DEVICE_TYPE_WITH_CAN.equals(canConfig.deviceTypeKey)) {
            return true;
        }
        return bArr[3] == 34 && CanConfig.DEVICE_TYPE_WITH_CAN.equals(canConfig.deviceTypeKey);
    }

    @Override // com.nwd.can.service.abs.AbsCanProtocal
    public void setProtocalUartBitrate(int i) {
        this.mUartBitrate = i;
    }
}
