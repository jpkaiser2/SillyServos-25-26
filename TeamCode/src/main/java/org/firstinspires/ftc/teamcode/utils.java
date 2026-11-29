package org.firstinspires.ftc.teamcode;

import com.pedropathing.math.Pose;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.robotcore.external.navigation.Rotation;

public class utils {
  public static Pose2D toFTCPose(Pose pose) { // todo implement
    return new Pose2D(DistanceUnit.INCH, -pose.y()+72 ,pose.x()-72 , AngleUnit.RADIANS, pose.heading() + Math.PI / 2);
  }

  public static double distance(Pose2D pose1, Pose2D pose2, DistanceUnit unit) {
    double facX = Math.pow(pose1.getX(unit) - pose2.getX(unit), 2);
    double facY = Math.pow(pose1.getY(unit) - pose2.getY(unit), 2);
    return Math.sqrt(facX + facY);
  }

}
