package com.nwd.can.service.abs;

import com.android.utils.uart.UartCommunication;
import com.nwd.can.sdk.util.ALog;
import com.nwd.can.service.util.AppUtil;
import com.nwd.can.setting.ui.common.view.LogView;

/* loaded from: classes.dex */
public abstract class AbsCanProtocalUtil {
    public static boolean isRelease = false;
    public static boolean isReleasePanel = false;
    public static boolean isUpdateCan = false;
    public static byte keycodeTemp;
    public static byte keycodeTempPanel;

    public static void addCheckSumAndWriteData2Uart4CanBox(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte[] bArr) {
        if (isUpdateCan || absCanProtocal == null) {
            return;
        }
        if (uartCommunication == null) {
            ALog.print("uart is null");
            return;
        }
        absCanProtocal.calCheckSumAndWrite(bArr);
        // Diagnostics for every profile except Raise (honda/raise logs its own TX_* tags): Hiworld 5A A5 etc.
        // Deduplicated per frame kind inside CanMonitorLogger.frame (same method the Raise RX path already uses,
        // so no new method reference in classes.dex).
        if (bArr != null && bArr.length > 0 && bArr[0] != 46) {
            com.nwd.can.service.impl.manager.nwd.CanMonitorLogger.frame("TX", bArr);
        }
        if (LogView.getInstance() != null && (LogView.getInstance().getType() == 2 || LogView.getInstance().getType() == 0)) {
            LogView.getInstance().addList(AppUtil.getStr(bArr, 2));
        }
        writeDataToCanBox(uartCommunication, bArr);
    }

    public static void requestCanBoxConnect(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, boolean z) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(1, b);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = z ? (byte) 1 : (byte) 0;
        addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestFrameData(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, byte b2) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, b);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = b2;
        addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestFrameData(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, byte b2, byte b3) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(2, b);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = b2;
        generateNullProtocal[protocalStartOffset + 1] = b3;
        addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestFrameData1(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, byte b2) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(1, b);
        generateNullProtocal[absCanProtocal.getProtocalStartOffset()] = b2;
        addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static void requestFrameData4HW(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte b, byte b2) {
        if (uartCommunication == null || absCanProtocal == null) {
            return;
        }
        byte[] generateNullProtocal = absCanProtocal.generateNullProtocal(3, b);
        int protocalStartOffset = absCanProtocal.getProtocalStartOffset();
        generateNullProtocal[protocalStartOffset] = 5;
        generateNullProtocal[protocalStartOffset + 1] = 1;
        generateNullProtocal[protocalStartOffset + 2] = b2;
        addCheckSumAndWriteData2Uart4CanBox(uartCommunication, absCanProtocal, generateNullProtocal);
    }

    public static final void responseACKToCanBox(UartCommunication uartCommunication, AbsCanProtocal absCanProtocal, byte[] bArr) {
        if (isUpdateCan) {
            return;
        }
        if (uartCommunication == null) {
            ALog.print("uart is null");
        } else if (bArr == null || bArr.length == 0) {
            ALog.print("ackProtocal[]  is null");
        } else {
            writeDataToCanBox(uartCommunication, bArr);
        }
    }

    public static void writeDataToCanBox(UartCommunication uartCommunication, byte[] bArr) {
        try {
            uartCommunication.writeData(bArr);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public final void addCheckSumAndWriteData2Uart4CanBoxUpdate(UartCommunication uartCommunication, byte[] bArr) {
        if (uartCommunication == null) {
            ALog.print("uart is null");
            return;
        }
        if (LogView.getInstance() != null && (LogView.getInstance().getType() == 2 || LogView.getInstance().getType() == 0)) {
            LogView.getInstance().addList(AppUtil.getStr(bArr, 2));
        }
        writeDataToCanBox(uartCommunication, bArr);
    }

    public void setIsUpdateCan(boolean z) {
        isUpdateCan = z;
    }
}
