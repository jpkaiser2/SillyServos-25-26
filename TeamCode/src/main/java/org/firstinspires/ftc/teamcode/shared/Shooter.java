package org.firstinspires.ftc.teamcode.shared;

import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.behaviors.*;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.Constant;

public class Shooter {
  private Servo hood;
  private DcMotorEx flywheel;

  public Shooter(Servo hood, DcMotorEx flywheel) {
    this.hood = hood;
    this.flywheel = flywheel;
 }

  public void setFlywheelTargetRpm(double rpm, double ticks_per_rev) {
    flywheel.setVelocity(rpm*ticks_per_rev);
  }

  public double hood_angle(double distance, double height, double velocity, boolean artillery) {
    double sqrt_factor = Math.pow(velocity, 4) - Constant.GRAVITY*( Constant.GRAVITY * Math.pow(distance, 2)  -  2*height * Math.pow(velocity, 2) );

    if (sqrt_factor < 0) {
      return Double.NaN;
    }

    double artillery_multi = artillery ? 1 : -1;

    double tangent = (Math.pow(velocity, 2)  +  artillery_multi * Math.sqrt(sqrt_factor)) / (Constant.GRAVITY * distance);

    return Math.atan(tangent);
  }

  public abstract class Shoot implements Command {
    public Shoot() {

    }

    @Override
    public void start() {
    }

    @Override
    public void execute() {
      double gear_teeth = 25;
      double hood_teeth = 150;
      double hood_angle_limit = 30;

      double angle = hood_angle()

      hood.setPosition(hood_angle());

    }

    @Override
    public boolean done() {
      return false; // should be a bool to indicate if the robot has shot at the target for this time
    }

    @Override
    public void end(EndCondition endCondition) {
      // ending code
    }
  }
}