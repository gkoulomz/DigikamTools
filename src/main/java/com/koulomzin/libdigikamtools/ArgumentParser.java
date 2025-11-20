package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.LinkedList;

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
 *                 <b>{@code select}</b>: Has one or both of the following qualifiers:
 *                 <ul>
 *                     <li>{@code size}: Has 1 or 2 parameters of the form {@code min=xxx} or
 *                     {@code max=yyy}.
 *                         If unspecified, {@code min} defaults to 0 and {@code max} defaults to
 *                         {@code Integer.MAX_VALUE}.</li>
 *                     <li>{@code album}: Has a single string parameter which is a path to a
 *                     directory.</li>
 *                 </ul>
 *             </li>
 *             <li>
 *                 <b>{@code groupLeaderSelector}</b>: Has one of the following qualifiers:
 *                 <ul>
 *                     <li>{@code age}: With parameter {@code oldest} or {@code newest}.</li>
 *                     <li>{@code size}: With parameter {@code largest} or {@code smallest}.</li>
 *                     <li>{@code extension}: With a single string parameter containing a
 *                     comma-separated list of file extensions.</li>
 *                 </ul>
 *             </li>
 *             <li><b>{@code tagSelector}</b>: Has one of three qualifiers: {@code leader},
 *             {@code intersection}, or {@code union}.</li>
 *             <li><b>{@code labelSelector}</b>: Has one of three qualifiers: {@code leader},
 *             {@code intersection}, or {@code union}.</li>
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
          { action = parseAction(argll.pop());
            switch (action)
              { case SELECT:
                  if (groupSelector != null)
                    throw new IllegalArgumentException("Multiple select expressions not allowed");
                  parseSelect(argll);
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
     * parse select expression.
     * Contract: on entry to this method, iterator cursor is pointing at "select".
     * on exit from this method, iterator is positioned on the first element after
     * the select expression.
     *
     * @param argll Iterator into the command-line arguments.
     */
    private void parseSelect(LinkedList<String> argll)
      {
        Integer min         = null;
        Integer max         = null;
        String  album       = null;
        String  currentItem;
        //on entry, interator sitting on qualifier == select
        //the loop will overshoot, so will have to restore the LL
        currentItem = argll.pop();
        while ( currentItem.startsWith("siz") || currentItem.startsWith("alb"))
        { // loop initialization puts us on the first qualifier, size or album
          if (currentItem.startsWith("siz") && !argll.isEmpty()) // size qualifier has 1 or 2
            { // process one or two size parameters.
              int argCount = 0;
              currentItem = argll.pop();
              while (currentItem.contains("="))
              { if (argCount > 2)
                  throw new IllegalArgumentException("Invalid number of size parameters");
                String[] parts = currentItem.split("=");
                if (parts.length != 2)
                  throw new IllegalArgumentException("Invalid size parameter");
                int value = Integer.parseInt(parts[1]);
                if (parts[0].startsWith("min"))
                  min = value;
                else
                if (parts[0].startsWith("max"))
                  max = value;
                else
                  throw new IllegalArgumentException("expecting either min or max in size parameter: "+parts[0]);
                argCount++;

               if (!argll.isEmpty())
                  currentItem = argll.pop(); //this is where we overshoot
                else
                  break;
              } // end of look for arguments loop;
              if (argCount <1)
                throw new IllegalArgumentException("Invalid number of size parameters");
            }
          if (currentItem.startsWith("alb"))
              { // process an album path parameter
                if (!argll.isEmpty())
                  { album = argll.pop();
                  }
                else
                  { throw new IllegalArgumentException("Missing album path parameter");
                  }
              }
          if (argll.isEmpty())
            break;

          currentItem = argll.pop();
        }//end of parse select loop
        groupSelector = new GroupSelector(min, max,album); // save what we found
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
