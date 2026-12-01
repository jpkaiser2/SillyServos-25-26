package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.config.HardwareNames;
import org.firstinspires.ftc.teamcode.config.RobotConstants;

// One motor drives the intake and both pollen/nectar transfers together.
public final class IntakeTransfer {
    private final DcMotor intake;

    public IntakeTransfer(HardwareMap hardwareMap) {
        intake = hardwareMap.get(DcMotor.class, HardwareNames.INTAKE_MOTOR);

        intake.setDirection(RobotConstants.INTAKE_DIRECTION);
        intake.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        intake.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        stop();
    }

    // Positive runs intake/feed, negative reverses both, and zero stops everything.
    public void setPower(double power) {
        power = Range.clip(power, -1, 1);
        intake.setPower(power * RobotConstants.INTAKE_POWER);
    }

    public void stop() {
        setPower(0);
    }
}
