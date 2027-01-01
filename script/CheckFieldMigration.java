import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.NewArrayTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.lang.classfile.AttributedElement;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.reflect.AccessFlag;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static javax.lang.model.element.Modifier.FINAL;
import static javax.lang.model.element.Modifier.STATIC;

// Run lint from the repository root. Only snapshot and check require compiled classes.
public class CheckFieldMigration {
    private static final Pattern LOWER_CAMEL = Pattern.compile("[a-z][a-zA-Z0-9]*");

    public static void main(String[] args) throws IOException {
        if (args.length == 1 && args[0].equals("lint")) {
            lintSources();
            return;
        }
        if (args.length < 3 || !(args[0].equals("snapshot") || args[0].equals("check"))) {
            throw new IllegalArgumentException("Usage: java script/CheckFieldMigration.java lint | snapshot|check baseline.txt module...");
        }
        Path baseline = Path.of(args[1]);
        Set<String> current = new TreeSet<>();
        for (int i = 2; i < args.length; i++) {
            scan(Path.of(args[i], "target", "classes"), current);
        }
        if (args[0].equals("snapshot")) {
            Files.write(baseline, current);
            return;
        }

        Set<String> previous = new TreeSet<>(Files.readAllLines(baseline));
        List<String> removed = previous.stream().filter(line -> !current.contains(line)).toList();
        List<String> added = current.stream().filter(line -> !previous.contains(line)).toList();
        List<String> lostApi = removed.stream().filter(line -> line.startsWith("API ")).toList();
        System.out.println("Resolved field names: " + (removed.size() - lostApi.size()));
        lostApi.forEach(line -> System.err.println("- " + line));
        added.forEach(line -> System.err.println("+ " + line));
        if (!lostApi.isEmpty() || !added.isEmpty()) {
            throw new IllegalStateException("API changes or new field naming violations detected");
        }
    }

    private static boolean invalidName(String name, boolean constant) {
        return name.startsWith("m_") || name.startsWith("s_") || (!constant && !LOWER_CAMEL.matcher(name).matches());
    }

