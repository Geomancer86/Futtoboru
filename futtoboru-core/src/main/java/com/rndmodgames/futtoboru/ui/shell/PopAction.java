package com.rndmodgames.futtoboru.ui.shell;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.actions.TemporalAction;
import com.badlogic.gdx.utils.Align;

// Ported from DarkBlade core/src/main/java/com/rndmodgames/darkblade/screens/tables/PopAction.java (U-20a)
/**
 * U-20a: a dialog or a panel opening: it grows from a little under its size and fades in, from its centre. Pooled
 * ({@code Actions.action}), so opening one allocates nothing; the group draws with a transform only while it grows.
 */
public final class PopAction extends TemporalAction {

    private boolean wasTransform;

    @Override
    protected void begin() {
        Actor actor = getTarget();
        actor.setOrigin(Align.center);
        if (actor instanceof Group) {
            wasTransform = ((Group) actor).isTransform();
            ((Group) actor).setTransform(true);
        }
        update(0f);
    }

    @Override
    protected void update(float percent) {
        float eased = Motion.eased(percent, 1f);
        Actor actor = getTarget();
        actor.setScale(Motion.popScale(eased));
        actor.getColor().a = eased;
    }

    @Override
    protected void end() {
        Actor actor = getTarget();
        actor.setScale(1f);
        actor.getColor().a = 1f;
        if (actor instanceof Group) {
            ((Group) actor).setTransform(wasTransform);
        }
    }

    @Override
    public void reset() {
        super.reset();
        wasTransform = false;
    }
}
