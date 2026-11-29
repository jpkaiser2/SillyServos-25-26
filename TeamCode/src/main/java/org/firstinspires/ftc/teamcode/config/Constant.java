package org.firstinspires.ftc.teamcode.config;


//Tunable constants shared across subsystems and opmodes.

public final class Constant {
  private Constant() {
  }
    public static final double MAX_DRIVE_POWER = 1.0;
    public static final double MAX_TURN_POWER = 1.0;

    public static final boolean FIELD_CENTRIC_TELEOP = true;

    public static final double AUTO_FORWARD_POWER = 0.35;
    public static final double AUTO_FORWARD_SECONDS = 1.5;

    public static final double TICKS_PER_REVOLUTION_FLYWHEEL = 6000 * 28; // 6000 = rpm, 28 = ticks per rev at base
    public static final double GRAVITY = 9.80665; // m/s^2

    public static final double HOOD_DEGREES_PER_SERVO_REVOLUTION = 30; // this is a guess, you need to fix this

    public static final double POLLEN_VEL = 1;
    public static final double NECTAR_VEL = 1;
}