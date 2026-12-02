package org.firstinspires.ftc.teamcode.config;


//Tunable constants shared across subsystems and opmodes.

public final class Constant {
  private Constant() {
  }
    public static final double TELEOP_MAX_DRIVE_POWER = 1.0;
    public static final double TELEOP_MAX_TURN_POWER = 1.0;
    public static final double INTAKE_POWER = 1;

    public static final boolean FIELD_CENTRIC_TELEOP = false; // not done
    public static final double TICKS_PER_REVOLUTION_FLYWHEEL = 28; // once again, a guess at best, but it will be a multiple
    public static final double GRAVITY = 9.80665; // m/s^2

    public static final double HOOD_DEGREES_PER_SERVO_REVOLUTION = 30; // this is a guess, you need to fix this
    public static final double HOOD_BASE_ANGLE = 40.767;
    public static final double POLLEN_VEL = 1; // need calabrate
    public static final double NECTAR_VEL = 1; // need calabrate

    public static final boolean FIELD_CENTRIC_TELEOP = false;
}