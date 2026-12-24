
public class TextManager {
    private final String text;
    private int position = 0;
    private int line = 0;
    private int column = 0;

    public TextManager(String text) {
        this.text = text;
    }

    public boolean isAtEnd() {
        return position >= text.length();
    }
    public char peekCharacter() {
        return text.charAt(position);
    }
    public char peekCharacter(int distance) { return text.charAt(position + distance); }
    public boolean hasCharacter(int distance) { return position + distance < text.length(); }
    public char getCharacter() {
        column++;
        return text.charAt(position++);
    }
    public void newLine() {
        line++;
        column = 0;
    }
    public int getLine() { return line; }
    public int getColumn() { return column; }
}
