package org.firstinspires.ftc.teamcode.opmodes.auto;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;

public class Route {

    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(133.0389, 30.9938, 180);
    private final Pose path1 = poseFactory.of(85.6757, 13.9889, 90);

    public com.pedropathing.paths.Path path1() {
        return Paths.line(start, path1).linear(start, path1);
    }
}
