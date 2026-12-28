package fr.xyness.SimpleClaimSystem.API;

/**
 * Thrown by the synchronous claim lookups of {@link SCS_API} for a chunk that is claimed but
 * whose claim cannot be read right now: the chunk index is still loading, or the database is
 * down or too slow. SimpleClaimSystem never answers "unclaimed" in that case, so that a
 * protection built on the API does not fail open. Treat the chunk as protected.
 *
 * <p>It is an {@link IllegalStateException}: catching {@code IllegalStateException} also works
 * with plugin versions that throw their own subclass of it. The asynchronous lookups complete
 * exceptionally instead of throwing.</p>
 */
public class ClaimUnavailableException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message What could not be read.
     * @param cause The underlying error, or null.
     */
    public ClaimUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
