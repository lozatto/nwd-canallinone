package com.nwd.can.service.impl.carcase.honda_civic_crv.hiworld;

import java.util.HashMap;
import java.util.Map;

/* loaded from: classes.dex */
public class ProtocalConst {
    public static Map<Byte, Byte> SWCKeyMap;

    public interface BtStateParam {
        public static final byte VALUE_ACTION_BT_BEGIN_CALL_ONLINE = 67;
        public static final byte VALUE_ACTION_BT_INCOMING_CALL = 65;
        public static final byte VALUE_ACTION_BT_OUTGOING_CALL = 66;
        public static final byte VALUE_CONNECTION_EVENT_CONNECT = 64;
        public static final byte VALUE_CONNECTION_EVENT_DISCONNECT = 0;
    }

    public interface CarType {
        public static final byte AUDESAI = 9;
        public static final byte BINGZHI = 10;
        public static final byte CIVIC_2012 = 6;
        public static final byte CIVIC_2014 = 7;
        public static final byte CRV_2012 = 5;
        public static final byte CRV_2015 = 11;
        public static final byte GESITU = 8;
        public static final byte JIEDE = 4;
        public static final byte LIPAI = 3;
        public static final byte YAGE_9_H = 1;
        public static final byte YAGE_9_L = 2;
    }

    public interface ID3TypeParam {
        public static final byte BT_PHONE_NAME = 0;
        public static final byte BT_PHONE_NUM = 1;
        public static final byte SONG_ALBUMS = 3;
        public static final byte SONG_ARTISTS = 4;
        public static final byte SONG_TITLE = 2;
    }

    public interface RequestType {
        public static final byte REQUEST_CAR_TYPE = 45;
        public static final byte REQUEST_HIS_TRALOILCON_SET = 23;
        public static final byte REQUEST_HOST_STATE = -31;
        public static final byte REQUEST_ID3_ALBUM = -29;
        public static final byte REQUEST_ID3_ARITST = -28;
        public static final byte REQUEST_ID3_NAME = -30;
        public static final byte REQUEST_ORIGINAL_INCO_SHOW = -26;
        public static final byte REQUEST_ORIGINAL_SCREEN_SET = -14;
        public static final byte REQUEST_PHONE_INFO = -25;
        public static final byte REQUEST_SETTING_CMD = 106;
        public static final byte REQUEST_TIME_SET = -75;
        public static final byte REQUSET_ID3_FLDNAME = -27;
        public static final byte REQ_CAMERA_SETTING = -14;
        public static final byte REQ_HOST_SETTING = 106;
    }

    public interface ResponseType {
        public static final byte IND_AC_INFO = 49;
        public static final byte IND_BASIC_INFO = 17;
        public static final byte IND_CAMERA_INFO = -24;
        public static final byte IND_CARDOOR_INFO = 18;
        public static final byte IND_CAR_INFO = 50;
        public static final byte IND_ORIGINAL_FUNCTION_INFO = 97;
        public static final byte IND_PROGRAMM_VER = -16;
        public static final byte IND_RADAR_INFO = 65;
        public static final byte IND_TRIP_INFO1 = 22;
        public static final byte IND_TRIP_INFO2 = 23;
        public static final byte[] responseDataTypes = {17, 18, 22, 23, 65, -24, 97, -16, 49, 50};
    }

    public interface SourceDefine {
        public static final byte SOURCE_A2DP = -123;
        public static final byte SOURCE_AM = 4;
        public static final byte SOURCE_AM2 = 5;
        public static final byte SOURCE_AUX = 12;
        public static final byte SOURCE_CAMER = 16;
        public static final byte SOURCE_CANCEL_CANBT = -122;
        public static final byte SOURCE_CANIPOD = 22;
        public static final byte SOURCE_CANUSB = 21;
        public static final byte SOURCE_CD = 6;
        public static final byte SOURCE_DVB = 20;
        public static final byte SOURCE_DVD = 7;
        public static final byte SOURCE_DVDC = 15;
        public static final byte SOURCE_FM = 1;
        public static final byte SOURCE_FM2 = 2;
        public static final byte SOURCE_FM3 = 3;
        public static final byte SOURCE_IPOD = 11;
        public static final byte SOURCE_NAVI = 9;
        public static final byte SOURCE_NONE = 0;
        public static final byte SOURCE_OBD2 = 18;
        public static final byte SOURCE_PHONE = 10;
        public static final byte SOURCE_SD = 14;
        public static final byte SOURCE_TPMS = 17;
        public static final byte SOURCE_TV = 8;
        public static final byte SOURCE_USB = 13;
        public static final byte SOURCE_XM = 19;
    }

    static {
        HashMap hashMap = new HashMap();
        SWCKeyMap = hashMap;
        hashMap.put((byte) 0, (byte) 0);
        SWCKeyMap.put((byte) 1, (byte) 1);
        SWCKeyMap.put((byte) 2, (byte) 2);
        SWCKeyMap.put((byte) 4, (byte) 17);
        SWCKeyMap.put((byte) 5, (byte) 5);
        SWCKeyMap.put((byte) 6, (byte) 12);
        SWCKeyMap.put((byte) 8, (byte) 4);
        SWCKeyMap.put((byte) 9, (byte) 3);
        SWCKeyMap.put((byte) 11, (byte) 7);
    }

    public static byte[][] getMultiKeyDefine() {
        return new byte[][]{new byte[]{6, 15, 12}};
    }

    public static byte getSwcKey(byte b) {
        Byte b2 = SWCKeyMap.get(Byte.valueOf(b));
        if (b2 != null) {
            return b2.byteValue();
        }
        return (byte) 0;
    }
}
