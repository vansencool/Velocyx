package net.vansencool.velocyx.api;

import net.vansencool.velocyx.api.rtp.RtpFactory;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;

/**
 * Registration of the running plugin into the Velocyx API.
 */
public final class ApiRegistration {
    private static final Method REGISTER;
    private static final Method UNREGISTER;

    static {
        try {
            REGISTER = VelocyxAPI.class.getDeclaredMethod("register", RtpFactory.class);
            REGISTER.setAccessible(true);
            UNREGISTER = VelocyxAPI.class.getDeclaredMethod("unregister");
            UNREGISTER.setAccessible(true);
        } catch (NoSuchMethodException failure) {
            throw new ExceptionInInitializerError(failure);
        }
    }

    private ApiRegistration() {
        throw new UnsupportedOperationException("This class cannot be instantiated.");
    }

    /**
     * Makes the factory available through the API.
     */
    public static void register(@NotNull RtpFactory factory) {
        try {
            REGISTER.invoke(null, factory);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not register the Velocyx API", failure);
        }
    }

    /**
     * Removes the factory from the API.
     */
    public static void unregister() {
        try {
            UNREGISTER.invoke(null);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not unregister the Velocyx API", failure);
        }
    }
}
