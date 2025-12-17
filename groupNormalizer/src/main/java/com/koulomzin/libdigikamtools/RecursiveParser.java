/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import java.io.PrintStream;
import java.text.BreakIterator;
import java.util.Locale;

/**
 Parser for GroupNormalizer.
 <p>
 GroupNormalizer is a class for normalizing digikam image groups in <em>digikam4.db</em>.
 <p>Digkam <em>groups</em> are sets of
  closely related images (e.g. raw, tiff, jpg) grouped together as a single item for the
 purpose of tagging, rating, etc. The <em>leader</em> of a group is the representative image which is shown by digikam
 when the rest of the group's members are "hidden". Usually, these appear with "window dressing" around the thumbnail. While the group is hidden in this manner, any ratings or tags applied
 to the leader are propagated to all the members.  However, it is possible to change the ratings or tags individually,
 leading to inconsistencies within the group.  This leads to confusion and unexpected behaviors in filtering and searches.
 Additionally, Digikam does not always allow the user to determine which image (e.g. jpg vs tiff vs. raw) is to be
 the leader when a group is formed.  Depending on use cases, this can be an inconvenience.
<p>
   GroupNormalizer can change the leadership of groups and/or make the ratings and tags of all group members be the same.  It can:
</p>

 <ul>
 <li>modify which member of an image group is the group leader </li>
 <ul><li>The new leader can be choses by its extension.  A precedence is defined by a list of extensions
 provided on the command line, and the member with the highest precedence extension is made leader. </li>
 <li>The new leader can be chosen by its size relative to other members of the group, i.e. if it
 is the smallest or the largest member of the group.</li>
 <li>The new leader can be chosen by its age relative to other members of the group, i.e. if it
 is the oldest or newest member of the group.</li>
 </ul>
 <li>Make tags of all image within the group be the same</li>
 <ul>
   <li>The tags of all members can be made to be the same as the leader's tags.</li>
   <li>The tags of all members can be made to be the union of all the group's tags.</li>
   <li>The tags of all members can be made to be the intersection of all the group's tags</li>
 </ul>
 <li>Made ratings of all images within the group be the same:</li>
 <ul>
   <li>The ratings of all members can be set to be the same as the leader's rating</li>
   <li>The ratings of all members can be set to the lowest rating found in the group.</li>
   <li>The ratings of all members can be set to the highest rating found in the group</li>
 </ul>
 <li>The scope of these actions can be limited in several ways:</li>
 <ul>
   <li>Processed groups can be limited to those falling within a range of group sizes.</li>
   <li>Processing can be limited to only those groups which fall within a specified
   album or its subalbums.</li>
 </ul>
 </ul>


 <b>IMPORTANT NOTE:</b> GroupNormalizer changes ONLY database entries.  It DOES NOT change anything
 in the file system.  It is your responsibility to make Digikam write the changed attributes
 out to the image sidecars (or the image files).  Select all the modified images.  Then, in the main menu, select
 <em>Items</em> >  <em>write metadata to file</em>.  This can also be done under <em>album</em>
 and <em>tools</em> > <em>maintenance</em> > <em>sync data</em>.

 <p>
 <p> The general form for invoking {@link GroupNormalizer} is as follows:
  <p> java -jar {pathToJarFile}libDigikamTools.jar {arguments}
  <p>Some sample command line taken from junit tests are shown  below:
  <pre>
  java -jar groupNormalizer.jar c:/digikam4.db select size min=3 max=7
  java -jar groupNormalizer.jar c:/digikam4.db select size min=10
  java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets"
  java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets"  size max=2
  java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets/" size min=1 max=2
  java -jar groupNormalizer.jar c:/digikam4.db tag union
  java -jar groupNormalizer.jar c:/digikam4.db List
  java -jar groupNormalizer.jar c:/digikam4.db select album "/2025/2025_08_26/" tag intersection
  java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader size=smallest
  java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader age=newest
  java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader age=oldest
  java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader size=largest
  java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader "extension=.cr2,.xxx,.jpg"
  java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader "extension=.jpg,.cr2"
  java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets"/ rating leader
  java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test Targets"/ rating lowest
  java -jar groupNormalizer.jar c:/digikam4.db select size min=1 max=2 album /2006_09_06 - Test Targets/"
 </p>
 <p>
 More formally, <b>{@link RecursiveParser}</b>recognizes command line argumentd formatted according to the following BNF:
 <pre>
 <b>commandLine</b>   ::= <b>pathText</b> <b>sp</b> <i>select</i> <b>sp</b> <b>selectClauses</b> <b>sp</b> <b>actionClauses</b>
 <b>selectClauses</b> ::= <b>sizeClause</b>
                        | <b>albumClause</b>
                        | <b>sizeClause</b> <b>sp</b> <b>albumClause</b>
                        | <b>albumClause</b> <b>sp</b> <b>sizeClause</b>
 <b>sizeClause</b>    ::= <i>size</i> <b>sp</b> <b>groupSizeArgs</b>
 <b>groupSizeArgs</b> ::= <b>minClause</b>
                        | <b>maxClause</b>
                        | <b>minClause</b> <b>sp</b> <b>maxClause</b>
                        | <b>maxClause</b> <b>sp</b> <b>minClause</b>
 <b>minClause</b>     ::= <i>min=</i><b>digits</b>
 <b>maxClause</b>     ::= <i>max=</i><b>digits</b>
 <b>actionClauses</b> ::=<i>leaderSelectedBy</i> <b>sp</b> <b>leaderSelectClauses</b>
                        | <i>tagsUnifiedBy</i> <b>sp</b> <b>tagUnifyClause</b>
                        | <i>ratingsUnifiedBy</i> <b>sp</b> <b>ratingUnifyClause</b>
                        | <i>list</i>
 <b>leaderSelectClauses</b> ::= <b>byAgeClause</b>
                        |<b>bySizeClause</b>
                        |<b>byExtClause</b>
 <b>byAgeClause</b>   ::= <i>age=</i><b>ageArg</b>
 <b>ageArg</b>        ::= <i>oldest</i>
                        | <i>newest</i>
 <b>byExtClause</b>   ::= <i>extension=</i><b>pathText</b>
 <b>bySizeClause</b>  ::= <i>size=</i><b>relSizeArg</b>
 <b>relSizeArg</b>    ::= <i>largest</i>
                        | <i>smallest</i>
 <b>tagUnifyClause</b>::= <i>leader</i>
                        | <i>intersection</i>
                        | <i>union</i>
 <b>ratingUnifyClause</b>:==<i>leader</i>
                        | <i>highest</i>
                        | <i>lowest</i>
 <b>albumClause</b>   ::= <i>album=</i><b>pathText</b>
 <b>digits</b>        ::= <i>\d+</i>
 <b>pathText</b>      ::= <b>quotedText</b>|<b>spaceFreeText</b>
 <b>quotedText</b>    ::= <i>"[^"]*" | '[^']*'</i>
 <b>sp</b>            ::= <i>\s+</i>
 <b>spaceFreeText</b> ::= <i>\S+</i>
 * </pre>
 * Note that ALL <b>bold</b> items are non-terminals, while <i>italic</i> items are keywords
 * or terminal symbols.  Text/character patterns are defined as in perl reg-ex .

 * </pre>
 */
