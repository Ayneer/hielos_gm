package co.hielosgm.model.shared.enums;

import java.util.UUID;

/**
 * FR-ACC-009: the actors of the actions that the application does on its own, when no user is
 * authenticated, such as the provisioning of the initial administrator.
 */
public enum SystemActor {

    /** The application itself. Its id is the nil UUID, which no user ever gets, because PostgreSQL
     * generates random ids (version 4). */
    APPLICATION(new UUID(0L, 0L));

    private final UUID id;

    SystemActor(UUID id) {
        this.id = id;
    }

    /**
     * Returns the id that the audit log records as the actor.
     */
    public UUID id() {
        return id;
    }
}
