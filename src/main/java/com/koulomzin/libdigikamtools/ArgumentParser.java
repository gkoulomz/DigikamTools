package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/**
 * Parses command-line arguments to configure an action for the digikamTools library.
 * <p>
 * <h3>Command-line Structure</h3>
 * The arguments are expected to follow the general form:
 * <pre>{@code 'dbPath' 'action' [qualifier] [parameters...]}</pre>
 *
 * <h3>Argument Details</h3>
 * <ul>
 *     <li><b>{@code dbPath}</b>: The required path to a database file.</li>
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
 *     abbreviations are allowed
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
 */
public class ArgumentParser
  {
    private final String              dbPath;
    private final Action              action;
    private       GroupSelector       groupSelector;
    private       GroupLeaderSelector groupLeaderSelector;
    private       AttributeSelector   tagSelector;
    private       AttributeSelector   labelSelector;


    public enum Action
      {
        SELECT, // SELECT means we are going to operate on a sub-set images in the db.
        //        Specifically, we will restrict our attention to groups within a certain size range
        //        or under a certain album in the album tree.
        //
        GROUP_LEADER_SELECTOR,  // GROUP_LEADER_SELECTOR means we will select a (new) group
        // leader for a group
        TAG_SELECTOR,  // TAG_SELECTOR means we will be making all the tags of the group the same.
        LABEL_SELECTOR // LABEL_SELECTOR means we will be making all the labels of the group the
        // same.
      }

    public ArgumentParser(String[] args)
      {
        if (args == null || args.length < 2)
        {
          throw new IllegalArgumentException("Usage: dbPath action [qualifier] [parameters...]");
        }

        List<String>     argList  = Arrays.asList(args);
        Iterator<String> iterator = argList.stream().map(String::toLowerCase).iterator();
        this.dbPath = iterator.next();
        this.action = parseAction(iterator.next()); //action consumed; pointing set to next 
        // element (i.e. i++)

        switch (action)
        {
          case SELECT:
            parseSelect(iterator);
            break;
          case GROUP_LEADER_SELECTOR:
            parseGroupLeaderSelector(iterator);
            break;
          case TAG_SELECTOR:
            this.tagSelector = parseAttributeSelector(iterator);
            break;
          case LABEL_SELECTOR:
            this.labelSelector = parseAttributeSelector(iterator);
            break;
        }
      }

    private Action parseAction(String actionStr)
      {
        if (actionStr.startsWith("sel"))
          return Action.SELECT;
        if (actionStr.startsWith("gro"))
          return Action.GROUP_LEADER_SELECTOR;
        if (actionStr.startsWith("tag"))
          return Action.TAG_SELECTOR;
        if (actionStr.startsWith("lab"))
          return Action.LABEL_SELECTOR;
        throw new IllegalArgumentException("Invalid action: " + actionStr);
      }

    /**
     * parse select expression.
     * Contract: on entry to this method, iterator cursor is pointing at "select".
     * on exit from this method, iterator is positioned on the first element after
     * the select expression.
     *
     * @param iterator Iterator into the command-line arguments.
     */
    private void parseSelect(Iterator<String> iterator)
      {
        Integer min         = null;
        Integer max         = null;
        String  album       = null;
        String  currentItem = null;
        //on entry, interator sitting on qualifier == select
        for (currentItem = iterator.next();
             currentItem.equals("size") || currentItem.equals("album");
             currentItem = iterator.next())
        { // loop initialization puts us on the first qualifier, size or album
          if (currentItem.equals("size") && iterator.hasNext()) // size qualifier has 1 or 2 
          // parameters
          {
            int argCount = 0;
            //while (iterator.hasNext()) // look for arguments for size
            for (currentItem = iterator.next(); //consumes first argument
                 currentItem.contains("="); //todo: could add && argcount <2
                 currentItem = iterator.next())
            { // loop initialization starts us on the first argument for size
              if (currentItem.contains("="))//todo: this may not be necessary
              {
                if (argCount > 2)
                  throw new IllegalArgumentException("Invalid number of size parameters");
                String[] parts = currentItem.split("=");
                if (parts.length != 2)
                  throw new IllegalArgumentException("Invalid size parameter");
                if (parts[0].equals("min"))
                  min = Integer.parseInt(parts[1]);
                if (parts[0].equals("max"))
                  max = Integer.parseInt(parts[1]);
                argCount++;
                if (argCount == 2)
                  break; //prevents consumption of additional tokens by argument loop
              }
              else  // not an argument for size//todo: this may not be necessary
              // cursor is on the next item, which should not be a size arg.
              {
                if (argCount < 1)
                  throw new IllegalArgumentException("Invalid number of size parameters");
                break; //prevents consumption of additional tokens by argument loop
              }
              if (!iterator.hasNext())
                break;
              // loop implicitly does iterator.next() when gets to end brace.
            } // end of look for arguments loop;
          }
          if (currentItem.equals("album"))
          {
            if (iterator.hasNext())
            {
              album = iterator.next();
            }
            else
            {
              throw new IllegalArgumentException("Missing album path");
            }
          }
          if (!iterator.hasNext())
            break;
        }//end of parse select loop

        this.groupSelector = new GroupSelector(min, max, album);
      }

    private void parseGroupLeaderSelector(Iterator<String> iterator)
      {
        this.groupLeaderSelector = new GroupLeaderSelector();
        if (!iterator.hasNext())
          throw new IllegalArgumentException("Missing qualifier for groupLeaderSelector");
        String qualifier = iterator.next();

        if (!iterator.hasNext())
          throw new IllegalArgumentException("Missing parameter for " + qualifier);
        String parameter = iterator.next();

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
        else if (qualifier.startsWith("size"))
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
          groupLeaderSelector.setByExtension(parameter);
        }
        else
        {
          throw new IllegalArgumentException("Invalid qualifier for groupLeaderSelector: " + qualifier);
        }
      }

    private AttributeSelector parseAttributeSelector(Iterator<String> iterator)
      {
        if (!iterator.hasNext())
          throw new IllegalArgumentException("Missing qualifier for attribute selector");
        String            qualifier         = iterator.next();
        AttributeSelector attributeSelector = new AttributeSelector();

        if (qualifier.startsWith("lea"))
        {
          attributeSelector.setAttribute(Attribute.LEADER);
        }
        else if (qualifier.startsWith("int"))
        {
          attributeSelector.setAttribute(Attribute.INTERSECTION);
        }
        else if (qualifier.startsWith("uni"))
        {
          attributeSelector.setAttribute(Attribute.UNION);
        }
        else
        {
          throw new IllegalArgumentException("Invalid qualifier for attribute selector: " + qualifier);
        }
        return attributeSelector;
      }

    // Getters
    @SuppressWarnings ("unused")
    String getDbPath()
      {
        return dbPath;
      }

    Action getAction()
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

    AttributeSelector getTagSelector()
      {
        return tagSelector;
      }

    AttributeSelector getLabelSelector()
      {
        return labelSelector;
      }
  }
