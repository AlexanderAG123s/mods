package com.sammwy.retrocraftcinebloco.client.peraos;

import com.nathan.mobilenetworks.PhoneCalls;
import com.nathan.mobilenetworks.calls.CallEngine;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Access bridge for MobileNetworks client-side CallClient APIs via reflection.
 * Located in com.sammwy.retrocraftcinebloco package to avoid JPMS split-package collisions.
 */
public final class MobileNetworksClientBridge {

    private static Class<?> CALL_CLIENT;
    private static Field FIELD_CONTACTS;
    private static Field FIELD_OWN_NUMBER;
    private static Method METHOD_CURRENT;
    private static Method METHOD_INCOMING;
    private static Method METHOD_ACTIVE;
    private static Method METHOD_MUTED;
    private static Method METHOD_SPEAKERPHONE;
    private static Method METHOD_SPEAKER_ALLOWED;
    private static Method METHOD_TIMER;
    private static Method METHOD_DIAL;
    private static Method METHOD_ACTION;

    static {
        try {
            CALL_CLIENT = Class.forName("com.nathan.mobilenetworks.client.CallClient");

            try {
                FIELD_CONTACTS = CALL_CLIENT.getDeclaredField("contacts");
                FIELD_CONTACTS.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                FIELD_OWN_NUMBER = CALL_CLIENT.getDeclaredField("ownNumber");
                FIELD_OWN_NUMBER.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_CURRENT = CALL_CLIENT.getDeclaredMethod("current");
                METHOD_CURRENT.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_INCOMING = CALL_CLIENT.getDeclaredMethod("incoming");
                METHOD_INCOMING.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_ACTIVE = CALL_CLIENT.getDeclaredMethod("active");
                METHOD_ACTIVE.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_MUTED = CALL_CLIENT.getDeclaredMethod("muted");
                METHOD_MUTED.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_SPEAKERPHONE = CALL_CLIENT.getDeclaredMethod("speakerphone");
                METHOD_SPEAKERPHONE.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_SPEAKER_ALLOWED = CALL_CLIENT.getDeclaredMethod("speakerAllowed");
                METHOD_SPEAKER_ALLOWED.setAccessible(true);
            } catch (Throwable ignored) {
                try {
                    METHOD_SPEAKER_ALLOWED = CALL_CLIENT.getDeclaredMethod("speakerphoneAllowed");
                    METHOD_SPEAKER_ALLOWED.setAccessible(true);
                } catch (Throwable ignored2) {}
            }

            try {
                METHOD_TIMER = CALL_CLIENT.getDeclaredMethod("timer");
                METHOD_TIMER.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_DIAL = CALL_CLIENT.getDeclaredMethod("dial", UUID.class);
                METHOD_DIAL.setAccessible(true);
            } catch (Throwable ignored) {}

            try {
                METHOD_ACTION = CALL_CLIENT.getDeclaredMethod("action", String.class);
                METHOD_ACTION.setAccessible(true);
            } catch (Throwable ignored) {}

        } catch (Throwable t) {
            // MobileNetworks not installed or loaded yet
        }
    }

    private MobileNetworksClientBridge() {}

    @SuppressWarnings("unchecked")
    public static List<PhoneCalls.Contact> getContacts() {
        try {
            if (FIELD_CONTACTS != null) {
                Object val = FIELD_CONTACTS.get(null);
                if (val instanceof List) {
                    return (List<PhoneCalls.Contact>) val;
                }
            }
        } catch (Throwable ignored) {}
        return Collections.emptyList();
    }

    public static String getOwnNumber() {
        try {
            if (FIELD_OWN_NUMBER != null) {
                Object val = FIELD_OWN_NUMBER.get(null);
                return val != null ? val.toString() : null;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static CallEngine.View getCurrentView() {
        try {
            if (METHOD_CURRENT != null) {
                return (CallEngine.View) METHOD_CURRENT.invoke(null);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static boolean isIncoming() {
        try {
            if (METHOD_INCOMING != null) {
                Object res = METHOD_INCOMING.invoke(null);
                return res instanceof Boolean && (Boolean) res;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static boolean isActive() {
        try {
            if (METHOD_ACTIVE != null) {
                Object res = METHOD_ACTIVE.invoke(null);
                return res instanceof Boolean && (Boolean) res;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static boolean isMuted() {
        try {
            if (METHOD_MUTED != null) {
                Object res = METHOD_MUTED.invoke(null);
                return res instanceof Boolean && (Boolean) res;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static boolean isSpeakerphone() {
        try {
            if (METHOD_SPEAKERPHONE != null) {
                Object res = METHOD_SPEAKERPHONE.invoke(null);
                return res instanceof Boolean && (Boolean) res;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static boolean isSpeakerAllowed() {
        try {
            if (METHOD_SPEAKER_ALLOWED != null) {
                Object res = METHOD_SPEAKER_ALLOWED.invoke(null);
                return res instanceof Boolean && (Boolean) res;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static String getTimer() {
        try {
            if (METHOD_TIMER != null) {
                Object res = METHOD_TIMER.invoke(null);
                return res != null ? res.toString() : "00:00";
            }
        } catch (Throwable ignored) {}
        return "00:00";
    }

    public static void dial(UUID target) {
        try {
            if (METHOD_DIAL != null) {
                METHOD_DIAL.invoke(null, target);
            }
        } catch (Throwable ignored) {}
    }

    public static void action(String act) {
        try {
            if (METHOD_ACTION != null) {
                METHOD_ACTION.invoke(null, act);
            }
        } catch (Throwable ignored) {}
    }
}

