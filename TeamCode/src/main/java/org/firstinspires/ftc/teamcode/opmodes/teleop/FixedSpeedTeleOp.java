package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.config.ShooterConfig;
import org.firstinspires.ftc.teamcode.pedroPathing.PedroMecanumDrive;
import org.firstinspires.ftc.teamcode.subsystems.IntakeTransfer;
import org.firstinspires.ftc.teamcode.subsystems.ShooterMath;

// Field-centric manual match controls for either alliance. No auto-aim, nectar, or hood.
@TeleOp(name = "Fixed Speed TeleOp", group = "Silly Servos")
public final class FixedSpeedTeleOp extends OpMode {
    private static final double SPIN_UP_SECONDS = 1.5;
    private static final double GATE_OPEN_SECONDS = 1.0;
    private static final double GATE_CLOSE_DELAY_SECONDS = 5.0;
    private final ElapsedTime clock = new ElapsedTime();
    private PedroMecanumDrive drive;
    private IntakeTransfer intakeTransfer;
    private DcMotorEx flywheel;
    private Servo gate;
    private ShooterConfig settings;
    private double fixedRpm;
    private boolean gateOpen, wasSpinning;
    private double spinStartedAt = Double.NaN;
    private double gateOpenedAt = Double.NaN;
    private double flywheelStoppedAt = Double.NaN;

    @Override
    public void init() {
        settings = ShooterConfig.POLLEN.copy();
        // Full configured wheel speed, held constant for this run.
        fixedRpm = settings.maxWheelRpm;
        if (!Double.isFinite(fixedRpm) || fixedRpm <= 0
                || !Double.isFinite(settings.wheelToMotorRatio) || settings.wheelToMotorRatio <= 0
                || !Double.isFinite(settings.ticksPerMotorRevolution) || settings.ticksPerMotorRevolution <= 0) {
            throw new IllegalArgumentException("Set positive finite pollen RPM, gearing, and encoder resolution.");
        }
        if (!validPosition(settings.gateClosedPosition) || !validPosition(settings.gateOpenPosition)) {
            throw new IllegalArgumentException("Pollen gate positions must be between 0 and 1.");
        }
        // This OpMode owns the gate so its delayed close does not change other shooter modes.
        flywheel = hardwareMap.get(DcMotorEx.class, settings.flywheelName);
        flywheel.setPower(0);
        flywheel.setDirection(settings.motorDirection);
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        flywheel.setVelocity(0);
        gate = hardwareMap.get(Servo.class, settings.gateName);
        setGateOpen(false);
        intakeTransfer = new IntakeTransfer(hardwareMap);
        drive = new PedroMecanumDrive(hardwareMap);
        showControls();
    }

    @Override
    public void init_loop() {
        showControls();
    }

    @Override
    public void start() {
        // The robot's heading at Play defines field-forward on either alliance.
        drive.setStartingPose(Pose.zero());
        drive.startTeleOpDrive();
        clock.reset();
        wasSpinning = false;
        spinStartedAt = Double.NaN;
        flywheelStoppedAt = Double.NaN;
        setGateOpen(false);
    }

