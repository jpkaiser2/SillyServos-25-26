package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.behaviors.BlockedBehavior;
import com.pedropathing.ivy.behaviors.ConflictBehavior;
import com.pedropathing.ivy.behaviors.EndCondition;
import com.pedropathing.ivy.behaviors.InterruptedBehavior;
import com.qualcomm.robotcore.hardware.Gamepad;

import java.util.Collections;
import java.util.Set;

public class TeleOpMove implements Command {

  private Follower follower;
  private Gamepad gamepad;

  public TeleOpMove(Follower follower, Gamepad gamepad) {
    this.follower = follower;
    this.gamepad = gamepad;
  }

  @Override
  public void start() {

  }

  @Override
  public void execute() {
    follower.manual(
            -gamepad.left_stick_y,
            gamepad.left_stick_x,
            gamepad.right_stick_x
    );
    follower.update();
  }

  @Override
  public void end(EndCondition endCondition) {

  }

  @Override
  public boolean done() {
    return false; // cuz were never done
  }

  @Override
  public Set<Object> requirements() {
    return Set.of(follower);
  }

  @Override
  public int priority() {
    return 0;
  }

  @Override
  public InterruptedBehavior interruptedBehavior() {
    return InterruptedBehavior.END;
  }

  @Override
  public ConflictBehavior conflictBehavior() {
    return ConflictBehavior.CANCEL;
  }

  @Override
  public BlockedBehavior blockedBehavior() {
    return BlockedBehavior.CANCEL;
  }
}