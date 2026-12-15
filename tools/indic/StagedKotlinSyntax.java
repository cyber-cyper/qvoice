// Syntax-only guard for generated Android debug Kotlin; no Android type resolution.
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.intellij.openapi.Disposable;
import com.intellij.openapi.util.Disposer;
import com.intellij.psi.PsiErrorElement;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment;
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles;
import org.jetbrains.kotlin.config.CompilerConfiguration;
import org.jetbrains.kotlin.psi.KtPsiFactory;

public final class StagedKotlinSyntax {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Specify staged debug Kotlin directory");
        Path root = Path.of(args[0]);
        if (!Files.isDirectory(root)) throw new IllegalArgumentException("Missing staged directory");
        Disposable disposable = Disposer.newDisposable();
        int files = 0, errors = 0;
        try {
            var environment = KotlinCoreEnvironment.createForProduction(disposable, new CompilerConfiguration(), EnvironmentConfigFiles.JVM_CONFIG_FILES);
            var factory = new KtPsiFactory(environment.getProject(), false);
            try (var paths = Files.walk(root)) {
                for (Path path : paths.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".kt")).sorted().toList()) {
                    files++;
                    String source = Files.readString(path, StandardCharsets.UTF_8);
                    var file = factory.createFile(path.getFileName().toString(), source);
                    for (PsiErrorElement error : PsiTreeUtil.collectElementsOfType(file, PsiErrorElement.class)) {
                        long line = source.substring(0, error.getTextOffset()).chars().filter(c -> c == '\n').count() + 1;
                        System.err.println(root.relativize(path) + ":" + line + ": " + error.getErrorDescription());
                        errors++;
                    }
                }
            }
        } finally { Disposer.dispose(disposable); }
        System.out.println("Staged Kotlin files: " + files + "; syntax errors: " + errors);
        if (files == 0 || errors != 0) System.exit(1);
    }
}
