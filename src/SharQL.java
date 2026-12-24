import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import AST.sharQL;

public class SharQL {
    public static void main(String[] args) throws Exception {
        if(args.length == 0) {
            System.out.println("usage: java SharQL <file>");
            return;
        }

        String program = Files.readString(Path.of(args[0]));

        List<Token> tokens = new Lexer(program).Lex();
        sharQL ast = new SharQLParser(tokens).sharQL().orElseThrow(() -> new RuntimeException("No statements found"));

        new Interpreter(ast).run();
    }
}
