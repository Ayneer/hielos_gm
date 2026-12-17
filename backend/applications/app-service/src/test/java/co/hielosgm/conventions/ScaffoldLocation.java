package co.hielosgm.conventions;

import com.tngtech.archunit.core.domain.JavaClass;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Position of a class in the packages of the scaffold (ADR-004), relative to a root package.
 *
 * <p>The packages are {@code <root>.model.<module>.<piece>}, with the pieces {@code entity},
 * {@code value}, {@code enums} and {@code exception}, the helpers of the values in
 * {@code <root>.model.<module>.value.utils} (piece {@code utils}),
 * {@code <root>.model.<module>.gateways.<piece>}, with the pieces {@code repository} and
 * {@code service} (ADR-007), {@code <root>.usecase.<module>.<useCase>} (one folder per use case, whose
 * name is the piece) and {@code <root>.usecase.shared},
 * {@code <root>.drivenadapter.<technology>.<module>}, {@code <root>.entrypoint.<technology>.<module>}
 * with its {@code request} and {@code response} folders (the pieces of an entry point) and
 * {@code <root>.config}. The layer is the first segment after the root, except that the gateways
 * of a module are the layer {@link #GATEWAYS}.
 *
 * @param className the fully qualified name of the class
 * @param inProject whether the class is under the root package or is the root package itself
 * @param layer the layer, {@code null} for a library or the root package
 * @param technology the technology of a driven adapter or an entry point, otherwise {@code null}
 * @param module the business module, {@code null} when the layer has none or the package is unknown
 * @param piece the kind of piece of the model, of its gateways or of an entry point, or the folder of a
 *     use case, otherwise {@code null}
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
    static final String UTILS = "utils";
    static final String ENUMS = "enums";
    static final String EXCEPTION = "exception";
    static final String REPOSITORY = "repository";
    static final String SERVICE = "service";
    static final String REQUEST = "request";
    static final String RESPONSE = "response";

    private static final Set<String> MODEL_PIECES = Set.of(ENTITY, VALUE, ENUMS, EXCEPTION);
    private static final Set<String> GATEWAY_PIECES = Set.of(REPOSITORY, SERVICE);
    private static final Set<String> ENTRY_POINT_PIECES = Set.of(REQUEST, RESPONSE);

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
            case USE_CASE -> useCase(type, segments);
            case DRIVEN_ADAPTER -> size == 3
                    ? located(type, first, segments.get(1), segments.get(2), null, true)
                    : located(type, first, null, null, null, false);
            case ENTRY_POINT -> entryPoint(type, segments);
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
        if (size == 4 && segments.get(2).equals(VALUE) && segments.get(3).equals(UTILS)) {
            return located(type, MODEL, null, module, UTILS, true);
        }
        String piece = size == 3 ? segments.get(2) : null;
        return located(type, MODEL, null, module, piece, piece != null && MODEL_PIECES.contains(piece));
    }

    /**
     * Each use case of a module has its own folder, whose name is the piece; the helpers of the layer
     * live in {@code usecase.shared} without folders.
     */
    private static ScaffoldLocation useCase(JavaClass type, List<String> segments) {
        int size = segments.size();
        String module = size >= 2 ? segments.get(1) : null;
        if (SHARED_MODULE.equals(module)) {
            return located(type, USE_CASE, null, module, null, size == 2);
        }
        String folder = size == 3 ? segments.get(2) : null;
        return located(type, USE_CASE, null, module, folder, folder != null);
    }

    /**
     * The handler and the routes of a module stay in its root; its requests and responses go in the
     * folders {@code request} and {@code response}.
     */
    private static ScaffoldLocation entryPoint(JavaClass type, List<String> segments) {
        int size = segments.size();
        if (size < 3 || size > 4) {
            return located(type, ENTRY_POINT, null, null, null, false);
        }
        String piece = size == 4 ? segments.get(3) : null;
        return located(type, ENTRY_POINT, segments.get(1), segments.get(2), piece,
                piece == null || ENTRY_POINT_PIECES.contains(piece));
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
