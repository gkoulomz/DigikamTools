package com.koulomzin.libdigikamtools;

import java.util.*;
import java.util.stream.Collectors;

// --- 1. The Parser Class (Public Entry Point) ---

public class CommandLineParser {

  private final List<String> args;
  private int pos = 0;

  public CommandLineParser(String[] args) {
    this.args = Arrays.asList(args);
  }

  public Command parse() {
    // 1. Path (First argument is always the path)
    String path = consumePath();

    // 2. Select Clauses
    consumeKeyword(Keyword.SELECT);
    List<SelectClause> filters = parseSelectClauses();

    // 3. Action Clauses
    ActionClause action = parseActionClause();

    return new Command(path, filters, action);
  }

  // --- Parsing Methods ---

  /**
   * parses and consumes all args of a select clause
   * @return
   */
  private List<SelectClause> parseSelectClauses() {
    List<SelectClause> clauses = new ArrayList<>();
    // Loop until we hit an Action keyword (leaderSelectedBy, tagsUnifiedBy, etc.)
    while (pos < args.size()) {
      Token t = peek();
      if (t.keyword() == Keyword.SIZE_FILTER) {
        clauses.add(parseSizeFilter());
      } else if (t.keyword() == Keyword.ALBUM) {
        clauses.add(parseAlbumFilter());
      } else {
        // Not a selection clause, stop.
        break;
      }
    }
    return clauses;
  }

  private SizeFilter parseSizeFilter() {
    consumeKeyword(Keyword.SIZE_FILTER); // Consumes "size:"
    Integer min = null;
    Integer max = null;

    // Expect min=, max=, or both
    while (pos < args.size()) {
      Token t = peek();
      if (t.keyword() == Keyword.MIN) {
        consume();
        min = Integer.parseInt(t.value());
      } else if (t.keyword() == Keyword.MAX) {
        consume();
        max = Integer.parseInt(t.value());
      } else {
        break; // Done with size args
      }
    }
    if (min == null && max == null) throw new IllegalArgumentException("Size clause must have min or max");
    return new SizeFilter(min, max);
  }

  private AlbumFilter parseAlbumFilter() {
    Token t = consumeKeyword(Keyword.ALBUM);
    return new AlbumFilter(t.value());
  }

  private ActionClause parseActionClause() {
    Token t = consume();
    if (t.keyword() == Keyword.LEADER_SELECTED_BY) {
      return new LeaderAction(parseLeaderStrategy());
    } else if (t.keyword() == Keyword.TAGS_UNIFIED_BY) {
      return new TagAction(parseTagMerge());
    } else if (t.keyword() == Keyword.LABELS_UNIFIED_BY) {
      return new LabelAction(parseTagMerge());
    }
    throw new IllegalArgumentException("Expected action keyword, found: " + t.keyword());
  }

  private LeaderStrategy parseLeaderStrategy() {
    Token t = consume();
    if (t.keyword() == Keyword.AGE) {
      return new AgeStrategy(t.value().toLowerCase().startsWith("old") ? AgeType.OLDEST : AgeType.NEWEST);
    } else if (t.keyword() == Keyword.SIZE_ACTION) {
      return new SizeStrategy(t.value().toLowerCase().startsWith("lar") ? SizeType.LARGEST : SizeType.SMALLEST);
    } else if (t.keyword() == Keyword.EXTENSION) {
      return new ExtensionStrategy(t.value());
    }
    throw new IllegalArgumentException("Unknown leader strategy");
  }

  private TagMergeType parseTagMerge() {
    Token t = consume();
    if (t.keyword() == Keyword.LEADER) return TagMergeType.LEADER;
    if (t.keyword() == Keyword.INTERSECTION) return TagMergeType.INTERSECTION;
    if (t.keyword() == Keyword.UNION) return TagMergeType.UNION;
    throw new IllegalArgumentException("Unknown tag merge type");
  }

  // --- Helpers ---

  private String consumePath() {
    // In this simple version, we assume the first arg is the path.
    if (pos >= args.size()) throw new IllegalArgumentException("Command must start with a path");
    return args.get(pos++);
  }

  private Token consumeKeyword(Keyword expected) {
    Token t = consume();
    if (t.keyword() != expected) {
      throw new IllegalArgumentException("Expected " + expected + " but found " + t.keyword());
    }
    return t;
  }

  private Token consume() {
    if (pos >= args.size()) throw new IllegalStateException("Unexpected end of arguments");
    return Keyword.match(args.get(pos++));
  }

