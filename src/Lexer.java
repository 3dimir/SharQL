import java.util.*;

public class Lexer {
    private TextManager textManager;
    private HashMap<String, Token.TokenTypes> keywords;
    private HashMap<String, Token.TokenTypes> punctuation;
    private Stack<Integer> indentStack;

    public Lexer(String input) {
        textManager = new TextManager(input);
        keywords = new HashMap<>();
        keywords.put("create", Token.TokenTypes.CREATE);
        keywords.put("table", Token.TokenTypes.TABLE);
        keywords.put("enum", Token.TokenTypes.ENUM);
        keywords.put("string", Token.TokenTypes.STRING);
        keywords.put("wholeNumber", Token.TokenTypes.WHOLENUMBER);
        keywords.put("decimalNumber", Token.TokenTypes.DECIMALNUMBER);
        keywords.put("list", Token.TokenTypes.LIST);
        keywords.put("insert", Token.TokenTypes.INSERT);
        keywords.put("findOne", Token.TokenTypes.FINDONE);
        keywords.put("delete", Token.TokenTypes.DELETE);
        keywords.put("from", Token.TokenTypes.FROM);
        keywords.put("where", Token.TokenTypes.WHERE);
        keywords.put("return", Token.TokenTypes.RETURN);
        punctuation = new HashMap<>();
        punctuation.put("(", Token.TokenTypes.OPENPAREN);
        punctuation.put(")", Token.TokenTypes.CLOSEPAREN);
        punctuation.put("<", Token.TokenTypes.LESSTHAN);
        punctuation.put(">", Token.TokenTypes.GREATERTHAN);
        punctuation.put("[", Token.TokenTypes.LEFTBRACE);
        punctuation.put("]", Token.TokenTypes.RIGHTBRACE);
        punctuation.put("=", Token.TokenTypes.EQUAL);
        punctuation.put("<=", Token.TokenTypes.LESSTHANEQUAL);
        punctuation.put(">=", Token.TokenTypes.GREATERTHANEQUAL);
        punctuation.put("<>", Token.TokenTypes.NOTEQUAL);
        punctuation.put(".", Token.TokenTypes.DOT);
        punctuation.put(",", Token.TokenTypes.COMMA);
        indentStack = new Stack<>();
        indentStack.push(0);
    }

    public List<Token> Lex() throws SyntaxErrorException {
        List<Token> tokens = new ArrayList<>();
        Indent(tokens);

        while(!textManager.isAtEnd()) {
            char c = textManager.peekCharacter();

            if(Character.isLetter(c)) tokens.add(readWord());
            else if(Character.isDigit(c)) tokens.add(readNumber());
            else if(c == '"') tokens.add(readString());
            else if(c == '/' && textManager.hasCharacter(1) && textManager.peekCharacter(1) == '*') Comment();
            else if(c == '\n') {
                int line = textManager.getLine();
                int column = textManager.getColumn();

                textManager.getCharacter();
                textManager.newLine();
                tokens.add(new Token(Token.TokenTypes.NEWLINE, line, column));
                Indent(tokens);
            }
            else if(c == ' ') textManager.getCharacter();
            else tokens.add(readPunctuation());
        }

        //dedent eof
        while(indentStack.peek() > 0) {
            indentStack.pop();
            tokens.add(new Token(Token.TokenTypes.DEDENT, textManager.getLine(), textManager.getColumn()));
        }

        //as per "Writing a Lexer": "output an extra newline at the end of the lexer"
        tokens.add(new Token(Token.TokenTypes.NEWLINE, textManager.getLine(), textManager.getColumn()));

        return tokens;
    }

    private Token readWord() {
        StringBuilder acc = new StringBuilder();
        int line = textManager.getLine();
        int column = textManager.getColumn();

        while(!textManager.isAtEnd() && (Character.isLetter(textManager.peekCharacter()) || Character.isDigit(textManager.peekCharacter()))) {
            char c = textManager.getCharacter();
            acc.append(c);
        }

        String word = acc.toString();

        if(keywords.containsKey(word)) return new Token(keywords.get(word), line, column);
        else return new Token(Token.TokenTypes.IDENTIFIER, line, column, word);
    }

