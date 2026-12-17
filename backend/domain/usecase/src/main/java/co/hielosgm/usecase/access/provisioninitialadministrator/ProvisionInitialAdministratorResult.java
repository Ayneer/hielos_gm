package co.hielosgm.usecase.access.provisioninitialadministrator;

import java.util.UUID;

/**
 * FR-ACC-009: what the provisioning did.
 *
 * @param provisioned {@code true} if this run created the administrator; {@code false} if the
 *     installation already had one
 * @param userId the id of the created administrator; {@code null} when nothing was created
 */
public record ProvisionInitialAdministratorResult(boolean provisioned, UUID userId) {

    /**
     * The administrator was created now.
     */
    public static ProvisionInitialAdministratorResult provisioned(UUID userId) {
        return new ProvisionInitialAdministratorResult(true, userId);
    }

    /**
     * The installation already had an administrator; nothing changed.
     */
    public static ProvisionInitialAdministratorResult alreadyProvisioned() {
        return new ProvisionInitialAdministratorResult(false, null);
    }
}
