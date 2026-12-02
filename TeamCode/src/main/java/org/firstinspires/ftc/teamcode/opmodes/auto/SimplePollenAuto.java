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

// Ivy sequence: field-coordinate path -> 3-second spin-up -> open gate -> 10-second feed.
@Autonomous(name = "Simple Pollen Auto", group = "Silly Servos")
public final class SimplePollenAuto extends LinearOpMode {
    // REQUIRED: replace NaN with measured robot positions in Pedro field inches.
    // The destination is the ROBOT's shooting position in front of the hive, not the hive itself.
    // START POSITION: where the robot's odometry reference point is when you press Play.
    private static final double START_X_INCHES = Double.NaN;
    private static final double START_Y_INCHES = Double.NaN;

    // CHANGE THE SHOOTING POSITION HERE: edit these two values to move the destination.
    // Use the robot's odometry reference point at the desired shooting spot, not its bumper
    // or the hive's position. These are absolute FIELD coordinates in inches, not distances
    // to drive from the start: +X is right and +Y is up in the Pedro field diagram.
    // Example syntax only: replace Double.NaN with a measured number such as 48.0.
    // Pedro drives straight from START_X/Y to SHOOT_X/Y, then holds there while shooting.
    private static final double SHOOT_X_INCHES = Double.NaN;
    private static final double SHOOT_Y_INCHES = Double.NaN;

    // One heading for the whole route and shot. Set to the robot's actual starting heading.
    // Pedro: 0 degrees faces +X; 90 faces +Y. This is not a request to turn toward the hive.
    // Start with the shooter facing the hive; changing SHOOT_X/Y does not change this heading.
    // After editing these settings, rebuild and deploy the app to update the robot.
    private static final double HEADING_DEGREES = Double.NaN;

    private static final double SPIN_UP_SECONDS = 3.0;
    private static final double GATE_OPEN_SECONDS = 0.25;
    private static final double FEED_SECONDS = 10.0;
    private static final double PATH_SPEED_INCHES_PER_SECOND = 24.0;
    private static final double DRIVE_TIMEOUT_SECONDS = 12.0;
    private static final double POSITION_TOLERANCE_INCHES = 1.0;
    private static final double HEADING_TOLERANCE_RADIANS = Math.toRadians(3);

    private Follower follower;
    private Turret pollen;
    private IntakeTransfer intakeTransfer;
    private Pose shootingPose;
    private Command routine;
    private final ElapsedTime runTimer = new ElapsedTime();
    private final ElapsedTime phaseTimer = new ElapsedTime();
    private String phase = "Waiting for Play";
    private boolean shootingStarted;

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

            Pose start = new Pose(START_X_INCHES, START_Y_INCHES, Math.toRadians(HEADING_DEGREES));
            shootingPose = new Pose(SHOOT_X_INCHES, SHOOT_Y_INCHES, start.heading());
            follower = Constants.create(hardwareMap);
            follower.setPose(start);
            telemetry.addData("Start XY / heading", "%.1f, %.1f / %.1f deg",
                    START_X_INCHES, START_Y_INCHES, HEADING_DEGREES);
            telemetry.addData("Shooting XY / same heading", "%.1f, %.1f / %.1f deg",
                    SHOOT_X_INCHES, SHOOT_Y_INCHES, HEADING_DEGREES);
            telemetry.addData("Pollen RPM", "%.0f", wheelRpm);
            telemetry.addLine("Drive -> spin up 3 seconds -> open gate -> feed 10 seconds -> stop.");
            telemetry.addLine("Place robot at configured start; check the straight route is clear.");
            telemetry.update();
            waitForStart();
            if (isStopRequested()) return;

            // Establish the field pose at Play, even if the robot was repositioned during INIT.
            follower.setPose(start);
            follower.update();
            routine = buildRoutine(start, wheelRpm);
            shootingStarted = false;
            runTimer.reset();
            setPhase("Driving to shooting position");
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

    private Command buildRoutine(Pose start, double wheelRpm) {
        // Skip path construction when already at the destination; hold still settles the robot.
        Command driveToHive = Command.NOOP;
        if (Math.hypot(shootingPose.x() - start.x(), shootingPose.y() - start.y()) >= 1e-6) {
            // Identical endpoint headings preserve the starting heading throughout the route.
            driveToHive = follow(follower, line(start, shootingPose).linear(start, shootingPose)
                    .with(Constants.foresightConfig.maxVelocityConstraint.at(PATH_SPEED_INCHES_PER_SECOND)))
                    .until(this::atShootingPose);
        }
        return sequential(
                driveToHive,
                hold(follower, shootingPose),
                waitUntil(this::atShootingPose),
                instant(() -> {
                    shootingStarted = true;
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
                    stopOutputs();
                    setPhase("Finished 10-second feed; all outputs stopped");
                })
        );
    }

    private boolean atShootingPose() {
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
        // A timeout cancels the whole sequence; it must never advance into shooting.
        if (!shootingStarted && runTimer.seconds() >= DRIVE_TIMEOUT_SECONDS) {
            return "could not reach shooting position within 12 seconds";
        }
        if (shootingStarted && (positionError(pose) > 2 * POSITION_TOLERANCE_INCHES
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
        for (double value : new double[]{START_X_INCHES, START_Y_INCHES, SHOOT_X_INCHES,
                SHOOT_Y_INCHES, HEADING_DEGREES}) {
            if (!Double.isFinite(value)) return "Fill in start XY, shooting XY, and shared heading at the top of SimplePollenAuto.java.";
        }
        if (Constants.foresightConfig == null) return "Configure Pedro Foresight before following a path.";
        for (double value : new double[]{settings.maxWheelRpm, settings.wheelToMotorRatio,
                settings.ticksPerMotorRevolution}) {
            if (!Double.isFinite(value) || value <= 0) return "Check pollen maximum RPM, gearing, and encoder resolution.";
        }
        return null;
    }

    private double positionError(Pose pose) {
        return Math.hypot(pose.x() - shootingPose.x(), pose.y() - shootingPose.y());
    }

    private double headingError(Pose pose) {
        return Math.abs(ShooterMath.wrapToPi(pose.heading() - shootingPose.heading()));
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
