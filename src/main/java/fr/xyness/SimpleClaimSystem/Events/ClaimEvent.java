package fr.xyness.SimpleClaimSystem.Events;

import org.bukkit.event.Event;

import fr.xyness.SimpleClaimSystem.Types.Claim;

/**
 * Base class for all claim-related events.
 *
 * <p><b>Thread.</b> Claim events are synchronous events: on Paper they are delivered on the server
 * thread, on Folia on the global region thread, not on the thread of the region where the claim
 * is. A listener that reads or changes the world or an entity from one must schedule that work on
 * the right region itself (for example with the player's or the location's scheduler).
 *
 * <p><b>Cancelling.</b> When SimpleClaimSystem fires a cancellable claim event from another thread
 * (a database callback, a Bedrock form answer), it waits for the listeners at most 5 seconds; an
 * event still not handled by then counts as cancelled and the action is not done. Listeners must
 * answer quickly and never block on the database.
 */
public abstract class ClaimEvent extends Event {


    // ***************
    // *  Variables  *
    // ***************


    /** The claim involved in this event. */
    private final Claim claim;


    // ******************
    // *  Constructors  *
    // ******************


    /**
     * Main constructor.
     *
     * @param claim The claim involved.
     */
    public ClaimEvent(Claim claim) {
        super(false);
        this.claim = claim;
    }


    // *************
    // *  Methods  *
    // *************


    /**
     * Gets the claim involved in this event.
     *
     * @return The claim.
     */
    public Claim getClaim() {
        return claim;
    }
}
