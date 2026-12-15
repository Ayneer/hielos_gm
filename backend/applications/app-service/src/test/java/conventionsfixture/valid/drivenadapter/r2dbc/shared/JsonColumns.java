package conventionsfixture.valid.drivenadapter.r2dbc.shared;

/**
 * Helper shared by the R2DBC adapters of every module: it is neither an adapter nor a row.
 */
public final class JsonColumns {

    private JsonColumns() {
    }

    public static String empty() {
        return "{}";
    }
}