  private Token peek() {
    if (pos >= args.size()) return new Token(null, null);
    return Keyword.match(args.get(pos));
  }

  // --- Main Test ---
  public static void main(String[] args) {
    // Example usage
    String[] testArgs = {
    "C:/Photos",
    "select",              // matches select
    "size:",              // matches size:
    "min=10",             // smallest allowe
    "tagsUnifiedBye",     // matches tagsUnifiedBy
    "leader"             // matches leader
    };

    try {
      CommandLineParser parser = new CommandLineParser(testArgs);
      Command cmd = parser.parse();

      System.out.println("Path: " + cmd.path());
      System.out.println("Filters: " + cmd.selection());
      System.out.println("Action: " + cmd.action());
    } catch (Exception e) {
      e.printStackTrace();
    }
  }
}

// --- 2. Lexer: Keywords & Smart Matching ---
enum Keyword {
  // Headers & Structure
  SELECT("select", false),

  // Filters (Note the colon)
  SIZE_FILTER("size:", false),
  ALBUM("album=", true),
  MIN("min=", true),
  MAX("max=", true),

  // Actions (Note the equals)
  LEADER_SELECTED_BY("leaderSelectedBy", false),
  TAGS_UNIFIED_BY("tagsUnifiedBy", false),
  LABELS_UNIFIED_BY("labelsUnifiedBy", false),

  // Action Parameters
  AGE("age=", true),
  SIZE_ACTION("size=", true),
  EXTENSION("extension=", true),

  // Enums / Values
  LEADER("leader", false),
  INTERSECTION("intersection", false),
  UNION("union", false),
  OLDEST("oldest", false),
  NEWEST("newest", false),
  LARGEST("largest", false),
  SMALLEST("smallest", false);

  final String text;
  final boolean expectsValue;

  Keyword(String text, boolean expectsValue) {
    this.text = text;
    this.expectsValue = expectsValue;
  }

  // Corrected "Smart Match" Logic
  static Token match(String arg) {
    // 1. Isolate the key part (e.g., "alb=" from "alb=Holiday")
    String search = arg;
    if (arg.contains("=")) {
      search = arg.substring(0, arg.indexOf("=") + 1);
    }

    // 2. Find keywords that start with this key part
    // Need 'effectively final' variable for lambda
    String finalSearch = search;
    List<Keyword> matches = Arrays.stream(values())
                            .filter(k -> k.text.startsWith(finalSearch))
                            .toList();

    if (matches.size() == 1) {
      Keyword k = matches.get(0);
      return new Token(k, extractValue(k, arg));
    } else if (matches.size() > 1) {
      // Handle ambiguity (e.g., "lead" matching LEADER and LEADER_SELECTED_BY)
      // If we have an exact match, prefer it.
      for (Keyword k : matches) {
        if (k.text.equals(finalSearch)) {
          return new Token(k, extractValue(k, arg));
        }
      }
      throw new IllegalArgumentException("Ambiguous argument: '" + arg + "' matches " + matches);
    } else {
      return new Token(null, arg);
    }
  }

  private static String extractValue(Keyword k, String arg) {
    if (k.expectsValue && arg.contains("=")) {
      return arg.substring(arg.indexOf("=") + 1);
    }
    return null;
  }
  public boolean matches(String first) {return false;}
}
record Token(Keyword keyword, String value) {}

// --- 3. AST: The Data Structures ---

// Root Result
record Command(String path, List<SelectClause> selection, ActionClause action) {}

// Selection Clauses
sealed interface SelectClause permits SizeFilter, AlbumFilter {}
record SizeFilter(Integer min, Integer max) implements SelectClause {}
record AlbumFilter(String albumName) implements SelectClause {}

// Action Clauses
sealed interface ActionClause permits LeaderAction, TagAction, LabelAction {}
record LeaderAction(LeaderStrategy strategy) implements ActionClause {}
record TagAction(TagMergeType mergeType) implements ActionClause {}
record LabelAction(TagMergeType mergeType) implements ActionClause {}

// Strategies & Enums
sealed interface LeaderStrategy permits AgeStrategy, SizeStrategy, ExtensionStrategy {}
record AgeStrategy(AgeType type) implements LeaderStrategy {}
record SizeStrategy(SizeType type) implements LeaderStrategy {}
record ExtensionStrategy(String extension) implements LeaderStrategy {}

enum TagMergeType { LEADER, INTERSECTION, UNION }
enum AgeType { OLDEST, NEWEST }
enum SizeType { LARGEST, SMALLEST }