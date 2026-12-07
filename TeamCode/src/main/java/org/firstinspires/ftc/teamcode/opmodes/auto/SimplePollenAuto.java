package org.firstinspires.ftc.teamcode.opmodes.auto;

import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.config.ShooterConfig;
import org.firstinspires.ftc.teamcode.pedroPathing.Constants;
import org.firstinspires.ftc.teamcode.subsystems.IntakeTransfer;
import org.firstinspires.ftc.teamcode.subsystems.ShooterMath;
import org.firstinspires.ftc.teamcode.subsystems.Turret;

import static com.pedropathing.api.Paths.line;
import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.commands.Commands.waitUntil;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import static com.pedropathing.ivy.pedro.PedroCommands.hold;

// Ivy sequence: hold start -> spin up -> open gate -> feed -> stop shooter -> drive.
@Autonomous(name = "Simple Pollen Auto", group = "Silly Servos")
public final class SimplePollenAuto extends LinearOpMode {
    // START/SHOOTING POSITION: the robot's odometry reference point when you press Play.
    // Aim the robot at the hive here; it holds this pose throughout the shot.
    private static final double START_X_INCHES = 56.7;
    private static final double START_Y_INCHES = 9.0;

    // Destination AFTER shooting, using the robot's odometry reference point.
    // Absolute Pedro field inches: +X is right and +Y is up in the field diagram.
    // Pedro drives straight from START_X/Y to END_X/Y after the shooter stops.
    private static final double END_X_INCHES = 58.05;
    private static final double END_Y_INCHES = 25.69;

    // Hold START heading while shooting, then interpolate to END heading while driving.
    // Pedro: 0 degrees faces +X; 90 faces +Y.
    // After editing these settings, rebuild and deploy the app to update the robot.
    private static final double START_HEADING_DEGREES = 0.0;
    private static final double END_HEADING_DEGREES = 0.0;

    private static final double SPIN_UP_SECONDS = 1.5;
    private static final double GATE_OPEN_SECONDS = 1.0;
    private static final double FEED_SECONDS = 5.0;
    private static final double PATH_SPEED_INCHES_PER_SECOND = 24.0;
    private static final double DRIVE_TIMEOUT_SECONDS = 12.0;
    private static final double POSITION_TOLERANCE_INCHES = 1.0;
    private static final double HEADING_TOLERANCE_RADIANS = Math.toRadians(3);

    private Follower follower;
    private Turret pollen;
    private IntakeTransfer intakeTransfer;
    private Pose targetPose;
    private Command routine;
    private final ElapsedTime motionTimer = new ElapsedTime();
    private final ElapsedTime phaseTimer = new ElapsedTime();
    private String phase = "Waiting for Play";
    private boolean shootingActive;

    @Override
    public void runOpMode() {
        Scheduler.reset();
        ShooterConfig settings = ShooterConfig.POLLEN.copy();
        double wheelRpm = settings.maxWheelRpm; // Same full configured speed as Fixed Speed TeleOp.
        try {
            pollen = new Turret(hardwareMap, settings);
            intakeTransfer = new IntakeTransfer(hardwareMap);
            String problem = configurationProblem(settings);
            if (problem != null) {
                telemetry.addData("Cannot run Simple Pollen Auto", problem);
                telemetry.update();
                waitForStart();
                return;
            }

            Pose start = new Pose(START_X_INCHES, START_Y_INCHES, Math.toRadians(START_HEADING_DEGREES));
            Pose destination = new Pose(END_X_INCHES, END_Y_INCHES, Math.toRadians(END_HEADING_DEGREES));
            targetPose = start;
            follower = Constants.create(hardwareMap);
            follower.setPose(start);
            telemetry.addData("Start/shooting XY / heading", "%.1f, %.1f / %.1f deg",
                    START_X_INCHES, START_Y_INCHES, START_HEADING_DEGREES);
            telemetry.addData("Destination XY / heading", "%.1f, %.1f / %.1f deg",
                    END_X_INCHES, END_Y_INCHES, END_HEADING_DEGREES);
            telemetry.addData("Pollen RPM", "%.0f", wheelRpm);
            telemetry.addData("Sequence",
                    "Hold start -> spin up %.1f s -> open gate and wait %.1f s -> feed %.1f s -> stop shooter -> drive.",
                    SPIN_UP_SECONDS, GATE_OPEN_SECONDS, FEED_SECONDS);
            telemetry.addLine("Place robot at configured start; check the straight route is clear.");
            telemetry.update();
            waitForStart();
            if (isStopRequested()) return;

            // Establish the field pose at Play, even if the robot was repositioned during INIT.
            follower.setPose(start);
            follower.update();
            routine = buildRoutine(start, destination, wheelRpm);
            shootingActive = false;
            motionTimer.reset();
            setPhase("Holding starting position");
            Scheduler.schedule(routine);
            while (opModeIsActive() && Scheduler.isScheduled(routine)) {
                follower.update();
                String fault = runningProblem();
                if (fault != null) {
                    setPhase("Stopped: " + fault);
                    Scheduler.cancel(routine);
                    stopOutputs();
                    report();
                    return;
                }
                Scheduler.execute();
                report();
                idle();
            }
        } finally {
            // Cancel command callbacks before shutting down hardware, including on exceptions/Stop.
            try {
                if (routine != null) Scheduler.cancel(routine);
            } finally {
                Scheduler.reset();
                stopOutputs();
            }
        }
    }