    @Override
    public void loop() {
        drive.update();
        drive.setDrivePowers(
                Range.clip(-gamepad1.left_stick_y, -RobotConstants.MAX_DRIVE_POWER, RobotConstants.MAX_DRIVE_POWER),
                Range.clip(-gamepad1.left_stick_x, -RobotConstants.MAX_DRIVE_POWER, RobotConstants.MAX_DRIVE_POWER),
                Range.clip(-gamepad1.right_stick_x, -RobotConstants.MAX_TURN_POWER, RobotConstants.MAX_TURN_POWER),
                true);

        // X overrides spin and forward feeding. RT combines spin and feed; RB + LB also shoots.
        boolean reverse = gamepad2.x;
        boolean shoot = gamepad2.right_trigger > 0.1 && !reverse;
        boolean spin = (gamepad2.right_bumper || shoot) && !reverse;
        boolean feed = (gamepad2.left_bumper || shoot) && !reverse;
        flywheel.setVelocity(ShooterMath.motorTicksPerSecond(spin ? fixedRpm : 0, settings));
        if (!spin) flywheel.setPower(0);
        boolean runIntake = updateShooting(spin, feed, reverse);
        intakeTransfer.setPower(reverse ? -1 : runIntake ? 1 : 0);

        telemetry.addData("Commanded / measured RPM", "%.0f / %.0f", spin ? fixedRpm : 0,
                ShooterMath.wheelRpm(flywheel.getVelocity(), settings));
        telemetry.addData("Pollen gate", gateOpen ? "Open" : "Closed");
        if (gateOpen && !Double.isNaN(flywheelStoppedAt)) {
            telemetry.addData("Gate closes in (s)", "%.1f",
                    Math.max(0, GATE_CLOSE_DELAY_SECONDS - (clock.seconds() - flywheelStoppedAt)));
        }
        telemetry.addData("Intake / transfer", reverse ? "Reverse" : runIntake ? "Forward" : "Stopped");
        if (spin && feed && !runIntake) {
            telemetry.addData("Shooting", gateOpen ? "Opening gate" : "Spinning up");
        }
        showControls();
    }

    // Advance using elapsed time so driving and button handling remain responsive.
    private boolean updateShooting(boolean spin, boolean feed, boolean reverse) {
        double now = clock.seconds();
        if (spin) {
            if (!wasSpinning) {
                spinStartedAt = now;
                // A fresh spin command must restart safely even during delayed gate closing.
                setGateOpen(false);
            }
            flywheelStoppedAt = Double.NaN;
            if (feed && now - spinStartedAt >= SPIN_UP_SECONDS) setGateOpen(true);
        } else {
            spinStartedAt = Double.NaN;
            if (gateOpen) {
                // Start once at the ON -> OFF command transition, not on every stopped loop.
                // X also turns spin off, so reverse shares this delay without restarting it.
                // This is command-off time; the flywheel may coast afterward.
                if (wasSpinning) flywheelStoppedAt = now;
                if (!Double.isNaN(flywheelStoppedAt)
                        && now - flywheelStoppedAt >= GATE_CLOSE_DELAY_SECONDS) {
                    setGateOpen(false);
                    flywheelStoppedAt = Double.NaN;
                }
            }
        }
        wasSpinning = spin;
        // LB alone intakes immediately; combined spin/feed waits for both stages.
        return !reverse && feed && (!spin
                || (gateOpen && now - gateOpenedAt >= GATE_OPEN_SECONDS));
    }

    private void setGateOpen(boolean open) {
        if (open && !gateOpen) gateOpenedAt = clock.seconds();
        if (!open) gateOpenedAt = Double.NaN;
        gateOpen = open;
        gate.setPosition(open ? settings.gateOpenPosition : settings.gateClosedPosition);
    }

    private static boolean validPosition(double position) {
        return Double.isFinite(position) && position >= 0 && position <= 1;
    }

    private void showControls() {
        telemetry.addData("Fixed wheel RPM", "%.0f", fixedRpm);
        telemetry.addLine("Field-centric / manual aim / either alliance; face field-forward before Play.");
        telemetry.addLine("G1 left stick: drive/strafe | right stick: turn");
        telemetry.addLine("G2 LB: intake | RB: spin | RB + LB or RT: shoot | X: reverse + stop flywheel");
        telemetry.addData("Gate closing", "%.1f s after spin stops, including X. Stop closes it immediately.",
                GATE_CLOSE_DELAY_SECONDS);
        telemetry.addData("Shooting sequence", "Spin up %.1f s -> open gate and wait %.1f s -> run intake.",
                SPIN_UP_SECONDS, GATE_OPEN_SECONDS);
        telemetry.update();
    }

    @Override
    public void stop() {
        if (intakeTransfer != null) intakeTransfer.stop();
        if (flywheel != null) {
            flywheel.setVelocity(0);
            flywheel.setPower(0);
        }
        if (gate != null) setGateOpen(false);
        wasSpinning = false;
        spinStartedAt = Double.NaN;
        flywheelStoppedAt = Double.NaN;
        if (drive != null) drive.stop();
    }
}
