package co.hielosgm.conventions;

import com.tngtech.archunit.core.domain.JavaClass;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Position of a class in the packages of the scaffold (ADR-004), relative to a root package.
 *
 * <p>The packages are {@code <root>.model.<module>.<piece>}, with the pieces {@code entity},
 * {@code value}, {@code enums} and {@code exception}, {@code <root>.model.<module>.gateways.<piece>},
 * with the pieces {@code repository} and {@code service} (ADR-007), {@code <root>.usecase.<module>},
 * {@code <root>.drivenadapter.<technology>.<module>}, {@code <root>.entrypoint.<technology>.<module>}
 * and {@code <root>.config}. The layer is the first segment after the root, except that the gateways
 * of a module are the layer {@link #GATEWAYS}.
 *
 * @param className the fully qualified name of the class
 * @param inProject whether the class is under the root package or is the root package itself
 * @param layer the layer, {@code null} for a library or the root package
 * @param technology the technology of a driven adapter or an entry point, otherwise {@code null}
 * @param module the business module, {@code null} when the layer has none or the package is unknown
 * @param piece the kind of piece of the model or of its gateways, otherwise {@code null}
 * @param knownPackage whether the package is one of the packages above
 */
record ScaffoldLocation(String className, boolean inProject, String layer, String technology, String module,
        String piece, boolean knownPackage) {

    static final String MODEL = "model";
    static final String GATEWAYS = "gateways";
    static final String USE_CASE = "usecase";
    static final String DRIVEN_ADAPTER = "drivenadapter";
    static final String ENTRY_POINT = "entrypoint";
    static final String CONFIG = "config";
    static final String SHARED_MODULE = "shared";
    static final String ENTITY = "entity";
    static final String VALUE = "value";
    static final String ENUMS = "enums";
    static final String EXCEPTION = "exception";
    static final String REPOSITORY = "repository";
    static final String SERVICE = "service";

    private static final Set<String> MODEL_PIECES = Set.of(ENTITY, VALUE, ENUMS, EXCEPTION);
    private static final Set<String> GATEWAY_PIECES = Set.of(REPOSITORY, SERVICE);

    static ScaffoldLocation of(JavaClass type, String root) {
        String packageName = type.getPackageName();
        if (!packageName.startsWith(root + ".")) {
            return new ScaffoldLocation(type.getName(), packageName.equals(root), null, null, null, null, true);
        }
        List<String> segments = Arrays.asList(packageName.substring(root.length() + 1).split("\\."));
        String first = segments.getFirst();
        int size = segments.size();
        return switch (first) {
            case MODEL -> model(type, segments);
            case USE_CASE -> located(type, USE_CASE, null, size >= 2 ? segments.get(1) : null, null, size == 2);
            case DRIVEN_ADAPTER, ENTRY_POINT -> size == 3
                    ? located(type, first, segments.get(1), segments.get(2), null, true)
                    : located(type, first, null, null, null, false);
            case CONFIG -> located(type, CONFIG, null, null, null, true);
            default -> located(type, first, null, null, null, false);
        };
    }

    /**
     * The model of a module is split by kind of piece, and so are its gateways (ADR-007).
     */
    private static ScaffoldLocation model(JavaClass type, List<String> segments) {
        int size = segments.size();
        String module = size >= 2 ? segments.get(1) : null;
        if (size >= 3 && segments.get(2).equals(GATEWAYS)) {
            String piece = size == 4 ? segments.get(3) : null;
            return located(type, GATEWAYS, null, module, piece, piece != null && GATEWAY_PIECES.contains(piece));
        }
        String piece = size == 3 ? segments.get(2) : null;
        return located(type, MODEL, null, module, piece, piece != null && MODEL_PIECES.contains(piece));
    }

    private static ScaffoldLocation located(JavaClass type, String layer, String technology, String module,
            String piece, boolean knownPackage) {
        return new ScaffoldLocation(type.getName(), true, layer, technology, module, piece, knownPackage);
    }

    boolean isLayer(String name) {
        return name.equals(layer);
    }

    boolean isPiece(String layerName, String pieceName) {
        return isLayer(layerName) && pieceName.equals(piece);
    }

    boolean isShared() {
        return SHARED_MODULE.equals(module);
    }

    boolean isSameModule(ScaffoldLocation other) {
        return module != null && module.equals(other.module());
    }
}
