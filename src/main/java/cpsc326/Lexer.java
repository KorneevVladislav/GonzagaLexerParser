/**
 * CPSC 326, Spring 2025
 * MyPL Lexer Implementation.
 *
 * PUT YOUR NAME HERE IN PLACE OF THIS TEXT
 */

package cpsc326;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;


/**
 * The Lexer class takes an input stream containing mypl source code
 * and transforms (tokenizes) it into a stream of tokens.
 */
public class Lexer {

  private BufferedReader buffer; // handle to the input stream
  private int line = 1;          // current line number
  private int column = 0;        // current column number

  /**
   * Creates a new Lexer object out of an input stream. 
   */
  public Lexer(InputStream input) {
    buffer = new BufferedReader(new InputStreamReader(input));
  }

  /**
   * Helper function to read a single character from the input stream.
   * @return A single character
   */ 
  private char read() {
    try {
      ++column;
      return (char)buffer.read();
    } catch(IOException e) {
      error("read error", line, column + 1);
    }
    return (char)-1;
  }

  /**
   * Helper function to look ahead one character in the input stream. 
   * @return A single character
   */ 
  private char peek() {
    int ch = -1;
    try {
      buffer.mark(1);
      ch = (char)buffer.read();
      buffer.reset();
      return (char)ch;
    } catch(IOException e) {
      error("read error", line, column + 1);
    }
    return (char)-1;
  }

  /**
   * Helper function to check if the given character is an end of line
   * symbol. 
   * @return True if the character is an end of line character and
   * false otherwise.
   */ 
  private boolean isEOL(char ch) {
    if (ch == '\n')
      return true;
    if (ch == '\r' && peek() == '\n') {
      read();
      return true;
    }
    else if (ch == '\r')
      return true;
    return false;
  }
  
  /**
   * Helper function to check if the given character is an end of file
   * symbol.
   * @return True if the character is an end of file character and
   * false otherwise.
   */
  private boolean isEOF(char ch) {
    return ch == (char)-1;
  }
  
  /**
   * Print an error message and exit the program.
   */
  private void error(String msg, int line, int column) {
    String s = "[%d,%d] %s";
    MyPLException.lexerError(String.format(s, line, column, msg));
  }

