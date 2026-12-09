package com.rndmodgames.futtoboru.match.ecs;

/**
 * E-21k: watches {@link MatchWorld#draw(FrameContext)} pass by pass (the viewer's frame profile). Never changes the
 * simulation or what is drawn; with none set the world pays one null check per pass.
 */
public interface DrawObserver {

    /** Just before {@code pass} draws. */
    void beforePass(DrawPass pass);

    /** Just after {@code pass} drew. */
    void afterPass(DrawPass pass);
}