    private static void lintSources() throws IOException {
        List<Path> roots = new ArrayList<>(List.of(Path.of("lib/java/src"), Path.of("integration")));
        try (var modules = Files.newDirectoryStream(Path.of("."), "cat-*")) {
            for (Path module : modules) {
                if (Files.isDirectory(module.resolve("src"))) {
                    roots.add(module.resolve("src"));
                }
            }
        }
        List<Path> sources = new ArrayList<>();
        for (Path root : roots) {
            try (var paths = Files.walk(root)) {
                paths.filter(path -> path.toString().endsWith(".java"))
                        .filter(path -> !path.toString().replace('\\', '/').contains("/target/"))
                        .forEach(sources::add);
            }
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        List<String> issues = new ArrayList<>();
        try (var manager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            // Parse only. The two clients define overlapping classes and have separate dependency graphs.
            var task = (JavacTask) compiler.getTask(null, manager, diagnostics, List.of("-proc:none"), null,
                    manager.getJavaFileObjectsFromPaths(sources));
            var positions = Trees.instance(task).getSourcePositions();
            for (CompilationUnitTree unit : task.parse()) {
                new SourceChecker(unit, positions, issues).scan(unit, null);
            }
        }
        diagnostics.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                .forEach(d -> issues.add(d.toString()));
        System.out.printf("Checked %d Java sources, %d issues%n", sources.size(), issues.size());
        if (!issues.isEmpty()) {
            issues.forEach(System.err::println);
            throw new IllegalStateException("Java field naming check failed");
        }
    }

    private static final class SourceChecker extends TreeScanner<Void, Void> {
        private final CompilationUnitTree unit;
        private final SourcePositions positions;
        private final List<String> issues;

        SourceChecker(CompilationUnitTree unit, SourcePositions positions, List<String> issues) {
            this.unit = unit;
            this.positions = positions;
            this.issues = issues;
        }

        @Override
        public Void visitClass(ClassTree type, Void unused) {
            boolean implicitConstants = type.getKind() == Tree.Kind.INTERFACE || type.getKind() == Tree.Kind.ANNOTATION_TYPE;
            for (Tree member : type.getMembers()) {
                if (member instanceof VariableTree field) {
                    String name = field.getName().toString();
                    var flags = field.getModifiers().getFlags();
                    boolean constant = implicitConstants || (flags.contains(STATIC) && flags.contains(FINAL));
                    if (invalidName(name, constant) && !isLegacyClientLimit(type, name)) {
                        report(field, "Invalid field name " + name);
                    }
                }
            }
            return super.visitClass(type, unused);
        }

        // The standalone 4.2.0 client exposes this writable limit to consumers.
        private boolean isLegacyClientLimit(ClassTree type, String name) {
            return name.equals("MAX_KEY_SIZE") && type.getSimpleName().contentEquals("MetricTagAggregator")
                    && unit.getTypeDecls().contains(type) && Path.of(unit.getSourceFile().toUri())
                    .endsWith("lib/java/src/main/java/com/dianping/cat/analyzer/MetricTagAggregator.java");
        }

        @Override
        public Void visitAnnotation(AnnotationTree annotation, Void unused) {
            String type = annotation.getAnnotationType().toString();
            if (type.equals("Accessors") || type.equals("lombok.experimental.Accessors")) {
                for (var arg : annotation.getArguments()) {
                    if (arg instanceof AssignmentTree assignment && assignment.getVariable().toString().equals("prefix")) {
                        checkPrefix(assignment.getExpression());
                    }
                }
            }
            return super.visitAnnotation(annotation, unused);
        }

        private void checkPrefix(Tree value) {
            if (value instanceof NewArrayTree array && array.getInitializers() != null) {
                array.getInitializers().forEach(this::checkPrefix);
            } else if (value instanceof LiteralTree prefix && ("m_".equals(prefix.getValue()) || "s_".equals(prefix.getValue()))) {
                report(value, "Legacy Lombok prefix " + prefix.getValue());
            }
        }

        private void report(Tree tree, String message) {
            long line = unit.getLineMap().getLineNumber(positions.getStartPosition(unit, tree));
            issues.add(unit.getSourceFile().getName() + ":" + line + ": " + message);
        }
    }

    private static void scan(Path directory, Set<String> result) throws IOException {
        List<Path> classes;
        try (var paths = Files.walk(directory)) {
            classes = paths.filter(path -> path.toString().endsWith(".class")).toList();
        }
        if (classes.isEmpty()) {
            throw new IllegalArgumentException("No compiled classes in " + directory);
        }
        int before = result.size();
        int violations = 0;
        ClassFile reader = ClassFile.of();
        for (Path path : classes) {
            ClassModel model = reader.parse(path);
            String owner = model.thisClass().asInternalName().replace('/', '.');
            for (FieldModel field : model.fields()) {
                if (field.flags().has(AccessFlag.SYNTHETIC) || field.flags().has(AccessFlag.ENUM)) {
                    continue;
                }
                String name = field.fieldName().stringValue();
                int flags = field.flags().flagsMask();
                boolean constant = Modifier.isStatic(flags) && Modifier.isFinal(flags);
                if (invalidName(name, constant)) {
                    result.add("FIELD " + owner + "." + name);
                    violations++;
                }
                if (Modifier.isPublic(flags) || Modifier.isProtected(flags)) {
                    result.add("API " + owner + " " + Modifier.toString(flags) + " " + name + " " + field.fieldType() + signature(field));
                }
            }
            for (MethodModel method : model.methods()) {
                int flags = method.flags().flagsMask();
                if ((Modifier.isPublic(flags) || Modifier.isProtected(flags)) && !method.flags().has(AccessFlag.SYNTHETIC)) {
                    result.add("API " + owner + " " + Modifier.toString(flags) + " " + method.methodName()
                            + method.methodType() + signature(method));
                }
            }
        }
        System.out.printf("%s: %d classes, %d API members, %d field naming violations%n", directory, classes.size(),
                result.size() - before - violations, violations);
    }

    private static String signature(AttributedElement member) {
        return member.findAttribute(Attributes.signature()).map(attr -> " " + attr.signature().stringValue()).orElse("");
    }
}