    private Command buildRoutine(Pose start, Pose destination, double wheelRpm) {
        // Skip path construction when already at the destination; hold still settles the robot.
        Command driveAfterShooting = Command.NOOP;
        if (Math.hypot(destination.x() - start.x(), destination.y() - start.y()) >= 1e-6) {
            // Interpolate between the configured starting and final headings.
            driveAfterShooting = follow(follower, line(start, destination).linear(start, destination)
                    .with(Constants.foresightConfig.maxVelocityConstraint.at(PATH_SPEED_INCHES_PER_SECOND)))
                    .until(this::atTargetPose);
        }
        return sequential(
                hold(follower, start),
                waitUntil(this::atTargetPose),
                instant(() -> {
                    shootingActive = true;
                    setPhase("Spinning up; gate closed");
                    intakeTransfer.stop();
                    pollen.setGateOpen(false);
                    if (!pollen.tune(wheelRpm)) {
                        throw new IllegalStateException("Invalid flywheel velocity settings.");
                    }
                }),
                waitMs(SPIN_UP_SECONDS * 1000),
                instant(() -> {
                    setPhase("Opening gate; intake stopped");
                    pollen.setGateOpen(true);
                }),
                waitMs(GATE_OPEN_SECONDS * 1000),
                instant(() -> {
                    setPhase("Launching pollen");
                    intakeTransfer.setPower(1);
                }),
                waitMs(FEED_SECONDS * 1000),
                instant(() -> {
                    intakeTransfer.stop();
                    pollen.stop();
                    shootingActive = false;
                    targetPose = destination;
                    motionTimer.reset();
                    setPhase("Driving after shooting");
                }),
                driveAfterShooting,
                hold(follower, destination),
                waitUntil(this::atTargetPose),
                instant(() -> {
                    stopOutputs();
                    setPhase("Finished shooting and driving; all outputs stopped");
                })
        );
    }

    private boolean atTargetPose() {
        Pose pose = follower.pose();
        Velocity velocity = follower.velocity();
        return finitePose(pose) && Double.isFinite(velocity.linSpeed())
                && Double.isFinite(velocity.omega)
                && positionError(pose) <= POSITION_TOLERANCE_INCHES
                && headingError(pose) <= HEADING_TOLERANCE_RADIANS
                && velocity.linSpeed() <= 1.0 && Math.abs(velocity.omega) <= Math.toRadians(5);
    }

    private String runningProblem() {
        Pose pose = follower.pose();
        Velocity velocity = follower.velocity();
        if (!finitePose(pose) || !Double.isFinite(velocity.linSpeed())
                || !Double.isFinite(velocity.omega)) return "invalid odometry";
        // Time initial settling and the post-shot drive separately from the shooting delays.
        if (!shootingActive && motionTimer.seconds() >= DRIVE_TIMEOUT_SECONDS) {
            return "could not reach target pose within 12 seconds";
        }
        if (shootingActive && (positionError(pose) > 2 * POSITION_TOLERANCE_INCHES
                || headingError(pose) > 2 * HEADING_TOLERANCE_RADIANS)) {
            return "lost shooting position/heading";
        }
        return null;
    }

    private void setPhase(String phase) {
        this.phase = phase;
        phaseTimer.reset();
    }

    private String configurationProblem(ShooterConfig settings) {
        for (double value : new double[]{START_X_INCHES, START_Y_INCHES, END_X_INCHES,
                END_Y_INCHES, START_HEADING_DEGREES, END_HEADING_DEGREES}) {
            if (!Double.isFinite(value)) return "Fill in start XY/heading and destination XY/heading at the top of SimplePollenAuto.java.";
        }
        if (Constants.foresightConfig == null) return "Configure Pedro Foresight before following a path.";
        for (double value : new double[]{settings.maxWheelRpm, settings.wheelToMotorRatio,
                settings.ticksPerMotorRevolution}) {
            if (!Double.isFinite(value) || value <= 0) return "Check pollen maximum RPM, gearing, and encoder resolution.";
        }
        return null;
    }

    private double positionError(Pose pose) {
        return Math.hypot(pose.x() - targetPose.x(), pose.y() - targetPose.y());
    }

    private double headingError(Pose pose) {
        return Math.abs(ShooterMath.wrapToPi(pose.heading() - targetPose.heading()));
    }

    private static boolean finitePose(Pose pose) {
        return Double.isFinite(pose.x()) && Double.isFinite(pose.y()) && Double.isFinite(pose.heading());
    }

    private void report() {
        telemetry.addData("Simple Pollen Auto", phase);
        telemetry.addData("Phase seconds", "%.1f", phaseTimer.seconds());
        telemetry.addData("Pollen RPM commanded / measured", "%.0f / %.0f",
                pollen.getCommandedRpm(), pollen.getMeasuredRpm());
        telemetry.addData("Gate", pollen.isGateOpen() ? "Open" : "Closed");
        telemetry.update();
    }

    private void stopOutputs() {
        if (intakeTransfer != null) intakeTransfer.stop();
        if (pollen != null) pollen.stop();
        if (follower != null) {
            follower.stop();
            follower.drivetrain.stop();
        }
    }
}
