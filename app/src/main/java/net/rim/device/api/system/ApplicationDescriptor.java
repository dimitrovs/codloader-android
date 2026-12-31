/*
 * This file is part of codloader, a compatibility layer for running
 * BlackBerry OS 7 .cod applications on the JVM.
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details: <https://www.gnu.org/licenses/>.
 */

package net.rim.device.api.system;

/** Describes the running application. */
public class ApplicationDescriptor {

    // values match the documented RIM constants (apps inline them)
    public static final byte FLAG_RUN_ON_STARTUP = 1;
    public static final byte FLAG_SYSTEM = 2;
    public static final byte FLAG_AUTO_RESTART = 4;
    public static final int DO_NOT_POWER_ON = 0;
    public static final int POWER_ON = 1;
    public static final int POWER_ON_FOR_AUTO_ON = 2;
    public static final int POWER_ON_ALWAYS = 3;

    private static final ApplicationDescriptor current = new ApplicationDescriptor();

    private int powerOnBehavior = DO_NOT_POWER_ON;
    private String[] args = new String[0];

    public ApplicationDescriptor() {}

    /** Copy of {@code base} whose argument list is replaced. */
    public ApplicationDescriptor(ApplicationDescriptor base, String[] args) {
        if (base != null) powerOnBehavior = base.powerOnBehavior;
        this.args = args == null ? new String[0] : args.clone();
    }

    public static ApplicationDescriptor currentApplicationDescriptor() {
        return current;
    }

    public String getVersion() {
        return "1.0";
    }

    public String getName() {
        return "codloader app";
    }

    public String getLocalizedName() {
        return getName();
    }

    public String getModuleName() {
        return "codloader";
    }

    public int getModuleHandle() {
        return CodeModuleManager.getModuleHandle(getModuleName());
    }

    public int getFlags() { return 0; }

    public String[] getArgs() { return args.clone(); }

    public int getIndex() { return 0; }

    public int getPowerOnBehavior() { return powerOnBehavior; }

    public void setPowerOnBehavior(int behavior) { powerOnBehavior = behavior; }
}
