package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.pedropathing.follower.Follower;

import com.pedropathing.ivy.Scheduler;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.Constant;
import org.firstinspires.ftc.teamcode.config.HardwareNames;
import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.shared.Shooter;

@TeleOp(name = "Normal TeleOp", group = "TeleOp")
public class TemplateTeleOp extends OpMode {
    private Follower follower;

    private Shooter pollen_shooter;
    private Shooter necter_shooter;

    private Scheduler scheduler;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);

        Shooter pollen_shooter = new Shooter(
                follower,
                hardwareMap.get(Servo.class, HardwareNames.HOOD_S),
                hardwareMap.get(Servo.class, HardwareNames.BLOCKER_S),
                hardwareMap.get(DcMotorEx.class,HardwareNames.FLYWHEEL_S)
        );
        Shooter necter_shooter = new Shooter(
                follower,
                hardwareMap.get(Servo.class, HardwareNames.HOOD_L),
                hardwareMap.get(Servo.class, HardwareNames.BLOCKER_L),
                hardwareMap.get(DcMotorEx.class,HardwareNames.FLYWHEEL_L)
        );

        TeleOpMove teleopMovement = new TeleOpMove(follower, gamepad1);
        Scheduler.schedule(teleopMovement);

    }

    @Override
    public void start() {
        pollen_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL, Constant.POLLEN_VEL);
        necter_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL, Constant.NECTAR_VEL);
    }

    @Override
    public void loop() {
        Scheduler.execute();

        if (gamepad2.left_trigger_pressed) {
            pollen_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL, Constant.POLLEN_VEL);
        }






    }
}