    private Token readNumber() {
        StringBuilder acc = new StringBuilder();
        int line = textManager.getLine();
        int column = textManager.getColumn();
        boolean decimal = false;

        while(!textManager.isAtEnd() && (Character.isDigit(textManager.peekCharacter()) || (textManager.peekCharacter() == '.' && !decimal))) {
            char c = textManager.getCharacter();
            if(c == '.') decimal = true;
            acc.append(c);
        }

        String number = acc.toString();

        return new Token(Token.TokenTypes.NUMBER, line, column, number);
    }

    private Token readPunctuation() throws SyntaxErrorException {
        int line = textManager.getLine();
        int column = textManager.getColumn();
        char first = textManager.getCharacter();

        if(!textManager.isAtEnd()) {
            char next = textManager.peekCharacter();
            String candidate = "" + first + next;

            if(punctuation.containsKey(candidate)) {
                //consumes the next character in order to move position properly
                textManager.getCharacter();
                return new Token(punctuation.get(candidate), line, column);
            }
        }
        String firstStr = Character.toString(first);

        if(punctuation.containsKey(firstStr)) return new Token(punctuation.get(firstStr), line, column);
        else throw new SyntaxErrorException("Unexpected character: '" + first + "'", line, column);
    }

    private Token readString() throws SyntaxErrorException {
        StringBuilder acc = new StringBuilder();
        int line = textManager.getLine();
        int column = textManager.getColumn();

        //consumes the opening quote
        textManager.getCharacter();

        while(!textManager.isAtEnd() && textManager.peekCharacter() != '"') {
            char c = textManager.getCharacter();
            acc.append(c);
        }

        if(textManager.isAtEnd()) throw new SyntaxErrorException("Undetermined string literal", line, column);

        //consumes closing quote
        textManager.getCharacter();

        String literal = acc.toString();

        return new Token(Token.TokenTypes.STRINGLITERAL, line, column, literal);
    }

    private void Comment() throws SyntaxErrorException {
        int line = textManager.getLine();
        int column = textManager.getColumn();

        //consumes "/*" to start comment
        textManager.getCharacter(); textManager.getCharacter();

        while(!textManager.isAtEnd() && !(textManager.peekCharacter() == '*' && textManager.hasCharacter(1) && textManager.peekCharacter(1) == '/')) {
            char c = textManager.getCharacter();
            if(c == '\n') textManager.newLine();
        }

        if(textManager.isAtEnd()) throw new SyntaxErrorException("Unterminated comment", line, column);

        //consumes closing comment "*/"
        textManager.getCharacter(); textManager.getCharacter();
    }

    private void Indent(List<Token> tokens) throws SyntaxErrorException {
        int line = textManager.getLine();
        int column = textManager.getColumn();
        int spaces = 0;

        while(!textManager.isAtEnd() && (textManager.peekCharacter() == ' ' || textManager.peekCharacter() == '\t')) {
            char c = textManager.getCharacter();
            spaces += (c == '\t') ? 4 : 1;
        }

        //blank line doesnt indent
        if(textManager.isAtEnd() || textManager.peekCharacter() == '\n') return;

        if(spaces % 4 != 0) throw new SyntaxErrorException("Indent must be multiple of 4", line, column);

        //depth of indentation
        int level = spaces / 4;
        int currLevel = indentStack.peek();

        if(level > currLevel) {
            indentStack.push(level);
            tokens.add(new Token(Token.TokenTypes.INDENT, line, column));
        }
        else {
            while(indentStack.peek() > level) {
                indentStack.pop();
                tokens.add(new Token(Token.TokenTypes.DEDENT, line, column));
            }
        }
    }
}
