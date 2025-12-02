package com.koulomzin.libdigikamtools;

import java.io.PrintStream;

public class RecursiveParser
  { ParsedArguments parsedArgs = null;

    public ParsedArguments parse(String[] args)
      { return parsedArgs = new ParsedArguments(this, args) ;}
  

    Argll argll;


    class ActionClause
      { final Keyword[] actions = {Keyword.LEADER_SELECTED_BY,Keyword.TAGS_UNIFIED_BY,Keyword.LABELS_UNIFIED_BY};
        private LeaderSelectedByClause  leaderSelectedClause  = null;
        private UnifiedByClause         tagsUnifiedByClause   = null;
        private UnifiedByClause         labelsSelecedByClause = null;
        private NoneClause              noneClause  = null;
        private CountClause             countClause = null;
        public Keyword[] getActions()
          {
            return actions;
          }
        public LeaderSelectedByClause getLeaderSelectedClause()
          {
            return leaderSelectedClause;
          }
        public UnifiedByClause getTagsUnifiedByClause()
          {
            return tagsUnifiedByClause;
          }
        public UnifiedByClause getLabelsSelecedByClause()
          {
            return labelsSelecedByClause;
          }
        public NoneClause getNoneClause()
          {
            return noneClause;
          }
        public CountClause getCountClause()
          {
            return countClause;
          }
         /**
         * Dispatches among the possible actions clauses. consumes nothing on its own behalf
         * This code would allow multiple actions....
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
                if (argll.matchesFirst(Keyword.COUNT_ACTION))
                  {countClause = new CountClause();}
                if (argll.matchesFirst(Keyword.NONE)) //none cancels all actions
                  { noneClause = null;// want explicit "none" to behave just like null action clause.
                    leaderSelectedClause = null;
                    tagsUnifiedByClause = null;
                    labelsSelecedByClause = null;
                    return;}
                 if (! anActionIsDefined())
                  output("WARNING: No Action Clause supplied:"+argll.toString());
              }
          }
        public boolean anActionIsDefined()
          { return    leaderSelectedClause != null
                      || tagsUnifiedByClause != null
                      || labelsSelecedByClause != null
                      || noneClause != null
                      || countClause != null;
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
      { private final Keyword keyword = Keyword.COUNT_ACTION;
        public CountClause()
          { argll.require(keyword).consume();
          }
        public String toString() {return "Count ";}
      }
    class LeaderSelectedByClause
      {
        public ByAgeClause getByAgeClause() { return byAgeClause;}
        public ByGroupSizeClause getBySizeClause() { return bySizeClause;}
        public ByExtClause getByExtClause() { return byExtClause;}
        private ByAgeClause       byAgeClause  = null;
        private ByGroupSizeClause bySizeClause = null;
        private ByExtClause       byExtClause  = null;

        public LeaderSelectedByClause()
          { argll.require(Keyword.LEADER_SELECTED_BY).consume();
            // only one of the clauses is allowed
            if (argll.matchesFirst(Keyword.AGE_LEADER_SELECTOR))
              byAgeClause = new ByAgeClause();
            else if (argll.matchesFirst(Keyword.SIZE_LEADER_SELECTOR))
              bySizeClause = new ByGroupSizeClause();
            else if (argll.matchesFirst(Keyword.EXTENSION_LEADER_SELECTOR))
                byExtClause = new ByExtClause();
            else
              { throw new IllegalArgumentException("'" +Keyword.LEADER_SELECTED_BY.keywordText
                                                   +"' not followed by "
                                                   +Keyword.AGE_LEADER_SELECTOR.keywordText+" or "
                                                   +Keyword.SIZE_LEADER_SELECTOR.keywordText+" or "
                                                   +Keyword.EXTENSION_LEADER_SELECTOR.keywordText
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
      {
        public Keyword getKeyword()
          {
            return keyword;
          }
        public Keyword getByAge()
          {
            return byAge;
          }
        private final Keyword keyword =Keyword.AGE_LEADER_SELECTOR;
        private final Keyword byAge;
        public ByAgeClause()
          { String[] parts = argll.require(Keyword.AGE_LEADER_SELECTOR).consume().split("=");
            if (parts[1].startsWith(Keyword.OLDEST_LEADER_SELECTOR.uniquePrefix))
              byAge = Keyword.OLDEST_LEADER_SELECTOR;
            else
            if (parts[1].startsWith(Keyword.NEWEST_LEADER_SELECTOR.uniquePrefix))
              byAge = Keyword.NEWEST_LEADER_SELECTOR;
            else
              throw new IllegalArgumentException( parts[1] + "is not one of "
                                                  +Keyword.OLDEST_LEADER_SELECTOR.keywordText
                                                 +" or "+Keyword.NEWEST_LEADER_SELECTOR.keywordText
                                                 +"\n"+argll);
          }
        public String toString()
          { return keyword.keywordText  +"="+byAge.keywordText; }
      }


    /**
     * Class holds paramteters for selecting groups by size.
     */
    class ByGroupSizeClause //for selecting groups.
      { private final Keyword keyword=Keyword.SIZE_LEADER_SELECTOR;
        public Keyword getBySize()
          { return bySize;
          }
        public Keyword getKeyword()
          {
            return keyword;
          }
        private final Keyword bySize ;
        public ByGroupSizeClause()
          { String[] parts = argll.require(Keyword.SIZE_LEADER_SELECTOR).consume().split("=");
            if (parts.length < 2)
              throw new IllegalArgumentException("Size without =xxxx");
            if (parts[1].startsWith(Keyword.LARGEST_LEADER_SELECTOR.uniquePrefix))
              bySize = Keyword.LARGEST_LEADER_SELECTOR;
            else if (parts[1].startsWith(Keyword.SMALLEST_LEADER_SELECTOR.uniquePrefix))
              bySize = Keyword.SMALLEST_LEADER_SELECTOR;
            else
              throw new IllegalArgumentException(parts[1] + "is not one of "
                                                 + Keyword.LARGEST_LEADER_SELECTOR.keywordText
                                                 + " or " + Keyword.SMALLEST_LEADER_SELECTOR.keywordText
                                                 + "\n" + argll);
          }
        public String toString()
          { return keyword.keywordText  +"="+bySize.keywordText; }
      }
    class ByExtClause
      { final Keyword keyword=Keyword.EXTENSION_LEADER_SELECTOR;
        public String getExtensions()
          {
            return extensions;
          }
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
        public Keyword getUnifiedBy()
          {
            return unifiedBy;
          }
        public Keyword getKeyword()
          {
            return keyword;
          }
        public UnifiedByClause(Keyword keyword)
          { this.keyword = keyword;
            argll.require(keyword).consume();
            String arg = argll.require(1).getFirst();
            if (arg.startsWith(Keyword.LEADER_TAG_UNIFIER.uniquePrefix))
              unifiedBy = Keyword.LEADER_TAG_UNIFIER;
            else
            if (arg.startsWith(Keyword.INTERSECTION_UNIFIER.uniquePrefix))
              unifiedBy = Keyword.INTERSECTION_UNIFIER;
            else
            if (arg.startsWith(Keyword.UNION_UNIFIER.uniquePrefix))
              unifiedBy = Keyword.UNION_UNIFIER;
            else
              throw new IllegalArgumentException( arg + " is not one of "
                                                  +Keyword.LEADER_TAG_UNIFIER.keywordText
                                                  +" or "+Keyword.INTERSECTION_UNIFIER.keywordText
                                                  +" or "+Keyword.UNION_UNIFIER.keywordText
                                                  +"\n"+argll);
            argll.consume();
          }
        public String toString()
          { return keyword.keywordText  +"="+unifiedBy.keywordText; }

      }

    public class SelectGroupsClause
      { final Keyword keyword = Keyword.SELECT;
        private SizeClause  sizeClause = null;
        public SizeClause getSizeClause()
          {
            return sizeClause;
          }
        public AlbumClause getAlbumClause()

          {
            return albumClause;
          }
        private AlbumClause albumClause = new AlbumClause("");

        public String toString()
          { return keyword.keywordText+": ["+sizeClause+" , "+albumClause+"]";}
        /**
         * on entry, "select" is first in argll.  following it can be 'size' or 'album'.
         * consumes 'select' and 'size' or 'album'
         */
        public SelectGroupsClause()
          { argll.require(Keyword.SELECT).consume();//validate keyword & consume it
            argll.require(1); //Must have at least one of Size or Album
            if (argll.matchesFirst(Keyword.SIZE_GROUP_SELECTOR))//
              {sizeClause = new SizeClause();}
            if (argll.matchesFirst(Keyword.ALBUM_FILTER))
              {albumClause = new AlbumClause();}
            if (argll.matchesFirst(Keyword.SIZE_GROUP_SELECTOR))
              { if (sizeClause != null)
                  throw new IllegalArgumentException("only one size clause is allowed");
                sizeClause = new SizeClause();
              }
          }
      }

    class AlbumClause
      { private  String  path = "";
        private  Keyword keyword = Keyword.ALBUM_FILTER;
        public String getPath() { return path;}
        public Keyword getKeyword() { return keyword;}
        AlbumClause()
          { argll.require(Keyword.ALBUM_FILTER).consume();
            path = argll.consume();
          }
        AlbumClause(String s)    {path = s;}
        public String toString()
          { return keyword.keywordText+": ["+path+"] ";}
      }
    class SizeClause
      { int min = 0;
        int max = Integer.MAX_VALUE;
        RangeInt range = new RangeInt(min,max);
        /** Expects 'size' to be first in argll. can be followed by min=nnn or max=nnn in any order.
         *
         */
        SizeClause()
          { argll.require(Keyword.SIZE_GROUP_SELECTOR).consume();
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
            range = new RangeInt(min,max);
          }
        final Keyword keyword = Keyword.SIZE_LEADER_SELECTOR;

        public RangeInt getRangeInt() {return range;}

        public String toString() {return String.format("%s: [min=%d,max=%d]",
                                        keyword.keywordText,min,max);}
      }
    /**
     * Helper method to check if the code is being run by a JUnit test.
     *
     * @return true if running under JUnit, false otherwise.
     */


   public void main(String[] args)
      { ParsedArguments cmd = new ParsedArguments(this, args);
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
