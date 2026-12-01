package org.firstinspires.ftc.teamcode.wrappers;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.behaviors.*;

import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;

import java.util.Collections;
import java.util.Set;

public class Shooter {
    public Shooter() {

    }

    public Shoot shoot(Pose3D target) {
        return new Shoot(target);
    }

    public class Shoot implements Command {
        Pose3D target;
        public Shoot(Pose3D target) {
            this.target = target;
        }
        @Override
        public Set<Object> requirements() {
            return Collections.emptySet();
        }

        @Override
        public int priority() {
            return 0;
        }

        @Override
        public InterruptedBehavior interruptedBehavior() {
            return null;
        }

        @Override
        public ConflictBehavior conflictBehavior() {
            return null;
        }

        @Override
        public BlockedBehavior blockedBehavior() {
            return null;
        }

        @Override
        public void start() {

        }

        @Override
        public boolean done() {
            return false;
        }

        @Override
        public void execute() {

        }

        @Override
        public void end(EndCondition endCondition) {

        }
    };
}
