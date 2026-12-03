package org.ocp3.callpilot;

public final class PhoneApplication extends android.app.Application {
    @Override public void onCreate(){super.onCreate();L10n.init(this);}
}
