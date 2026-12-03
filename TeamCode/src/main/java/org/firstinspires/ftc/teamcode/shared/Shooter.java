package org.firstinspires.ftc.teamcode.shared;

import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.behaviors.*;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.teamcode.config.Constant;
import org.firstinspires.ftc.teamcode.utils;

import java.util.Collections;
import java.util.Set;

public class Shooter {
  private Servo hood;
  private Servo blocker;

  private DcMotorEx flywheel;
  private Follower local;

  private Pose3D target;
  private boolean pose_abs;
  private double lauch_vel;

  private Controller flywheelController;
  private double ticks_per_revolution;
  

  public Shooter(Follower local, Servo hood, Servo blocker, DcMotorEx flywheel, double ticks_per_revolution) {
    this.hood = hood;

    this.flywheel = flywheel;
    flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
    flywheel.setVelocityPIDFCoefficients(2, 0.02, 0, 0.25); // todo: needs to be tuned, this is just a guess, a vibe

    this.local = local;
    this.blocker = blocker;
    this.ticks_per_revolution = ticks_per_revolution;
 }

  public void setFlywheelTargetRpm(double rpm, double launch_velocity) {
    this.lauch_vel = launch_velocity;
    flywheel.setVelocity(rpm*this.ticks_per_revolution);
  }

  public void setTarget(Pose3D target) {
    this.target = target;
    this.pose_abs = true;
  }

  public void setTarget(Pose3D target, boolean absolute) {
    this.target = target;
    this.pose_abs = absolute;
  }

  public double getHoodAngle(double distance, double height, double velocity, boolean artillery) {
    double sqrt_factor = Math.pow(velocity, 4) - Constant.GRAVITY*( Constant.GRAVITY * Math.pow(distance, 2)  -  2*height * Math.pow(velocity, 2) );

    if (sqrt_factor < 0) {
      return Double.NaN;
    }

    double artillery_multi = artillery ? 1 : -1;

    double tangent = (Math.pow(velocity, 2)  +  artillery_multi * Math.sqrt(sqrt_factor)) / (Constant.GRAVITY * distance);
    
    double radians = Math.atan(tangent);
    double degrees = radians * 180 / Math.PI;

    return degrees; 
  }

  public double getTargetHoodAngle(boolean artillery) {
    Pose2D current_pose = this.pose_abs ? (new Pose2D(DistanceUnit.METER, 0, 0, AngleUnit.DEGREES, 0)) : (utils.toFTCPose(this.local.pose()));
    Pose2D target_plane_pose = new Pose2D(this.target.getPosition().unit, this.target.getPosition().x, this.target.getPosition().y, AngleUnit.DEGREES, this.target.getOrientation().getYaw(AngleUnit.DEGREES));
    double dist = utils.distance(current_pose, target_plane_pose, DistanceUnit.METER);
    double height = this.target.getPosition().toUnit(DistanceUnit.METER).z;

    return getHoodAngle(dist, height, lauch_vel, artillery);
  }

  // command for setting / maintaining hood angle
  public class AngleHood implements Command {
    private boolean angle_at_target;
    private double target_pos;
    public boolean immortal;
    public AngleHood(boolean at_target) {
      this.angle_at_target = at_target;
    }

    public void setAngle(double degrees) {
      double pos = (degrees - Constant.HOOD_BASE_ANGLE) / Constant.HOOD_DEGREES_PER_SERVO_REVOLUTION;
      target_pos = Math.min(Math.max(pos, 0), 1);
    }

    @Override
    public void start() {

    }

    @Override
    public boolean done() {
      return Math.abs(hood.getPosition() - target_pos) <= 0.05 && !(immortal);
    }

    @Override
    public void execute() {
      if (angle_at_target) {
        double target_angle = getTargetHoodAngle(true);
        setAngle(target_angle);
      }
      hood.setPosition(target_pos);
    }

    @Override
    public void end(EndCondition endCondition) {

    }

    @Override
    public Set<Object> requirements() {
      return Set.of(flywheel, hood, blocker);
    }

    @Override
    public int priority() {
      return 0;
    }

    @Override
    public InterruptedBehavior interruptedBehavior() {
      return InterruptedBehavior.SUSPEND;
    }

    @Override
    public ConflictBehavior conflictBehavior() {
      return ConflictBehavior.CANCEL;
    }

    @Override
    public BlockedBehavior blockedBehavior() {
      return BlockedBehavior.CANCEL;
    }
  }

  // command to shoot / unblock launchers
  public class Shoot implements Command {

    public Shoot() {

    }

    @Override
    public void start() {

    }

    @Override
    public void execute() {
      blocker.setPosition(1.0);
    }

    @Override
    public boolean done() {
      return false;
    }

    @Override
    public void end(EndCondition endCondition) {
      blocker.setPosition(0.0);
    }

    @Override
    public Set<Object> requirements() {
      return Set.of(blocker);
    }

    @Override
    public int priority() {
      return 0;
    }

    @Override
    public InterruptedBehavior interruptedBehavior() {
      return InterruptedBehavior.SUSPEND;
    }

    @Override
    public ConflictBehavior conflictBehavior() {
      return ConflictBehavior.CANCEL;
    }

    @Override
    public BlockedBehavior blockedBehavior() {
      return BlockedBehavior.CANCEL;
    }
  }
}