package co.hielosgm.conventions;

import com.tngtech.archunit.core.domain.JavaClass;
import java.util.Arrays;
import java.util.List;

/**
 * Position of a class in the packages of the scaffold (ADR-003), relative to a root package.
 *
 * <p>The packages are {@code <root>.model.<module>}, {@code <root>.model.<module>.gateways},
 * {@code <root>.usecase.<module>}, {@code <root>.drivenadapter.<technology>.<module>},
 * {@code <root>.entrypoint.<technology>.<module>} and {@code <root>.config}. The layer is the first
 * segment after the root, except that the gateways of a module are the layer {@link #GATEWAYS}.
 *
 * @param className the fully qualified name of the class
 * @param inProject whether the class is under the root package or is the root package itself
 * @param layer the layer, {@code null} for a library or the root package
 * @param technology the technology of a driven adapter or an entry point, otherwise {@code null}
 * @param module the business module, {@code null} when the layer has none or the package is unknown
 * @param knownPackage whether the package is one of the packages above
 */
record ScaffoldLocation(String className, boolean inProject, String layer, String technology, String module,
        boolean knownPackage) {

    static final String MODEL = "model";
    static final String GATEWAYS = "gateways";
    static final String USE_CASE = "usecase";
    static final String DRIVEN_ADAPTER = "drivenadapter";
    static final String ENTRY_POINT = "entrypoint";
    static final String CONFIG = "config";
    static final String SHARED_MODULE = "shared";

    static ScaffoldLocation of(JavaClass type, String root) {
        String packageName = type.getPackageName();
        if (!packageName.startsWith(root + ".")) {
            return new ScaffoldLocation(type.getName(), packageName.equals(root), null, null, null, true);
        }
        List<String> segments = Arrays.asList(packageName.substring(root.length() + 1).split("\\."));
        String first = segments.getFirst();
        int size = segments.size();
        return switch (first) {
            case MODEL -> size == 3 && segments.get(2).equals(GATEWAYS)
                    ? located(type, GATEWAYS, null, segments.get(1), true)
                    : located(type, MODEL, null, size >= 2 ? segments.get(1) : null, size == 2);
            case USE_CASE -> located(type, USE_CASE, null, size >= 2 ? segments.get(1) : null, size == 2);
            case DRIVEN_ADAPTER, ENTRY_POINT -> size == 3
                    ? located(type, first, segments.get(1), segments.get(2), true)
                    : located(type, first, null, null, false);
            case CONFIG -> located(type, CONFIG, null, null, true);
            default -> located(type, first, null, null, false);
        };
    }

    private static ScaffoldLocation located(JavaClass type, String layer, String technology, String module,
            boolean knownPackage) {
        return new ScaffoldLocation(type.getName(), true, layer, technology, module, knownPackage);
    }

    boolean isLayer(String name) {
        return name.equals(layer);
    }

    boolean isShared() {
        return SHARED_MODULE.equals(module);
    }

    boolean isSameModule(ScaffoldLocation other) {
        return module != null && module.equals(other.module());
    }
}
