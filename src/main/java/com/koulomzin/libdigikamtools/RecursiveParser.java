package com.koulomzin.libdigikamtools;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.LinkedList;

public class RecursiveParser
  { Command cmd = null;

    Command parse(String[] args) { return cmd = new Command(args) ;}
    enum Keyword
      {
        SELECT(           "select",       "sel"),
        LEADER_SELECTED_BY(   "leaderelectedby", "lea"), // extension, age, size
        TAGS_UNIFIED_BY(   "tagsunifiedby", "tag"),//leader, intersection, union
        LABELS_UNIFIED_BY("labelsunifiedby","lab"),//leader, intersection, union
        SIZE(       "size",         "siz"),
        MIN(        "minimum",      "min"),
        MAX(        "maximum",      "max"),
        OLDEST(     "oldest",       "old"),
        SMALLEST(   "smallest",     "sma"),
        LARGEST(    "largest",      "lar"),
        NEWEST(     "newest",       "new"),
        COUNT(      "count",        "cou"),
        AGE(        "age",          "age"),
        EXTENSION(  "extension",    "ext"),
        LEADER_TAGS("leadertags",   "lea"),
        INTERSECTION("intersection","int"),
        UNION(       "union",        "uni"),
        ALBUM(      "album",          "alb"),
        NONE(       "none",           "non")
        ;
        boolean matches(String value)
          { if (value == null || value.isEmpty())
              throw new IllegalArgumentException("expected "+keywordText+"  is null or empty");
            String lcValue = value.toLowerCase();
            return (lcValue.startsWith(uniquePrefix));
          }
        private final String keywordText, uniquePrefix;
        Keyword(String keywordText,String uniquePrefix)
          { this.keywordText = keywordText;
            this.uniquePrefix = uniquePrefix;
          }
      }


    /**
     * Encapsulates the argument list.
     * Provides operations on the arglist used during parsing.
     */
    static class Argll
      { private final LinkedList<String> argList;
        private final LinkedList<String> consumed = new LinkedList<>();
        Argll(String[] args)
          {this.argList =  new LinkedList<>(Arrays.asList(args));
          }
        String getFirst()
          { if (!argList.isEmpty())
              return argList.getFirst();
            else
              return null;
           }
        Argll require(Keyword keyword)
          { if (argList.isEmpty())
            { System.err.println(this);
              throw new IllegalArgumentException("Expecting " + keyword + " but arg list is empty");
            }
            if (!keyword.matches(argList.getFirst()))
              { System.err.println(this);
                throw new IllegalArgumentException("Expecting "+keyword.keywordText+" but got '" + argList.getFirst() + "'");
              }
            return this;
          }
        boolean matchesFirst(Keyword keyword)
          { if (argList.isEmpty()) return false;
            return keyword.matches(argList.getFirst());
          }
        Argll require(int n)
          { if (argList.size() < n)
              throw new IllegalArgumentException("Argll does not contain the required "+n+" items");
            return this;
          }
        Argll require(int n, String msg)
          { if (argList.size() < n)
              throw new IllegalArgumentException("Argll does not contain the required "+n+" items: "+msg);
            return this;

          }
        String consume()
          { String token;
            require(1);
            consumed.add(token= argList.removeFirst());
            return token;
          }
        boolean isEmpty() {return argList.isEmpty();}
        boolean isNotEmpty() {return !argList.isEmpty();}

        public String toString()
          {return "<"+consumed + ">^<" + argList +">";


          }
      }

    Argll argll;
     class Command
      { private  String[] args = null;
        private  SelectClause selectClause = null;
        private  ActionClause actionClause = null;

        private  String dbPath = null;

        Command(String[] args)
          { this.args = args;
            argll =  new Argll(args);
            dbPath = argll.consume();

            if (argll.matchesFirst(Keyword.SELECT))
              selectClause = new SelectClause();
            actionClause = new ActionClause();

          }
        SelectClause getSelectClause() { return selectClause; }
        ActionClause getActionClause() { return actionClause; }
        String getDbPath() { return dbPath; }

        public String toString() {return "Command: "+ Arrays.toString(args) +" evaluates to:\n"
                                           +"Command:[dbPath='"+dbPath+"'"
                                           +",  ["+selectClause
                                           +"] , ["+actionClause
                                           +"]]";
                                  }
      }



    class ActionClause
      { final Keyword[] actions = {Keyword.LEADER_SELECTED_BY,Keyword.TAGS_UNIFIED_BY,Keyword.LABELS_UNIFIED_BY};
        private LeaderSelectedByClause  leaderSelectedClause  = null;
        private UnifiedByClause         tagsUnifiedByClause   = null;
        private UnifiedByClause         labelsSelecedByClause = null;
        private NoneClause              noneClause = null;
        private CountClause              countClause = null;
        /**
         * Dispatches among the possible actions clauses. consumes nothing on its own behalf
         */
        public ActionClause()
          { //argll.require(1, "action Clause");//todo: see what happens if I allow no action here.
            while (argll.isNotEmpty())
              { if (argll.matchesFirst(Keyword.LEADER_SELECTED_BY))
                  {leaderSelectedClause = new LeaderSelectedByClause();}
                if (argll.matchesFirst(Keyword.TAGS_UNIFIED_BY))
                  {tagsUnifiedByClause = new UnifiedByClause(Keyword.TAGS_UNIFIED_BY);}
                if (argll.matchesFirst(Keyword.LABELS_UNIFIED_BY))
                  {labelsSelecedByClause = new UnifiedByClause(Keyword.LABELS_UNIFIED_BY);}
                if (argll.matchesFirst(Keyword.NONE))
                  {noneClause = new NoneClause();}
                if (argll.matchesFirst(Keyword.COUNT))
                  {countClause = new CountClause();}
              }
          }

        public String toString()
          { return "ActionClause:[["+leaderSelectedClause
                               +"], ["+tagsUnifiedByClause
                               +"], ["+labelsSelecedByClause
                               +"], ["+countClause
                               +"], ["+noneClause
                               +"]]";}
      }

    class NoneClause
      { private final Keyword keyword = Keyword.NONE;
        public NoneClause()
          { argll.require(Keyword.NONE).consume();
          }
        public String toString() {return "No Action";}
      }
    class CountClause
      { private final Keyword keyword = Keyword.COUNT;
        public CountClause()
          { argll.require(keyword).consume();
          }
        public String toString() {return "Count ";}
      }
    class LeaderSelectedByClause
      {
        public ByAgeClause getByAgeClause() { return byAgeClause;}
        public BySizeClause getBySizeClause() { return bySizeClause;}
        public ByExtClause getByExtClause() { return byExtClause;}
        private  ByAgeClause  byAgeClause = null;
        private  BySizeClause bySizeClause = null;
        private  ByExtClause  byExtClause = null;

        public LeaderSelectedByClause()
          { argll.require(Keyword.LEADER_SELECTED_BY).consume();
            // only one of the clauses is allowed
            if (argll.matchesFirst(Keyword.AGE))
              byAgeClause = new ByAgeClause();
            else if (argll.matchesFirst(Keyword.SIZE))
              bySizeClause = new BySizeClause();
            else if (argll.matchesFirst(Keyword.EXTENSION))
                byExtClause = new ByExtClause();
            else
              { throw new IllegalArgumentException("'" +Keyword.LEADER_SELECTED_BY.keywordText
                                                   +"' not followed by "
                                                   +Keyword.AGE.keywordText+" or "
                                                   +Keyword.SIZE.keywordText+" or "
                                                   +Keyword.EXTENSION.keywordText
                                                   +"\n"+ argll);
              }
          }
        public String toString()
          { return Keyword.LEADER_SELECTED_BY.keywordText
                          +"= [["+ byAgeClause+"]"
                          + "["+bySizeClause+"]"
                          + "["+byExtClause+"]]";

          }
      }
    class ByAgeClause
      { private final Keyword keyword=Keyword.AGE;
        private final Keyword byAge;
        public ByAgeClause()
          { String[] parts = argll.require(Keyword.AGE).consume().split("=");
            if (parts[1].startsWith(Keyword.OLDEST.uniquePrefix))
              byAge = Keyword.OLDEST;
            else
            if (parts[1].startsWith(Keyword.NEWEST.uniquePrefix))
              byAge = Keyword.NEWEST;
            else
              throw new IllegalArgumentException( parts[1] + "is not one of "
                                                  +Keyword.OLDEST.keywordText
                                                 +" or "+Keyword.NEWEST.keywordText
                                                 +"\n"+argll);
          }
        public String toString()
          { return keyword.keywordText  +"="+byAge.keywordText; }
      }
    class BySizeClause
      { private final Keyword keyword=Keyword.SIZE;
        private final Keyword bySize ;
        public BySizeClause()
          { String[] parts = argll.require(Keyword.SIZE).consume().split("=");
            if (parts[1].startsWith(Keyword.LARGEST.uniquePrefix))
              bySize = Keyword.LARGEST;
            else if (parts[1].startsWith(Keyword.SMALLEST.uniquePrefix))
              bySize = Keyword.SMALLEST;
            else
              throw new IllegalArgumentException(parts[1] + "is not one of "
                                                 + Keyword.LARGEST.keywordText
                                                 + " or " + Keyword.SMALLEST.keywordText
                                                 + "\n" + argll);
          }
        public String toString()
          { return keyword.keywordText  +"="+bySize.keywordText; }
      }
    class ByExtClause
      { private final Keyword keyword=Keyword.EXTENSION;
        private final String extensions;
        public ByExtClause()
          { String[] parts = argll.require(keyword).consume().split("=");
            extensions = parts[1];
          }
        public String toString()
          { return keyword.keywordText  +"= '" + extensions + "'"; }

      }
    class UnifiedByClause
      { private final  Keyword keyword;
        private final Keyword unifiedBy ;
        public UnifiedByClause(Keyword keyword)
          { this.keyword = keyword;
            argll.require(keyword).consume();
            String arg = argll.require(1).getFirst();
            if (arg.startsWith(Keyword.LEADER_TAGS.uniquePrefix))
              unifiedBy = Keyword.LEADER_TAGS;
            else
            if (arg.startsWith(Keyword.INTERSECTION.uniquePrefix))
              unifiedBy = Keyword.INTERSECTION ;
            else
            if (arg.startsWith(Keyword.UNION.uniquePrefix))
              unifiedBy = Keyword.UNION ;
            else
              throw new IllegalArgumentException( arg + " is not one of "
                                                  +Keyword.LEADER_TAGS.keywordText
                                                  +" or "+Keyword.INTERSECTION.keywordText
                                                  +" or "+Keyword.UNION.keywordText
                                                  +"\n"+argll);
            argll.consume();
          }
        public String toString()
          { return keyword.keywordText  +"="+unifiedBy.keywordText; }

      }

    class SelectClause
      { final Keyword keyword = Keyword.SELECT;
        private SizeClause  sizeClause = null;
        private AlbumClause albumClause = null;

        public String toString()
          { return keyword.keywordText+": ["+sizeClause+" , "+albumClause+"]";}
        /**
         * on entry, "select" is first in argll.  following it can be 'size' or 'album'.
         * consumes 'select' and 'size' or 'album'
         */
        SelectClause()
          { argll.require(Keyword.SELECT).consume();//validate keyword & consume it
            argll.require(1); //Must have at least one of Size or Album
            if (argll.matchesFirst(Keyword.SIZE))//
              {sizeClause = new SizeClause();}
            if (argll.matchesFirst(Keyword.ALBUM))
              {albumClause = new AlbumClause();}
            if (argll.matchesFirst(Keyword.SIZE))
              {
                if (sizeClause != null)
                  throw new IllegalArgumentException("only one size clause is allowed");
                sizeClause = new SizeClause();
              }
          }
      }

    class AlbumClause
      { String path=null;
        final Keyword keyword = Keyword.ALBUM;
        AlbumClause()
          { argll.require(Keyword.ALBUM).consume();
            path = argll.consume();
          }
        public String toString()
          { return keyword.keywordText+": ["+path+"] ";}
      }
    class SizeClause
      { int min = 0;
        int max = Integer.MAX_VALUE;
        /** Expects 'size' to be first in argll. can be followed by min=nnn or max=nnn in any order.
         *
         */
        SizeClause()
          { argll.require(Keyword.SIZE).consume();
            argll.require(1);
             // since there may be one or 2, this trick will get them all since they
            // are distinguished by the prefix Min or Max
            if (argll.matchesFirst(Keyword.MIN))
              { String[] parts = argll.consume().split("=");
                min=Integer.parseInt(parts[1]);
              }
            if (argll.matchesFirst(Keyword.MAX))
              { String[] parts = argll.consume().split("=");
                max=Integer.parseInt(parts[1]);
              }
            //this one could overwrite the first.  Tough shit.
            if (argll.matchesFirst(Keyword.MIN))
              { String[] parts = argll.consume().split("=");
                min=Integer.parseInt(parts[1]);
              }
          }
        final Keyword keyword = Keyword.SIZE;

        public String toString() {return String.format("%s: [min=%d,max=%d]",
                                        keyword.keywordText,min,max);}
      }
    /**
     * Helper method to check if the code is being run by a JUnit test.
     *
     * @return true if running under JUnit, false otherwise.
     */


   public void main(String[] args)
      { Command cmd = new Command(args);
        CONSOLE.println(cmd.toString());
      }



//////////////////////////////////////////////////////////////////////
/// suport for testing
///
//  private final       ByteArrayOutputStream outContent  = new ByteArrayOutputStream();
//  private static final PrintStream           originalOut = System.out;
//  private static final    PrintStream   originalErr = System.err;
  protected static void output(String text)
    { System.out.println(text);  //goes to Junit when under Junit, stdout otherwise.
      if (runningJunit)
        { CONSOLE.println(text); //Always goes to stdout
        }
    }
  private static final    PrintStream   CONSOLE = System.out;
  private static final boolean runningJunit = isJUnit5Test();

    protected  static boolean isJUnit5Test()
      { try
        { Class.forName("org.junit.jupiter.api.Test");
          return true;
        } catch (ClassNotFoundException e)
        { return false;
        }
      }

  }
