package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.LinkedList;

import static com.koulomzin.libdigikamtools.GroupSelector.*;

/**
 * Parses command-line arguments to configure an action for the digikamTools library.
 * <p>
 * <h2>Command-line Structure</h2>
 * The arguments are expected to follow the general form:
 * <pre>{@code 'dbPath' 'action' [qualifier] [parameters...]}</pre>
 *
 * <h3>Argument Details</h3>
 * <ul>
 *     <li><b>{@code dbPath}</b>: The (required) path to a database file.</li>
 *     <li>
 *         <b>{@code action}</b>: A required keyword defining the main operation. It can be one of:
 *         <ul>
 *             <li>
 *                 <b>{@code select}</b>: Select allows the user to limit the scope of goups to consider.
 *                 Has one or both of the following qualifiers:
 *                 <ul>
 *                     <li>{@code size}: Allows the user to select only groups whose size is in the
 *                     specified range. The range is specified
 *                     by 1 or 2 parameters of the form {@code min=xxx} or
 *                     {@code max=yyy}.
 *                         If omitted, {@code min} defaults to <code>0</code>> and {@code max} defaults to
 *                         {@code Integer.MAX_VALUE}. This q
 *                         </li>
 *                     <li>{@code album}: Has a single string parameter which is a path to a
 *                     album (directory). Only groups which contain images in and below this point in the
 *                     tree will be considered..</li>
 *                 </ul>
 *             </li>
 *
 *
 *             <li>
 *                 <b>{@code groupLeaderSelector}</b>: Has one of the following qualifiers:
 *                 <ul>
 *                     <li>{@code age}:  Signifies that the group leader will be selected according to the
 *                     age of the image file.  Age must have one of the following two parameter:
 *                     <ul>
 *                        <li>{@code oldest}  The oldest image will be made the leader.  If more than one
 *                              image have the same date, any one of them could be selected.</li>
 *                        <li>{@code newest}.  The youngest image will be made the leader.  If more than one
 *                   image have the same date, any one of them could be selected.</li>
 *                    </ul>
 *                    In the case of several files with the same oldest/newest age, any one of them may be selected.
 *            </li>
 *            <li>{@code size}: Indicates that the leader will be chose according to the size of the
 *            image file.  The parameter requires either one of the following parameters:
 *            <ul>
 *                <li>{@code largest}: Indicates the the largest file will be chose as leader.  Ties are
 *                resolved arbitrarily.</li>
 *                <li>{@code smallest}: Indicates the the smallest file will be chose as leader.  Ties are</li>
 *                </ul>
 *            <li>{@code extension}: Indicates a file extension precedence for choosing the leader.
 *                      It requires a single string parameter containing a
 *                     comma-separated list of file extensions which defines the precedence.  Files having an extension which is earlier in the list
 *                     are preferred over those having an extension which is enumerated further to the right in the list. </li>
 *            </ul>
 *             <li><b>{@code tagSelector} NYI </b>: Indicates how to homogenize the tags of a group.
 *             Has one of three qualifiers:
 *             <ul>
 *               <li>{@code leader}: the tags of the leader will replace the tags of all the members.</li>
 *               <li>{@code intersection}: All members including the leader get only those tags which are
 *               common to all of them.</li>
 *               <lo>{@code union}: All members (including the leader) get every tag that any of them have.</li>
 *             </ul>
 *             <li><b>{@code labelSelector} NYI</b>: Has one of three qualifiers:
 *             <ul> <li>{@code leader}</li>,
 *             <li>{@code intersection} </li>,
 *             <li>{@code union}.</li>
 *             </ul>
 *         </ul>
 *     </li>
 * </ul>
 *
 * <h3>General Parsing Rules</h3>
 * <ul>
 *     <li><b>Abbreviations:</b> For all constant keywords (actions, qualifiers, parameters),
 *     abbreviations as short as 3 characters are allowed.
 *         (e.g., {@code "sel"} for {@code "select"}).</li>
 *     <li><b>Case-Insensitive:</b> All arguments are processed in a case-insensitive manner.</li>
 *     <li><b>Error Handling:</b> Missing required elements will cause an
 *     {@link IllegalArgumentException} to be thrown.</li>
 * </ul>
 *
 * <h3>Resulting Objects</h3>
 * A successful parse populates a corresponding data object, which can be retrieved with a getter.
 * <p><b>If a {@code groupLeaderSelector} expression is parsed:</b>
 * <pre>
 * qualifier == 'age' and parameter == 'oldest'    => setByAge(GroupLeaderSelector.MIN_MAX.MAX)
 * qualifier == 'age' and parameter == 'newest'    => setByAge(GroupLeaderSelector.MIN_MAX.MIN)
 * qualifier == 'size' and parameter == 'largest'  => setBySize(GroupLeaderSelector.MIN_MAX.MAX)
 * qualifier == 'size' and parameter == 'smallest' => setBySize(GroupLeaderSelector.MIN_MAX.MIN)
 * qualifier == 'extension'                        => setByExtension('parameter')</pre>
 *
 * <p><b>If a {@code select} expression is parsed:</b>
 * <pre>
 * qualifier == 'size' and parameter is 'max=yyy' and/or 'min=xxx' => setBySize(xxx,yyy)
 *   If unspecified, min == 0 and max == Integer.MAX_VALUE
 * qualifier == 'album'                                              => setByAlbum('parameter')</pre>
 *
 * <p><b>If a {@code tagSelector} or {@code labelSelector} expression is parsed:</b>
 * <pre>
 * qualifier == 'leader'       => setAttribute(Attribute.LEADER)
 * qualifier == 'intersection' => setAttribute(Attribute.INTERSECTION)
 * qualifier == 'union'        => setAttribute(Attribute.UNION)</pre>
 * <pre>
 *
 * All the methods that consume arguments from the arg linked list observe the following contract:
 *   * Each method consumes (removes) elements only from the front of the args list.
 *   * Each method consumes exactly all element belonging to the construct is is parsing
 *     (not more, not less).
 *   * If a method removes too many elements, it must put them back in their original order
 *     before exiting.
 *     (This  is required since in at least one case, the number of parameters can vary.  Therefore
 *     the parse routine cannot know it has consumed all it should until it gets an element not belonging
 *     to it.)
 */