  /**
   * Obtains and returns the next token in the stream.
   * @return The next token in the stream.
   */
  public Token nextToken()
  {
    // read the initial character
    char ch = read();
    String lexeme = "";

    if (isEOF(ch)) // End of File
    {
      return new Token(TokenType.EOS, "end-of-stream", line, column);
    }
    else if (ch == ' ') //whitespaces
    {
      return nextToken();
    }
    else if (isEOL(ch)) // Whitespaces
    {
      line++;
      column = 0;
      return nextToken();
    }
    else if (ch == '.') //Check for symbols from now on
    {
      return new Token(TokenType.DOT, ".", line, column);
    }
    else if (ch == ':')
    {
      return new Token(TokenType.COLON, ":", line, column);
    }
    else if (ch == ',')
    {
      return new Token(TokenType.COMMA, ",", line, column);
    }
    else if (ch == '(')
    {
      return new Token(TokenType.LPAREN, "(", line, column);
    }
    else if (ch == ')')
    {
      return new Token(TokenType.RPAREN, ")", line, column);
    }
    else if (ch == '[')
    {
      return new Token(TokenType.LBRACKET, "[", line, column);
    }
    else if (ch == ']')
    {
      return new Token(TokenType.RBRACKET, "]", line, column);
    }
    else if (ch == '{')
    {
      return new Token(TokenType.LBRACE, "{", line, column);
    }
    else if (ch == '}')
    {
      return new Token(TokenType.RBRACE, "}", line, column);
    }
    else if (ch == '+')
    {
      return new Token(TokenType.PLUS, "+", line, column);
    }
    else if (ch == '-')
    {
      return new Token(TokenType.MINUS, "-", line, column);
    }
    else if (ch == '*')
    {
      return new Token(TokenType.TIMES, "*", line, column);
    }
    else if (ch == '/')
    {
      return new Token(TokenType.DIVIDE, "/", line, column);
    }
    else if (ch == '=')
    {
      if (peek() == '=')
      {
        ch = read();
        return new Token(TokenType.EQUAL, "==", line, column-1);
      }
      else
      {
        return new Token(TokenType.ASSIGN, "=", line, column);
      }
    }
    else if (ch == '<')
    {
      if (peek() == '=')
      {
        ch = read();
        return new Token(TokenType.LESS_EQ, "<=", line, column-1);
      }
      else
      {
        return new Token(TokenType.LESS, "<", line, column);
      }
    }
    else if (ch == '>')
    {
      if (peek() == '=')
      {
        ch = read();
        return new Token(TokenType.GREATER_EQ, ">=", line, column-1);
      }
      else
      {
        return new Token(TokenType.GREATER, ">", line, column);
      }
    }
    else if (ch == '!')
    {
      if (peek() == '=') {
        ch = read();
        return new Token(TokenType.NOT_EQUAL, "!=", line, column - 1);
      }
      else
      {
        error("expecting !=", line, column);
      }
    }
    else if (ch == '#')
    {
      while (!isEOF(peek()) && !isEOL(peek()))
      {
        ch = read();
        lexeme = lexeme + ch;
      }
      return new Token(TokenType.COMMENT, lexeme, line, column - lexeme.length());
    }
    else if (ch == '\"') //Strings
    {
      while (!isEOF(peek()) && !isEOL(peek()) && peek() != '\"') // Copy String
      {
        ch = read();
        lexeme = lexeme + ch;
      }
      if (peek() == '\"') //Check if it ends correctly
      {
        ch = read();
        return new Token(TokenType.STRING_VAL, lexeme, line, column - lexeme.length()-1);
      }
      else //Error if not
      {
        error("non-terminated string", line, column + 1);
      }
    }
    else if (ch == '\'') //Chars
    {
      ch = read();
      if (peek() == '\'') // check if char finished properly
      {
        lexeme = lexeme + ch;
        ch = read();
        return new Token(TokenType.CHAR_TYPE, lexeme, line, column - 2);
      }
      else //error if not
      {
        error("unfinished char", line, column-1);
      }
    }
    else if (Character.isLetter(ch)) //Checking writing for keywords, if not found return as ID
    {
      lexeme = lexeme + ch;
      while (Character.isLetter(peek()) || Character.isDigit(peek()) || peek() == '_')
      {
        ch = read();
        lexeme = lexeme + ch;
      }
      if (lexeme.equals("or")) //check for or
      {
        return new Token(TokenType.OR, "or", line, column-1);
      }
      else if (lexeme.equals("if")) //check for if
      {
        return new Token(TokenType.IF, "if", line, column-1);
      }
      else if (lexeme.equals("to")) //check for to
      {
        return new Token(TokenType.TO, "to", line, column-1);
      }
      else if (lexeme.equals("not")) //check for not
      {
        return new Token(TokenType.NOT, "not", line, column-2);
      }
      else if (lexeme.equals("and")) //check for and
      {
        return new Token(TokenType.AND, "and", line, column-2);
      }
      else if (lexeme.equals("new")) //check for new
      {
        return new Token(TokenType.NEW, "new", line, column-2);
      }
      else if (lexeme.equals("while"))
      {
        return new Token(TokenType.WHILE, "while", line, column-4);
      }
      else if (lexeme.equals("for")) //check for for
      {
        return new Token(TokenType.FOR, "for", line, column-2);
      }
      else if (lexeme.equals("else")) //check for else
      {
        return new Token(TokenType.ELSE, "else", line, column-3);
      }
      else if (lexeme.equals("from")) //check for from
      {
        return new Token(TokenType.FROM, "from", line, column-3);
      }
      else if (lexeme.equals("return")) //check for return
      {
        return new Token(TokenType.RETURN, "return", line, column-5);
      }
      else if (lexeme.equals("true")) //check for true
      {
        return new Token(TokenType.BOOL_VAL, "true", line, column-3);
      }
      else if (lexeme.equals("false")) //check for false
      {
        return new Token(TokenType.BOOL_VAL, "false", line, column-4);
      }
      else if (lexeme.equals("struct")) //check for struct and string
      {
        return new Token(TokenType.STRUCT, "struct", line, column-5);
      }
      else if (lexeme.equals("string")) //string
      {
        return new Token(TokenType.STRING_TYPE, "string", line, column-5);
      }
      else if (lexeme.equals("var")) //check for val
      {
        return new Token(TokenType.VAR, "var", line, column-2);
      }
      else if (lexeme.equals("null")) //check for null
      {
        return new Token(TokenType.NULL_VAL, "null", line, column-3);
      }
      else if (lexeme.equals("int")) //check for int_val
      {
        return new Token(TokenType.INT_TYPE, "int", line, column-2);
      }
      else if (lexeme.equals("double")) //check for double_val
      {
        return new Token(TokenType.DOUBLE_TYPE, "double", line, column-5);
      }
      else if (lexeme.equals("bool")) //check for bool
      {
        return new Token(TokenType.BOOL_TYPE, "bool", line, column-3);
      }
      else if (lexeme.equals("void")) //check for void_val
      {
        return new Token(TokenType.VOID_TYPE, "void", line, column-3);
      }
      else if (lexeme.equals("char")) //check for bool
      {
        return new Token(TokenType.CHAR_TYPE, "char", line, column-3);
      }

      return new Token(TokenType.ID, lexeme, line, column - lexeme.length() + 1);
    }
    else if (Character.isDigit(ch)) // Numbers, 0s can be followed by a . and number or a space
    {
      if (ch == '0' && Character.isDigit(peek())) //Check for invalid numbers
      {
        error("leading zero in number", line, column);
      }
      lexeme = lexeme + ch;

      while (Character.isDigit(peek())) //Copy number
      {
        ch = read();
        lexeme = lexeme + ch;
      }

      if (peek() == '.') //Int or double
      {
        ch = read();
        lexeme = lexeme + ch;
        if (!Character.isDigit(peek())) //Error if writen wrong
        {
          error("missing digit after decimal", line, column+1);
        }
      }
      else // If int
      {
        return new Token(TokenType.INT_VAL, lexeme, line, column - lexeme.length() + 1);
      }

      while (Character.isDigit(peek())) // If double
      {
        ch = read();
        lexeme = lexeme + ch;
      }
      return new Token(TokenType.DOUBLE_VAL, lexeme, line, column - lexeme.length() + 1);
    }
    else //Unknown symbol error
    {
      error("unrecognized symbol \'" + ch + "\'", line, column);
    }

    return null;
  }
}
