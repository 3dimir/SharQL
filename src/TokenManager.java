import java.util.*;

public class TokenManager {
    private List<Token> tokens;

    public TokenManager(List<Token> tokens) { this.tokens = tokens; }

    public Optional<Token> matchAndRemove(Token.TokenTypes current) {
        if(tokens.isEmpty()) return Optional.empty();
        if(tokens.get(0).Type.equals(current)) return Optional.of(tokens.remove(0));
        return Optional.empty();
    }
    public Optional<Token> peek(int distance) {
        if(distance >= tokens.size()) return Optional.empty();
        return Optional.of(tokens.get(distance));
    }
    public boolean nextTwoTokensMatch(Token.TokenTypes first, Token.TokenTypes second) {
        Optional<Token> a = peek(0);
        Optional<Token> b = peek(1);
        if(!a.isPresent() || !b.isPresent()) return false;
        return a.get().Type.equals(first) && b.get().Type.equals(second);
    }
    public int getCurrentLine() {
        if(tokens.isEmpty()) return 0;
        return tokens.get(0).LineNumber;
    }
    public int getCurrentColumnNumber() {
        if(tokens.isEmpty()) return 0;
        return tokens.get(0).ColumnNumber;
    }
}
