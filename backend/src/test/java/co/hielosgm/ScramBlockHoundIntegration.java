package co.hielosgm;

import reactor.blockhound.BlockHound;
import reactor.blockhound.integration.BlockHoundIntegration;

/**
 * NFR-DATA-002: the only blocking call that BlockHound allows in the tests.
 *
 * <p>When r2dbc-postgresql opens a new pooled connection, it logs in with SCRAM-SHA-256 on a Netty
 * event loop thread. {@code ScramFunctions.nonce} draws the random client nonce from
 * {@link java.security.SecureRandom}; on Linux its {@code NativePRNG} reads a few bytes from
 * {@code /dev/urandom} with {@code FileInputStream.readBytes}, which BlockHound reports.
 * Reading {@code /dev/urandom} never waits for entropy, so it is not a real blocking call, and it
 * happens once per new connection. On Windows the random source does not read a file, so the
 * call is only reported on Linux, as in GitHub Actions.
 *
 * <p>Only that method is allowed: the same read anywhere else is still rejected. Registered in
 * {@code META-INF/services/reactor.blockhound.integration.BlockHoundIntegration}, which BlockHound
 * loads when {@code blockhound-junit-platform} installs it.
 */
public class ScramBlockHoundIntegration implements BlockHoundIntegration {

    @Override
    public void applyTo(BlockHound.Builder builder) {
        builder.allowBlockingCallsInside("com.ongres.scram.common.ScramFunctions", "nonce");
    }
}
