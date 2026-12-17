package co.hielosgm.usecase.access.provisioninitialadministrator;

/**
 * FR-ACC-009: the data of the initial administrator, from the configuration of the installation.
 *
 * @param name the name of the administrator
 * @param email the address of the administrator, which receives the link to create the password
 * @param publicUrl the address where users open the application, for example
 *     {@code https://app.hielosgm.co}; the link is built on it
 */
public record ProvisionInitialAdministratorCommand(String name, String email, String publicUrl) {
}