public class RecursiveParser
  { ParsedArguments parsedArgs = null;
    private static final String help =
    """
    GroupNormalizer is a class for normalizing digikam image groups in digikam4db.
    
    Digkam groups are sets of closely related images (e.g. raw, tiff, jpg) grouped together 
    as a single item for the purpose of tagging, rating, etc. The leader of a group is the 
    representative image which is shown by digikam when the rest of the group's members are 
    "hidden". Usually, these appear with "window dressing" around the thumbnail. While the group 
    is hidden in this manner, any ratings or tags applied to the leader are propagated to all the 
    members. However, it is possible to change the ratings or tags individually, leading to 
    inconsistencies within the group. This leads to confusion and unexpected behaviors in 
    filtering and searches. Additionally, Digikam does not always allow the user to determine 
    which image (e.g. jpg vs tiff vs. raw) is to be the leader when a group is formed. Depending on 
    use cases, this can be an inconvenience.
    
    GroupNormalizer can change the leadership of groups and/or make the ratings and tags of all 
    group members be the same. 
    It can:
      modify which member of an image group is the group leader
          The new leader can be choses by its extension. A precedence is defined by a list of 
          extensions provided on the command line, and the member with the highest precedence 
          extension is made leader.
          The new leader can be chosen by its size relative to other members of the group, i.e. 
          if it is the smallest or the largest member of the group.
          The new leader can be chosen by its age relative to other members of the group, i.e. 
          if it is the oldest or newest member of the group.
      Make tags of all image within the group be the same
          The tags of all members can be made to be the same as the leader's tags.
          The tags of all members can be made to be the union of all the group's tags.
          The tags of all members can be made to be the intersection of all the group's tags
      Made ratings of all images within the group be the same:
          The ratings of all members can be set to be the same as the leader's rating
          The ratings of all members can be set to the lowest rating found in the group.
          The ratings of all members can be set to the highest rating found in the group
    
    The scope of these actions can be limited in several ways:
      Processed groups can be limited to those falling within a range of group sizes.
      Processing can be limited to only those groups which fall within a specified album or 
      its subalbums.
    
    The general form for invoking GroupNormalizer is as follows:
      java -jar {pathToJarFile}libDigikamTools.jar {arguments}
    
    Some sample command line taken from junit tests are shown below:                                
     java -jar groupNormalizer.jar c:/digikam4.db select size min=3 max=7                            
     java -jar groupNormalizer.jar c:/digikam4.db select size min=10                                 
     java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test"                  
     java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test"  size max=2      
     java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test/" size min=1 max=2
     java -jar groupNormalizer.jar c:/digikam4.db tag union                                          
     java -jar groupNormalizer.jar c:/digikam4.db List                                               
     java -jar groupNormalizer.jar c:/digikam4.db select album "/2025/2025_08_26/" tag intersection  
     java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader size=smallest         
     java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader age=newest            
     java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader age=oldest            
     java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader size=largest          
     java -jar groupNormalizer.jar c:/digikam4.db select album "/just2" leader "extension=.jpg,.cr2" 
     java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test"/ rating leader   
     java -jar groupNormalizer.jar c:/digikam4.db select album "/2006_09_06 - Test"/ rating lowest   
     java -jar groupNormalizer.jar c:/digikam4.db select size min=1 max=2 album "/2006_09_06 - Test/" 
    
    
     More formally, RecursiveParserrecognizes command line argumentd formatted according to 
     the following BNF:
    
     commandLine   ::= pathText sp select sp selectClauses sp actionClauses
     selectClauses ::= sizeClause
                            | albumClause
                            | sizeClause sp albumClause
                            | albumClause sp sizeClause
     sizeClause    ::= size sp groupSizeArgs
     groupSizeArgs ::= minClause
                            | maxClause
                            | minClause sp maxClause
                            | maxClause sp minClause
     minClause     ::= min=digits
     maxClause     ::= max=digits
     actionClauses ::=leaderSelectedBy sp leaderSelectClauses
                            | tagsUnifiedBy sp tagUnifyClause
                            | ratingsUnifiedBy sp ratingUnifyClause
                            | list
     leaderSelectClauses ::= byAgeClause
                            |bySizeClause
                            |byExtClause
     byAgeClause   ::= age=ageArg
     ageArg        ::= oldest
                            | newest
     byExtClause   ::= extension=pathText
     bySizeClause  ::= size=relSizeArg
     relSizeArg    ::= largest
                            | smallest
     tagUnifyClause::= leader
                            | intersection
                            | union
     ratingUnifyClause:==leader
                            | highest
                            | lowest
     albumClause   ::= album=pathText
     digits        ::= \\d+
     pathText      ::= quotedText|spaceFreeText
     quotedText    ::= "[^"]*" | '[^']*'
     sp            ::= \\s+
     spaceFreeText ::= \\S+
    
    Note that ALL bold items are non-terminals, while italic items are keywords or terminal symbols. Text/character patterns are defined as in perl reg-ex .
  """;

    public static String help() {return help;}


    public static String wrapText(String text, int lineLength) {
      if (text == null) return "";
      StringBuilder sb = new StringBuilder();
      BreakIterator boundary = BreakIterator.getLineInstance(Locale.US);
      boundary.setText(text);

      int start = boundary.first();
      int end = boundary.next();
      int currentLineLength = 0;

      while (end != BreakIterator.DONE) {
        String word = text.substring(start, end);

        // If adding the word exceeds the limit, insert newline
        if (currentLineLength + word.length() > lineLength) {
          sb.append(System.lineSeparator());
          currentLineLength = 0;
        }

        sb.append(word);
        currentLineLength += word.length();
        start = end;
        end = boundary.next();
      }
      return sb.toString();
    }
    public ParsedArguments parse(String[] args)
      { return parsedArgs = new ParsedArguments(this, args) ;}
  

    Argll argll;


    class ActionClause
      { final Keyword[] actions = {Keyword.LEADER_SELECTED_BY,Keyword.TAGS_UNIFIED_BY,Keyword.LABELS_UNIFIED_BY};
        private LeaderSelectedByClause  leaderSelectedClause  = null;
        private TagsUnifiedByClause     tagsUnifiedByClause   = null;
        private RatingsUnifiedByClause  ratingsUnifiedByClause = null;
        private LabelsUnifiedByClause   labelsUnifiedByClause = null;
        private ListClause             listClause            = null;
        private CountClause             countClause           = null;
        public Keyword[]              getActions()
          {
            return actions;
          }
        public LeaderSelectedByClause getLeaderSelectedClause()
          { return leaderSelectedClause;
          }
        public TagsUnifiedByClause getTagsUnifiedByClause()
          { return tagsUnifiedByClause;
          }
        public RatingsUnifiedByClause getRatingsUnifiedByClause()
          { return ratingsUnifiedByClause;
          }
        public LabelsUnifiedByClause getLabelsUnifiedByClause()
          { return null;
          }
        public ListClause             getListClause()  {return listClause;}
        public CountClause            getCountClause()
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
                  {tagsUnifiedByClause = new TagsUnifiedByClause(Keyword.TAGS_UNIFIED_BY);}
                if (argll.matchesFirst(Keyword.RATINGS_UNIFIED_BY))
                  {ratingsUnifiedByClause = new RatingsUnifiedByClause(Keyword.RATINGS_UNIFIED_BY);}
                if (argll.matchesFirst(Keyword.LABELS_UNIFIED_BY))
                  {labelsUnifiedByClause = new LabelsUnifiedByClause(Keyword.LABELS_UNIFIED_BY);}
                if (argll.matchesFirst(Keyword.COUNT_GROUPS))
                  {countClause = new CountClause();}
                if (argll.matchesFirst(Keyword.LIST_GROUPS))
                  { listClause = new ListClause(); }
                if (! anActionIsDefined())
                  { output("WARNING: No Action Clause supplied:" + argll.toString());
                    break;
                  }
              }
          }
        public boolean anActionIsDefined()
          { return    leaderSelectedClause != null
                      || tagsUnifiedByClause != null
                      || ratingsUnifiedByClause != null
                      || labelsUnifiedByClause != null
                      || listClause != null
                      || countClause != null;
          }

        public String toString()
          { return "ActionClause:[["+leaderSelectedClause
                               +"], ["+tagsUnifiedByClause
                               +"], ["+ratingsUnifiedByClause
                               +"], ["+labelsUnifiedByClause
                               +"], ["+countClause
                               +"], ["+ listClause
                               +"]]";}
      }

    class ListClause
      { private final Keyword keyword = Keyword.LIST_GROUPS;
        public ListClause()
          { argll.require(Keyword.LIST_GROUPS).consume();
          }
        public String toString() {return "List Groups";}
      }
    class CountClause
      { private final Keyword keyword = Keyword.COUNT_GROUPS;
        public CountClause()
          { argll.require(keyword).consume();
          }
        public String toString() {return "Count Groups";}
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
            if (argll.matchesFirst(Keyword.LEADER_SELECTOR_BY_AGE))
              byAgeClause = new ByAgeClause();
            else if (argll.matchesFirst(Keyword.LEADER_SELECTOR_BY_SIZE))
              bySizeClause = new ByGroupSizeClause();
            else if (argll.matchesFirst(Keyword.LEADER_SELECTOR_BY_EXTENSION))
                byExtClause = new ByExtClause();
            else
              { throw new IllegalArgumentException("'" +Keyword.LEADER_SELECTED_BY.text
                                                   +"' not followed by "
                                                   +Keyword.LEADER_SELECTOR_BY_AGE.text +" or "
                                                   +Keyword.LEADER_SELECTOR_BY_SIZE.text +" or "
                                                   +Keyword.LEADER_SELECTOR_BY_EXTENSION.text
                                                   +"\n"+ argll);
              }
          }
        public String toString()
          { return Keyword.LEADER_SELECTED_BY.text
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
        private final Keyword keyword =Keyword.LEADER_SELECTOR_BY_AGE;
        private final Keyword byAge;
        public ByAgeClause()
          { String[] parts = argll.require(Keyword.LEADER_SELECTOR_BY_AGE).consume().split("=");
            if (parts[1].startsWith(Keyword.LEADER_SELECTOR_BY_AGE_OLDEST.prefix))
              byAge = Keyword.LEADER_SELECTOR_BY_AGE_OLDEST;
            else
            if (parts[1].startsWith(Keyword.LEADER_SELECTOR_BY_AGE_NEWEST.prefix))
              byAge = Keyword.LEADER_SELECTOR_BY_AGE_NEWEST;
            else
              throw new IllegalArgumentException( parts[1] + "is not one of "
                                                  +Keyword.LEADER_SELECTOR_BY_AGE_OLDEST.text
                                                 +" or "+Keyword.LEADER_SELECTOR_BY_AGE_NEWEST.text
                                                 +"\n"+argll);
          }
        public String toString()
          { return keyword.text +"="+byAge.text; }
      }


    /**
     * Class holds paramteters for selecting groups by size.
     */
    class ByGroupSizeClause //for selecting groups.
      { private final Keyword keyword=Keyword.LEADER_SELECTOR_BY_SIZE;
        public Keyword getBySize()
          { return bySize;
          }
        public Keyword getKeyword()
          {
            return keyword;
          }
        private final Keyword bySize ;
        public ByGroupSizeClause()
          { String[] parts = argll.require(Keyword.LEADER_SELECTOR_BY_SIZE).consume().split("=");
            if (parts.length < 2)
              throw new IllegalArgumentException("Size without =xxxx");
            if (parts[1].startsWith(Keyword.LEADER_SELECTOR_BY_SIZE_LARGEST.prefix))
              bySize = Keyword.LEADER_SELECTOR_BY_SIZE_LARGEST;
            else if (parts[1].startsWith(Keyword.LEADER_SELECTOR_BY_SIZE_SMALLEST.prefix))
              bySize = Keyword.LEADER_SELECTOR_BY_SIZE_SMALLEST;
            else
              throw new IllegalArgumentException(parts[1] + "is not one of "
                                                 + Keyword.LEADER_SELECTOR_BY_SIZE_LARGEST.text
                                                 + " or " + Keyword.LEADER_SELECTOR_BY_SIZE_SMALLEST.text
                                                 + "\n" + argll);
          }
        public String toString()
          { return keyword.text +"="+bySize.text; }
      }
    class ByExtClause
      { final Keyword keyword=Keyword.LEADER_SELECTOR_BY_EXTENSION;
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
          { return keyword.text +"= '" + extensions + "'"; }

      }
    class TagsUnifiedByClause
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
        public TagsUnifiedByClause(Keyword keyword)
          { this.keyword = keyword;
            argll.require(keyword).consume();
            String arg = argll.require(1).getFirst();
            if (arg.startsWith(Keyword.TAGS_UNIFIED_BY_LEADER.prefix))
              unifiedBy = Keyword.TAGS_UNIFIED_BY_LEADER;
            else
            if (arg.startsWith(Keyword.TAG_UNIFIED_BY_INTERSECTION.prefix))
              unifiedBy = Keyword.TAG_UNIFIED_BY_INTERSECTION;
            else
            if (arg.startsWith(Keyword.TAGS_UNIFIED_BY_UNION.prefix))
              unifiedBy = Keyword.TAGS_UNIFIED_BY_UNION;

            else
              throw new IllegalArgumentException( arg + " is not one of "
                                                  +Keyword.RATINGS_UNIFIED_BY_LEADER.text
                                                  +" or "+Keyword.TAG_UNIFIED_BY_INTERSECTION.text
                                                  +" or "+Keyword.TAGS_UNIFIED_BY_UNION.text
                                                  +"\n"+argll);
            argll.consume();
          }
        public String toString()
          { return keyword.text +"="+unifiedBy.text; }

      }

    class RatingsUnifiedByClause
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
        public RatingsUnifiedByClause(Keyword keyword)
          { this.keyword = keyword;
            argll.require(keyword).consume();
            String arg = argll.require(1).getFirst();
            if (arg.startsWith(Keyword.RATINGS_UNIFIED_BY_LEADER.prefix))
              unifiedBy = Keyword.RATINGS_UNIFIED_BY_LEADER;
            else
            if (arg.startsWith(Keyword.RATINGS_UNIFIED_BY_LOWEST.prefix))
              unifiedBy = Keyword.RATINGS_UNIFIED_BY_LOWEST;
            else
            if (arg.startsWith(Keyword.RATINGS_UNIFIED_BY_HIGHEST.prefix))
              unifiedBy = Keyword.RATINGS_UNIFIED_BY_HIGHEST;

            else
              throw new IllegalArgumentException( arg + " is not one of "
                                                  +Keyword.RATINGS_UNIFIED_BY_LEADER.text
                                                  +" or "+Keyword.TAG_UNIFIED_BY_INTERSECTION.text
                                                  +" or "+Keyword.TAGS_UNIFIED_BY_UNION.text
                                                  +"\n"+argll);
            argll.consume();
          }

        public String toString()
          { return keyword.text +"="+unifiedBy.text; }

      }

    class LabelsUnifiedByClause
      { private final  Keyword keyword;
        private final Keyword unifiedBy;
        public Keyword getUnifiedBy()
          {
            return unifiedBy;
          }
        public Keyword getKeyword()
          {
            return keyword;
          }
        public LabelsUnifiedByClause(Keyword keyword)
          { this.keyword = keyword;
            argll.require(keyword).consume();
            unifiedBy = null;
            //String arg = argll.require(1).getFirst();
            //            if (arg.startsWith(Keyword.LEADER_RATING_UNIFIER.prefix))
            //              unifiedBy = Keyword.LEADER_RATING_UNIFIER;
            //            else
            //            if (arg.startsWith(Keyword.INTERSECTION_RATING_UNIFIER.prefix))
            //              unifiedBy = Keyword.INTERSECTION_RATING_UNIFIER;
            //            else
            //            if (arg.startsWith(Keyword.UNION_RATING_UNIFIER.prefix))
            //              unifiedBy = Keyword.UNION_RATING_UNIFIER;
            //
            //            else
            //              throw new IllegalArgumentException( arg + " is not one of "
            //                                                  +Keyword.LEADER_RATING_UNIFIER.text
            //                                                  +" or "+Keyword
            //                                                  .INTERSECTION_RATING_UNIFIER.text
            //                                                  +" or "+Keyword
            //                                                  .UNION_RATING_UNIFIER.text
            //                                                  +"\n"+argll);
            //            argll.consume();
          }

        public String toString()
          { return keyword.text +"="+unifiedBy.text; }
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
          { return keyword.text +": ["+sizeClause+" , "+albumClause+"]";}
        /**
         * on entry, "select" is first in argll.  following it can be 'size' or 'album'.
         * consumes 'select' and 'size' or 'album'
         */
        public SelectGroupsClause()
          { argll.require(Keyword.SELECT).consume();//validate keyword & consume it
            argll.require(1); //Must have at least one of Size or Album
            if (argll.matchesFirst(Keyword.GROUP_SELECTOR_BY_SIZE))//
              {sizeClause = new SizeClause();}
            if (argll.matchesFirst(Keyword.GROUP_SELECTOR_BY_ALBUM))
              {albumClause = new AlbumClause();}
            if (argll.matchesFirst(Keyword.GROUP_SELECTOR_BY_SIZE))
              { if (sizeClause != null)
                  throw new IllegalArgumentException("only one size clause is allowed");
                sizeClause = new SizeClause();
              }
          }
      }

    class AlbumClause
      { private  String  path = "";
        private  Keyword keyword = Keyword.GROUP_SELECTOR_BY_ALBUM;
        public String getPath() { return path;}
        public Keyword getKeyword() { return keyword;}
        AlbumClause()
          { argll.require(Keyword.GROUP_SELECTOR_BY_ALBUM).consume();
            path = argll.consume();
            //conditions the string for some odd cases in MINGW
            if (path.startsWith("//"))
              path = path.substring(1);
            if (path.endsWith("/"))
              path = path.substring(0,path.length()-1);
             output("parsed path = "+path);
          }
        AlbumClause(String s)    {path = s;}
        public String toString()
          { return keyword.text +": ["+path+"] ";}
      }
    class SizeClause
      { int min = 0;
        int max = Integer.MAX_VALUE;
        RangeInt range = new RangeInt(min,max);
        /** Expects 'size' to be first in argll. can be followed by min=nnn or max=nnn in any order.
         *
         */
        SizeClause()
          { argll.require(Keyword.GROUP_SELECTOR_BY_SIZE).consume();
            argll.require(1);
             // since there may be one or 2, this trick will get them all since they
            // are distinguished by the prefix Min or Max
            if (argll.matchesFirst(Keyword.GROUP_SELECTOR_BY_SIZE_MIN))
              { String[] parts = argll.consume().split("=");
                min=Integer.parseInt(parts[1]);
              }
            if (argll.matchesFirst(Keyword.GROUP_SELECTOR_BY_SIZE_MAX))
              { String[] parts = argll.consume().split("=");
                max=Integer.parseInt(parts[1]);
              }
            //this one could overwrite the first.  Tough shit.
            if (argll.matchesFirst(Keyword.GROUP_SELECTOR_BY_SIZE_MIN))
              { String[] parts = argll.consume().split("=");
                min=Integer.parseInt(parts[1]);
              }
            range = new RangeInt(min,max);
          }
        final Keyword keyword = Keyword.LEADER_SELECTOR_BY_SIZE;

        public RangeInt getRangeInt() {return range;}

        public String toString() {return String.format("%s: [min=%d,max=%d]",
                                                       keyword.text, min, max);}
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