public class ArgumentParser
  {
    private final String              dbPath;
    //private       Action              action;
    private       GroupSelector       groupSelector;
    private       GroupLeaderSelector groupLeaderSelector;
    private       Attribute           tagSelector;
    private       Attribute           labelSelector;

    private       Action.Type          action;

/**
 * Parses command-line arguments to configure an action for the digikamTools library.
 * Stores parsed qualifiers and parameters for easy access by the GroupNormalizer class.
 * @param args Command-line arguments, as obtained from main().
 */
    public ArgumentParser(String[] args)
      {
        LinkedList<String> argll = new LinkedList<>(Arrays.asList(args));

        System.out.println("args: "+ argll);

        if ( argll.size()<3)
          {
            throw new IllegalArgumentException("Usage: dbPath action [qualifier] [parameters...]");
          }
        dbPath = argll.pop();

        if (argll.isEmpty())
          throw new IllegalArgumentException("Missing action");

        while (!argll.isEmpty())
          { System.out.println("argll: "+ argll);
            action = parseAction(argll.pop());
            switch (action)
              {
                case SELECT:
//                  if (groupSelector != null)
//                    throw new IllegalArgumentException("Multiple select expressions not allowed");
                  parseSelectArgs(argll);
                  break;
                case GROUP_LEADER_SELECTOR:
                  if (groupLeaderSelector != null)
                    throw new IllegalArgumentException("Multiple groupLeaderSelector expressions not allowed");
                  parseGroupLeaderSelector(argll);
                  break;
                case TAG_SELECTOR:
                  if (tagSelector != null)
                    throw new IllegalArgumentException("Multiple tagSelector expressions not allowed");
                  this.tagSelector = parseAttributeSelector(argll);
                  break;
                case LABEL_SELECTOR:
                  if (labelSelector != null)
                    throw new IllegalArgumentException("Multiple labelSelector expressions not allowed");
                  this.labelSelector = parseAttributeSelector(argll);
                  break;
                default:
                    throw new IllegalArgumentException("Invalid action: " + action);
              }

          }
      }
    private Action.Type parseAction(String actionStr)
      {
        if (actionStr.startsWith("sel"))
          return Action.Type.SELECT;
        if (actionStr.startsWith("gro"))
          return Action.Type.GROUP_LEADER_SELECTOR;
        if (actionStr.startsWith("tag"))
          return Action.Type.TAG_SELECTOR;
        if (actionStr.startsWith("lab"))
          return Action.Type.LABEL_SELECTOR;
        throw new IllegalArgumentException("Invalid action: " + actionStr);
      }

    /**
     * parse select expression arguments
     * Contract: on entry to this method, first item on the list is a qualifier, e.g. size or album
     * on exit from this method, first item on list is the one immediately after
     * the select expression, if there is one; if there is not the list is empty.
     *
     * @param argll Iterator into the command-line arguments.
     */
    private void parseSelectArgs(LinkedList<String> argll)
      {
        RangeInt minMax  = defaultSizeRange;
        int      minimum = 0;
        int      maximum = Integer.MAX_VALUE;

        String  album       = null;
        String  currentItem;
        currentItem = argll.pop();
        if (currentItem == null)
          throw new IllegalArgumentException("Did not find any qualifiers for 'select' clause");
        while (currentItem.startsWith("siz") || currentItem.startsWith("alb"))
        { // loop initialization puts us on the first qualifier, size or album
          if (currentItem.startsWith("siz") && !argll.isEmpty()) // size qualifier has 1 or 2
            { // process one or two size parameters.
              // this is the only place where we don't know in advance how many arguments we have,
              // and we must read ahead until hit a non-size parameter. Then we will have to push
              // back the non-size parameter so the next parsing routine can deal with it.
              currentItem = null; // consumed
              int argCount = 0;
              currentItem = argll.pop();
              while (currentItem.contains("="))
              { if (argCount > 2)
                  throw new IllegalArgumentException("Invalid number of size parameters");
                String[] parts = currentItem.split("=");
                currentItem = null; //consumed
                if (parts.length != 2)
                  throw new IllegalArgumentException("Invalid size parameter");
                int value = Integer.parseInt(parts[1]);
                if (parts[0].startsWith("min"))
                  minimum = value;
                else
                if (parts[0].startsWith("max"))
                  maximum = value;
                else
                  throw new IllegalArgumentException("expecting either min or max in size parameter: "+parts[0]);
                argCount++;
               if (argll.isEmpty())
                 break;
                //look for another min/max term.
                currentItem = argll.pop(); //this is where we might overshoot
              } // end of look for xxx=nnn loop
              minMax = new RangeInt(minimum, maximum);
              if (argCount <1)
                throw new IllegalArgumentException("Invalid number of size parameters");
              if (currentItem != null) //push back current item it isnt part of size/album syntax
                { System.out.println("pushing back "+currentItem);
                  argll.push(currentItem);
                }
              //else {throw new IllegalArgumentException("tried to push null currentItem");}
            } // end of size processing
          else
          if (currentItem.startsWith("alb"))
              { // process an album path parameter
                currentItem = null;//consumed
                if (!argll.isEmpty())
                  { album = argll.pop();
                  }
                else
                  { throw new IllegalArgumentException("Missing album path parameter");
                  }
              }
          if (argll.isEmpty())
            break;
        }//end of parse select loop

        if (currentItem != null)
          { System.out.println("pushing back "+currentItem);
            argll.push(currentItem);// push unused item back on LL
          }
        else
          { currentItem = argll.pop();
          }
       //else {throw new RuntimeException("tried to push null currentItem");}
        groupSelector = new GroupSelector(minMax,album); // save what we found
       }

    private void parseGroupLeaderSelector(LinkedList<String> argll)
      {
        this.groupLeaderSelector = new GroupLeaderSelector();
        if (argll.isEmpty())
          throw new IllegalArgumentException("Missing qualifier for groupLeaderSelector");
        String qualifier = argll.pop();

        if (argll.isEmpty())
          throw new IllegalArgumentException("Missing parameter for " + qualifier);
        String parameter = argll.pop();

        if (qualifier.startsWith("age"))
        {
          if (parameter.startsWith("old"))
          {
            groupLeaderSelector.setByAge(GroupLeaderSelector.MIN_MAX.MAX);
          }
          else if (parameter.startsWith("new"))
          {
            groupLeaderSelector.setByAge(GroupLeaderSelector.MIN_MAX.MIN);
          }
          else
          {
            throw new IllegalArgumentException("Invalid parameter for age: " + parameter);
          }
        }
        else if (qualifier.startsWith("siz"))
        {
          if (parameter.startsWith("lar"))
          {
            groupLeaderSelector.setBySize(GroupLeaderSelector.MIN_MAX.MAX);
          }
          else if (parameter.startsWith("sma"))
          {
            groupLeaderSelector.setBySize(GroupLeaderSelector.MIN_MAX.MIN);
          }
          else
          {
            throw new IllegalArgumentException("Invalid parameter for size: " + parameter);
          }
        }
        else if (qualifier.startsWith("ext"))
        {
          groupLeaderSelector.setExtensionPrecedence(parameter);
        }
        else
        {
          throw new IllegalArgumentException("Invalid qualifier for groupLeaderSelector: " + qualifier);
        }
      }

    private Attribute parseAttributeSelector(LinkedList<String> argll)
      {
        if (argll.isEmpty())
          throw new IllegalArgumentException("Missing qualifier for attribute selector");
        String            qualifier         = argll.pop();
        Attribute  attributeSelector;

        if (qualifier.startsWith("lea"))
        { attributeSelector= Attribute.LEADER;
        }
        else if (qualifier.startsWith("int"))
        { attributeSelector=Attribute.INTERSECTION;
        }
        else if (qualifier.startsWith("uni"))
        { attributeSelector=Attribute.UNION;
        }
        else
        { throw new IllegalArgumentException("Invalid qualifier for attribute selector: " + qualifier);
        }
        return attributeSelector;
      }

    // Getters
    @SuppressWarnings ("unused")
    String getDbPath()
      {
        return dbPath;
      }

    Action.Type getAction()
      {
        return action;
      }

    GroupSelector getGroupSelector()
      {
        return groupSelector;
      }

    GroupLeaderSelector getGroupLeaderSelector()
      {
        return groupLeaderSelector;
      }

    Attribute getTagSelector()
      { return tagSelector;
      }

    Attribute getLabelSelector()
      {
        return labelSelector;
      }
  }
