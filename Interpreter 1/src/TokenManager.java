import AST.Token;
import java.util.LinkedList;
import java.util.Optional;

public class TokenManager {
    private final LinkedList<Token> tokens;


    public TokenManager(LinkedList<Token> tokens) {

        this.tokens = tokens;
    }

    public int getLine() {          // getting current line to report errors
        if (tokens.isEmpty())
            return 0;

        return tokens.getFirst().LineNumber;
    }

    public int getColumn() {
        if (tokens.isEmpty())
            return 0;

        return tokens.getFirst().ColumnNumber;
    }

    public boolean Done() {         // any tokens left or not?
        return tokens.isEmpty();
    }

    public Optional<Token> MatchAndRemove(Token.TokenTypes t) {    // if token matches type then remove
        if (tokens.isEmpty() || tokens.getFirst().Type != t) {
            return Optional.empty();
        }
        return Optional.of(tokens.removeFirst());
    }


    public Optional<Token> Peek (int i) {
        if (i < 0 || i >= tokens.size()) {
            return Optional.empty();
        }
        return Optional.of(tokens.get(i));
    }
}
