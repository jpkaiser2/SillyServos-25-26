package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.pedropathing.follower.Follower;

import com.pedropathing.ivy.Scheduler;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.config.Constant;
import org.firstinspires.ftc.teamcode.config.HardwareNames;
import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.shared.Shooter;

import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.follower.ManualDrive;

@TeleOp(name = "Normal TeleOp", group = "TeleOp")
public class TemplateTeleOp extends OpMode {
    private Follower follower;

    private Shooter pollen_shooter;
    private Shooter necter_shooter;

    private Shooter.AngleHood pollen_angle;
    private Shooter.AngleHood nectar_angle;

    private DcMotor intake_motor;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);

        pollen_shooter = new Shooter(
                follower,
                hardwareMap.get(Servo.class, HardwareNames.HOOD_S),
                hardwareMap.get(Servo.class, HardwareNames.BLOCKER_S),
                hardwareMap.get(DcMotorEx.class,HardwareNames.FLYWHEEL_S),
                Constant.TICKS_PER_REVOLUTION_FLYWHEEL
        );
        necter_shooter = new Shooter(
                follower,
                hardwareMap.get(Servo.class, HardwareNames.HOOD_L),
                hardwareMap.get(Servo.class, HardwareNames.BLOCKER_L),
                hardwareMap.get(DcMotorEx.class,HardwareNames.FLYWHEEL_L),
                Constant.TICKS_PER_REVOLUTION_FLYWHEEL
        );

        intake_motor = hardwareMap.get(DcMotor.class, HardwareNames.TRANSFER);

        pollen_angle = pollen_shooter.new AngleHood(false);
        nectar_angle = necter_shooter.new AngleHood(false);
        pollen_angle.immortal = true;
        nectar_angle.immortal = true;

        Scheduler.schedule(pollen_angle, nectar_angle);

    }

    @Override
    public void start() {
        pollen_shooter.setFlywheelTargetRpm(1600, Constant.POLLEN_VEL);
        necter_shooter.setFlywheelTargetRpm(1600, Constant.NECTAR_VEL);
    }

    @Override
    public void loop() {
        
        if (Constant.FIELD_CENTRIC_TELEOP) {
            DrivePowers powers = ManualDrive.fieldCentric(
                -gamepad1.left_stick_y,
                gamepad1.left_stick_x,
                gamepad1.right_stick_x,
                follower.pose().heading()
            );

            follower.manual(powers);
        } else {
            follower.manual(
                -gamepad1.left_stick_y * Constant.TELEOP_MAX_DRIVE_POWER,
                gamepad1.left_stick_x * Constant.TELEOP_MAX_DRIVE_POWER,
                gamepad1.right_stick_x * Constant.TELEOP_MAX_TURN_POWER
            );
        }        
        follower.update();

        // code for flywheel management

        if (gamepad2.left_bumper || gamepad1.left_bumper) {
            pollen_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL, Constant.POLLEN_VEL);
        } else {
            pollen_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL, 0);
        }
        if (gamepad2.right_bumper || gamepad1.left_bumper) {
            necter_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL, Constant.NECTAR_VEL);
        } else {
            necter_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL, 0);
        }

        //handle hood positions
        pollen_angle.setAngle(gamepad2.left_trigger * Constant.HOOD_DEGREES_PER_SERVO_REVOLUTION);
        nectar_angle.setAngle(gamepad2.right_trigger * Constant.HOOD_DEGREES_PER_SERVO_REVOLUTION);
        if (gamepad1.left_trigger > 0.1) {
            intake_motor.setPower(gamepad1.left_trigger * Constant.INTAKE_POWER);
        } else if (gamepad1.a || gamepad2.a) {
            intake_motor.setPower(1.0);
        } else {
            intake_motor.setPower(0.0);
        }

        Scheduler.execute();
    }
}
