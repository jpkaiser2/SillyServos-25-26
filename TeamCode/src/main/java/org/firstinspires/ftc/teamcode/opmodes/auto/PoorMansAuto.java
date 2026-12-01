package org.firstinspires.ftc.teamcode.opmodes.auto;

import static com.pedropathing.ivy.commands.Commands.*;
import static com.pedropathing.ivy.groups.Groups.*;
import static com.pedropathing.ivy.pedro.PedroCommands.*;

import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.teamcode.config.HardwareNames;
import org.firstinspires.ftc.teamcode.pedroPathing.PedroMecanumDrive;
import org.firstinspires.ftc.teamcode.wrappers.Shooter;

import com.pedropathing.ivy.Scheduler;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.HardwareMap;


@Autonomous(name = "Poor Mans TeleOp", group = "Silly Servos")
public class PoorMansAuto extends OpMode {
    private Shooter pollen_shooter;
    private Shooter nectar_shooter;
    private Follower follower;
    private Route route = new Route();
    private DcMotor intake = hardwareMap.get(DcMotor.class, HardwareNames.INTAKE_MOTOR);


    @Override
    public void init() {
        Scheduler.reset();

        follower = new PedroMecanumDrive(hardwareMap).follower;
       pollen_shooter = new Shooter();
       nectar_shooter = new Shooter();

       Pose3D hive_location; // find pose

       Command teleop = sequential(
            follow(follower, route.path1()),
               pollen_shooter.shoot(hive_location)
       );

    }

    @Override
    public void loop() {

    }

}
