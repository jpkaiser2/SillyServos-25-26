package org.firstinspires.ftc.teamcode.config;

// Current setup: pollen only, fixed launcher, RPM control. Disabled code is retained in comments.

// Central place for all hardware map names used by the robot.

public final class HardwareNames {
    private HardwareNames() {
    }

    public static final String LEFT_FRONT_DRIVE = "leftFront";
    public static final String RIGHT_FRONT_DRIVE = "rightFront";
    public static final String LEFT_BACK_DRIVE = "leftBack";
    public static final String RIGHT_BACK_DRIVE = "rightBack";
    public static final String INTAKE_MOTOR = "intake"; // Shared intake and pollen/nectar transfers
    // public static final String FLYWHEEL_N = "flywheelNectar";
    public static final String FLYWHEEL_P = "flywheelPollen";
    // public static final String HOOD_N = "hoodNectar";
    // public static final String HOOD_P = "hoodPollen";
    // public static final String GATE_N = "gateNectar";
    public static final String GATE_P = "gatePollen";
    public static final String PINPOINT = "pinpoint"; // Odometry

}
