package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.pedropathing.follower.Follower;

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


    @Override
    public void init() {
        follower = Constants.create(hardwareMap);

        Shooter pollen_shooter = new Shooter(
                hardwareMap.get(Servo.class, HardwareNames.HOOD_S),
                hardwareMap.get(DcMotorEx.class,HardwareNames.FLYWHEEL_S)
        );
        Shooter necter_shooter = new Shooter(
                hardwareMap.get(Servo.class, HardwareNames.HOOD_L),
                hardwareMap.get(DcMotorEx.class,HardwareNames.FLYWHEEL_L)
        );
    }

    @Override
    public void loop() {
        follower.manual(
                -gamepad1.left_stick_y,
                gamepad1.left_stick_x,
                gamepad1.right_stick_x
        );
        follower.update();

        for (int i=0; i <= 1; i++) {
            Shooter shooter = i == 0 ? pollen_shooter : necter_shooter;
            boolean input = i == 0 ? gamepad2.
        }

        pollen_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL);
        necter_shooter.setFlywheelTargetRpm(1600, Constant.TICKS_PER_REVOLUTION_FLYWHEEL)


    }
}
