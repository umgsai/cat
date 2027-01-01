import java.io.IOException;
import java.lang.classfile.AttributedElement;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.reflect.AccessFlag;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

// Run from the repository root after compiling the same modules before and after a rename.
public class CheckFieldMigration {
    private static final Pattern LOWER_CAMEL = Pattern.compile("[a-z][a-zA-Z0-9]*");

    public static void main(String[] args) throws IOException {
        if (args.length < 3 || !(args[0].equals("snapshot") || args[0].equals("check"))) {
            throw new IllegalArgumentException("Usage: java script/CheckFieldMigration.java snapshot|check baseline.txt module...");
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
                if (name.startsWith("m_") || name.startsWith("s_") || (!constant && !LOWER_CAMEL.matcher(name).matches())) {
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
