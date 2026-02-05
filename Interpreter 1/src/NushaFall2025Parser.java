import AST.*;
import java.util.Optional;
import java.util.LinkedList;

public class NushaFall2025Parser {
    private TokenManager tokenManager;

    public NushaFall2025Parser() {
        // constructor doesn't need setup yet (requirement)
    }

    //helper method to remove newlines until empty
    private void RequireNewLine() throws SyntaxErrorException {
        while (tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE).isPresent()) {

        }
    }

    // Definitions = Definition* (parsing all the definitions)
    private Definitions processDefinitions() throws SyntaxErrorException {
        Definitions definitions = new Definitions();

        while (!tokenManager.Done()) {
            Optional<Definition> definition = processDefinition();
            if (definition.isPresent()) {
                definitions.definition.add(definition.get());
            } else {
                break;
            }
        }

        return definitions;
    }


    // Definition = IDENTIFIER "=" (Choices | Struct) NEWLINE
    private Optional<Definition> processDefinition() throws SyntaxErrorException {
        Optional<Token> nameToken = tokenManager.Peek(0);         // peek first don't consume right away
        Optional<Token> tokenEqual = tokenManager.Peek(1);

        // pattern must be IDENTIFIER followed by EQUAL
        if (!nameToken.isPresent() || nameToken.get().Type != Token.TokenTypes.IDENTIFIER) {
            return Optional.empty();
        }
        if (!tokenEqual.isPresent() || tokenEqual.get().Type != Token.TokenTypes.EQUAL) {
            return Optional.empty();
        }

        tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        tokenManager.MatchAndRemove(Token.TokenTypes.EQUAL);

        Definition definition = new Definition();
        definition.definitionName = nameToken.get().Value.orElse("");

        Optional<Token> nextToken = tokenManager.Peek(0);
        if (!nextToken.isPresent()) {
            throw new SyntaxErrorException("Expected '{' or '[' after '='", tokenManager.getLine(), tokenManager.getColumn());
        }

        if (nextToken.get().Type == Token.TokenTypes.LEFTCURLY) {
            Optional<Choices> choices = processChoices();
            if (choices.isPresent()) {
                definition.choices = choices;
                definition.nstruct = Optional.empty();
            } else {
                throw new SyntaxErrorException("Invalid choices definition - expected identifier list", tokenManager.getLine(), tokenManager.getColumn());
            }
        } else if (nextToken.get().Type == Token.TokenTypes.LEFTBRACE) {
            Optional<NStruct> nstruct = processStruct();
            if (nstruct.isPresent()) {
                definition.nstruct = nstruct;
                definition.choices = Optional.empty();
            } else {
                throw new SyntaxErrorException("Incorrect struct definition - expected entries", tokenManager.getLine(), tokenManager.getColumn());
            }
        } else {
            throw new SyntaxErrorException("Expected '{' or '[' after '='", tokenManager.getLine(), tokenManager.getColumn());
        }

        RequireNewLine();
        return Optional.of(definition);
    }


    // Choices = "{" IDENTIFIER ("," IDENTIFIER)* "}"
    private Optional<Choices> processChoices() throws SyntaxErrorException {
        if (!tokenManager.MatchAndRemove(Token.TokenTypes.LEFTCURLY).isPresent()) {
            return Optional.empty();
        }

        Choices choices = new Choices();

        Optional<Token> firstChoice = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (!firstChoice.isPresent()) {
            throw new SyntaxErrorException("Expected identifier in choices", tokenManager.getLine(), tokenManager.getColumn());
        }
        choices.choice.add(firstChoice.get().Value.orElse(""));

        while (tokenManager.MatchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<Token> choiceToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
            if (!choiceToken.isPresent()) {
                throw new SyntaxErrorException("Expected identifier after comma in choices", tokenManager.getLine(), tokenManager.getColumn());
            }
            choices.choice.add(choiceToken.get().Value.orElse(""));
        }

        if (!tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTCURLY).isPresent()) {
            throw new SyntaxErrorException("Expected '}' to close choices", tokenManager.getLine(), tokenManager.getColumn());
        }

        return Optional.of(choices);
    }

    // Struct = "[" Entry ("," Entry)* "]"
    private Optional<NStruct> processStruct() throws SyntaxErrorException {
        if (!tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE).isPresent()) {
            return Optional.empty();
        }

        NStruct nstruct = new NStruct();

        Optional<Entry> firstEntry = processEntry();
        if (!firstEntry.isPresent()) {
            throw new SyntaxErrorException("Expected entry in struct", tokenManager.getLine(), tokenManager.getColumn());
        }
        nstruct.entry.add(firstEntry.get());

        while (tokenManager.MatchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<Entry> entry = processEntry();
            if (!entry.isPresent()) {
                throw new SyntaxErrorException("Expected entry after comma in struct", tokenManager.getLine(), tokenManager.getColumn());
            }
            nstruct.entry.add(entry.get());
        }

        if (!tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTBRACE).isPresent()) {
            throw new SyntaxErrorException("Expected ']' to close struct", tokenManager.getLine(), tokenManager.getColumn());
        }

        return Optional.of(nstruct);
    }

    // Entry = "unique"? IDENTIFIER IDENTIFIER
    private Optional<Entry> processEntry() throws SyntaxErrorException {
        Entry entry = new Entry();

        entry.unique = tokenManager.MatchAndRemove(Token.TokenTypes.UNIQUE).isPresent();

        Optional<Token> typeToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (!typeToken.isPresent()) {
            return Optional.empty();
        }
        entry.type = typeToken.get().Value.orElse("");

        Optional<Token> nameToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (!nameToken.isPresent()) {
            throw new SyntaxErrorException("Expected name after type", tokenManager.getLine(), tokenManager.getColumn());
        }
        entry.name = nameToken.get().Value.orElse("");

        return Optional.of(entry);
    }

    // Rules = Rule*
    private Rules processRules() throws SyntaxErrorException {
        Rules rules = new Rules();

        while (!tokenManager.Done()) {
            Optional<Rule> rule = processRule();
            if (rule.isPresent()) {
                rules.rule.add(rule.get());
            } else {
                break;
            }
        }

        return rules;
    }

    // Rule = Expression ("=>" NEWLINE INDENT Expression* DEDENT)
    private Optional<Rule> processRule() throws SyntaxErrorException {
        Optional<Expression> expression = processExpression();

        if (!expression.isPresent()) {
            return Optional.empty();
        }

        Rule rule = new Rule();
        rule.expression = expression.get();

        if (tokenManager.MatchAndRemove(Token.TokenTypes.YIELDS).isPresent()) {
            RequireNewLine();

            if (!tokenManager.MatchAndRemove(Token.TokenTypes.INDENT).isPresent()) {
                throw new SyntaxErrorException("Expected indentation after '=>'", tokenManager.getLine(), tokenManager.getColumn());
            }

            while (!tokenManager.Done()) {
                if (tokenManager.Peek(0).isPresent() && tokenManager.Peek(0).get().Type == Token.TokenTypes.DEDENT) {
                    break;
                }

                Optional<Expression> thenExpression = processExpression();
                if (thenExpression.isPresent()) {
                    rule.thens.add(thenExpression.get());
                    RequireNewLine();
                } else {
                    if (!tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE).isPresent()) {
                        break;
                    }
                }
            }

            if (!tokenManager.MatchAndRemove(Token.TokenTypes.DEDENT).isPresent()) {
                throw new SyntaxErrorException("Expected dedentation after rule body", tokenManager.getLine(), tokenManager.getColumn());
            }
        }

        RequireNewLine();
        return Optional.of(rule);
    }

    // Expression = VariableReference Op VariableReference
    private Optional<Expression> processExpression() throws SyntaxErrorException {
        Optional<VariableReference> left = processVariableReference();
        if (!left.isPresent()) {
            return Optional.empty();
        }

        Optional<Op> op = processOp();
        if (!op.isPresent()) {
            throw new SyntaxErrorException("Expected operator in expression", tokenManager.getLine(), tokenManager.getColumn());
        }

        Optional<VariableReference> right = processVariableReference();
        if (!right.isPresent()) {
            throw new SyntaxErrorException("Incorrect right side variable reference in expression", tokenManager.getLine(), tokenManager.getColumn());
        }

        Expression expression = new Expression();
        expression.left = left.get();
        expression.op = op.get();
        expression.right = right.get();

        return Optional.of(expression);
    }

    // Op = "=" | "!="
    private Optional<Op> processOp() throws SyntaxErrorException {
        Op op = new Op();

        if (tokenManager.MatchAndRemove(Token.TokenTypes.EQUAL).isPresent()) {
            op.type = Op.OpTypes.Equal;
            return Optional.of(op);
        } else if (tokenManager.MatchAndRemove(Token.TokenTypes.NOTEQUAL).isPresent()) {
            op.type = Op.OpTypes.NotEqual;
            return Optional.of(op);
        }

        return Optional.empty();
    }

    // VariableReference = IDENTIFIER VRModifier
    private Optional<VariableReference> processVariableReference() throws SyntaxErrorException {
        Optional<Token> identifier = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (!identifier.isPresent()) {
            return Optional.empty();
        }

        VariableReference vr = new VariableReference();
        vr.variableName = identifier.get().Value.orElse("");
        vr.vrmodifier = processVRModifier();

        return Optional.of(vr);
    }

    // VRModifier = "." IDENTIFIER VRModifier? | "[" NUMBER "]" VRModifier
    private Optional<VRModifier> processVRModifier() throws SyntaxErrorException {
        Optional<Token> nextToken = tokenManager.Peek(0);
        if (!nextToken.isPresent()) {
            return Optional.empty();
        }

        if (nextToken.get().Type != Token.TokenTypes.DOT &&   // check if this is a modifier
                nextToken.get().Type != Token.TokenTypes.LEFTBRACE) {
            return Optional.empty();
        }

        VRModifier modifier = new VRModifier();

        if (nextToken.get().Type == Token.TokenTypes.DOT) {
            tokenManager.MatchAndRemove(Token.TokenTypes.DOT);
            modifier.dot = true;

            Optional<Token> partToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
            if (!partToken.isPresent()) {
                throw new SyntaxErrorException("Expected identifier after '.'", tokenManager.getLine(), tokenManager.getColumn());
            }
            modifier.part = Optional.of(partToken.get().Value.orElse(""));
            modifier.size = "";  // empty string (no array index)

        } else if (nextToken.get().Type == Token.TokenTypes.LEFTBRACE) {
            tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE);
            modifier.dot = false;

            Optional<Token> sizeToken = tokenManager.MatchAndRemove(Token.TokenTypes.NUMBER);
            if (!sizeToken.isPresent()) {
                throw new SyntaxErrorException("Expected array index inside brackets", tokenManager.getLine(), tokenManager.getColumn());
            }
            modifier.size = sizeToken.get().Value.orElse("");
            modifier.part = Optional.empty(); // not used for bracket modifier

            if (!tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTBRACE).isPresent()) {
                throw new SyntaxErrorException("Expected ']' after array index", tokenManager.getLine(), tokenManager.getColumn());
            }
        }

        modifier.vrmodifier = processVRModifier(); // recursively checking for more modifiers

        return Optional.of(modifier);
    }

    // main parsing method (entry point)
    public Optional<Nusha> Nusha(LinkedList<Token> tokens) throws SyntaxErrorException {
        this.tokenManager = new TokenManager(tokens);
        Nusha nusha = new Nusha();

        // initialize variables list (creates the LinkedList in nusha.variables)
        nusha.variables = new Variables();
        nusha.definitions = new Definitions();
        nusha.rules = new Rules();

        RequireNewLine();

        nusha.definitions = processDefinitions();

        // parse all variable declarations
        while (!tokenManager.Done()) {
            Optional<Variable> variable = readVariable();
            if (variable.isPresent()) {
                nusha.variables.variable.add(variable.get());
            } else {
                if (!tokenManager.MatchAndRemove(Token.TokenTypes.NEWLINE).isPresent()) {
                    break;
                }
            }
        }

        nusha.rules = processRules();

        return Optional.of(nusha);
    }

    // parsing a single variable declaration
    private Optional<Variable> readVariable() throws SyntaxErrorException {
        if (!tokenManager.MatchAndRemove(Token.TokenTypes.VAR).isPresent()) {
            return Optional.empty();
        }

        // checking for colons, type name, etc....
        Optional<Token> tokenName = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (!tokenName.isPresent()) {
            throw new SyntaxErrorException("Expected variable name after 'var'", tokenManager.getLine(), tokenManager.getColumn());
        }

        if (!tokenManager.MatchAndRemove(Token.TokenTypes.COLON).isPresent()) {
            throw new SyntaxErrorException("Expected ':' (colon) after variable name", tokenManager.getLine(), tokenManager.getColumn());
        }

        Optional<Token> typeToken = tokenManager.MatchAndRemove(Token.TokenTypes.IDENTIFIER);
        if (!typeToken.isPresent()) {
            throw new SyntaxErrorException("Expected type name after colon ':' ", tokenManager.getLine(), tokenManager.getColumn());
        }

        // creating variable object with names from AST
        Variable var = new Variable();
        var.variableName = tokenName.get().Value.orElse("");
        var.type = typeToken.get().Value.orElse("");
        var.size = Optional.empty();

        if (tokenManager.MatchAndRemove(Token.TokenTypes.LEFTBRACE).isPresent()) {
            Optional<Token> sizeToken = tokenManager.MatchAndRemove(Token.TokenTypes.NUMBER);
            if (!sizeToken.isPresent()) {
                throw new SyntaxErrorException("Expecting the number for array size", tokenManager.getLine(), tokenManager.getColumn());
            }

            if (!tokenManager.MatchAndRemove(Token.TokenTypes.RIGHTBRACE).isPresent()) {
                throw new SyntaxErrorException("Array size MUST be followed by ']' ", tokenManager.getLine(), tokenManager.getColumn());
            }

            var.size = sizeToken.get().Value;
        }

        RequireNewLine();

        return Optional.of(var);
    }
}
