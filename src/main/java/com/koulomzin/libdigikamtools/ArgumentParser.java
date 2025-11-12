package com.koulomzin.libdigikamtools;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/**
 * This class parses command line arguments which have the form:
 *  'dbPath' 'action' 'qualifier' {parameter...}
 *  where
 * 'dbPath' must be a string containing a path to a database file.
 * 'action' must be one of: 'select'  'groupLeaderSelector' 'tagSelector' 'labelSelector' .
 * 'groupLeaderSelector' must have one of the three qualifiers: 'age', 'size', 'extension'
 *    where 'age' must have one of the two parameters: 'oldest' 'newest'
 *    where 'size' must have one of the two parameters: 'largest' 'smallest'
 *    where 'extension' must have one string parameter containing a comma separated list of file extensions.
 * 'select' must have 1 or 2 of the qualifiers: 'size', 'album'.
 *    where 'size' must have 1 or 2 parameters of the form: 'max=yyy' or 'min=xxx' where xxx and yyy are
 *    numbers, and xxx <= yyy .
 *    where 'album' must have a single string parameter which is a path to a directory.
 * 'tagSelector' must have 1 of 3 the qualifiers: 'leader' 'intersection' 'union'
 * 'labelSelector' must have 1 of 3 the qualifiers: 'leader' 'intersection' 'union'
 *
 * All cases where a action, qualifier, or parameter are a constant expression (e.g. 'tagSelector')
 * abbreviations (formed by entering just the first characters of the constant, e.g. 'tag') are allowed.
 *
 * Lower and Upper case are do not matter.  Everything is reduced to lower case..
 *
 * All cases where an element which must be present but is not, an error shall be reported and the
 * program will terminate.
 *
 * If a 'groupLeaderSelector' expression is successfully parsed, the values it found will be used
 * to populate a 'GroupLeaderSelector' object:
 *    qualifier == 'age' and parameter == 'oldest'    => setByAge(GroupLeaderSelector.MIN_MAX.MAX)
 *    qualifier == 'age' and parameter == 'newest'    => setByAge(GroupLeaderSelector.MIN_MAX.MIN)
 *    qualifier == 'size' and parameter == 'largest'  => setBySize(GroupLeaderSelector.MIN_MAX.MAX)
 *    qualifier == 'size' and parameter == 'smallest'  => setBySize(GroupLeaderSelector.MIN_MAX.MIN)
 *    qualifier == 'extension'                        => setByExtension('parameter')
 *
 *
 * if a 'select' expression is successfully parsed, the values it found will be used
 * to populate a 'GroupSelector' object.
 *    qualifier == 'size' and parameter is 'max=yyy' and/or 'min=xxx'    => setBySize(xxx,yyy)
 *      If unspecified, min == 0 and max == Integer.MAX_VALUE
 *    qualifier == 'album'                                               => setByAlbum('parameter')
 *
 * if a 'tagSelector' expression is successfully parsed, the values it found will be used
 * to populate a 'attributeSelector' object.
 *    qualifier == 'leader'       => setAttribute(Attribute.LEADER)
 *    qualifier == 'intersection' => setAttribute(Attribute.INTERSECTION)
 *    qualifier == 'union'        => setAttribute(Attribute.UNION)
 *
 * if a 'labelSelector' expression is successfully parsed, the values it found will be used
 * to populate a 'attributeSelector' object.
 *    qualifier == 'leader'       => setAttribute(Attribute.LEADER)
 *    qualifier == 'intersection' => setAttribute(Attribute.INTERSECTION)
 *    qualifier == 'union'        => setAttribute(Attribute.UNION)
 *  */
public class ArgumentParser
  {
    private final String dbPath;
    private final Action action;
    private GroupSelector groupSelector;
    private GroupLeaderSelector groupLeaderSelector;
    private AttributeSelector tagSelector;
    private AttributeSelector labelSelector;

    public enum Action {
        SELECT, GROUP_LEADER_SELECTOR, TAG_SELECTOR, LABEL_SELECTOR
    }

    public ArgumentParser(String[] args) {
        if (args == null || args.length < 2) {
            throw new IllegalArgumentException("Usage: dbPath action [qualifier] [parameters...]");
        }

        List<String> argList = Arrays.asList(args);
        Iterator<String> iterator = argList.stream().map(String::toLowerCase).iterator();
        this.dbPath = iterator.next();
        this.action = parseAction(iterator.next()); //action consumed; pointing set to next element (i.e. i++)

        switch (action) {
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

    private Action parseAction(String actionStr) {
        if (actionStr.startsWith("sel")) return Action.SELECT;
        if (actionStr.startsWith("gro")) return Action.GROUP_LEADER_SELECTOR;
        if (actionStr.startsWith("tag")) return Action.TAG_SELECTOR;
        if (actionStr.startsWith("lab")) return Action.LABEL_SELECTOR;
        throw new IllegalArgumentException("Invalid action: " + actionStr);
    }

    /**
     * parse select expression.
     * Contract: on entry to this method, iterator cursor is pointing at "select".
     *           on exit from this method, iterator is positioned on the first element after
     *           the select expression.
     * @param iterator
     */
    private void parseSelect(Iterator<String> iterator) {
        Integer min = null;
        Integer max = null;
        String album = null;
        String currentItem = null;
        //on entry, interator sitting on qualifier == select
        for (currentItem=iterator.next();
             currentItem.equals("size") || currentItem.equals("album") ;
             currentItem = iterator.next() )
          { // loop initialization puts us on the first qualifier, size or album
            if (currentItem.equals("size") && iterator.hasNext()) // size qualifier has 1 or 2 parameters
              { int argCount = 0;
                //while (iterator.hasNext()) // look for arguments for size
                for (currentItem=iterator.next(); //consumes first argument
                     currentItem.contains("="); //todo: could add && argcount <2
                     currentItem=iterator.next())
                  { // loop initialization starts us on the first argument for size
                     if (currentItem.contains("="))//todo: this may not be necessary
                      { if (argCount > 2)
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
                      { if (argCount < 1)
                          throw new IllegalArgumentException("Invalid number of size parameters");
                        break; //prevents consumption of additional tokens by argument loop
                      }
                    if (!iterator.hasNext()) break;
                  // loop implicitly does iterator.next() when gets to end brace.
                  } // end of look for arguments loop;
              }
              if (currentItem.equals("album"))
                  { if (iterator.hasNext())
                    { album = iterator.next();
                    }
                   else
                    { throw new IllegalArgumentException("Missing album path");
                    }
                  }
            if (!iterator.hasNext()) break;
        }//end of parse select loop

        this.groupSelector = new GroupSelector(min, max, album);
    }

    private void parseGroupLeaderSelector(Iterator<String> iterator) {
        this.groupLeaderSelector = new GroupLeaderSelector();
        if (!iterator.hasNext()) throw new IllegalArgumentException("Missing qualifier for groupLeaderSelector");
        String qualifier = iterator.next();

        if (!iterator.hasNext()) throw new IllegalArgumentException("Missing parameter for " + qualifier);
        String parameter = iterator.next();

        if (qualifier.startsWith("age")) {
            if (parameter.startsWith("old")) {
                groupLeaderSelector.setByAge(GroupLeaderSelector.MIN_MAX.MAX);
            } else if (parameter.startsWith("new")) {
                groupLeaderSelector.setByAge(GroupLeaderSelector.MIN_MAX.MIN);
            } else {
                throw new IllegalArgumentException("Invalid parameter for age: " + parameter);
            }
        } else if (qualifier.startsWith("size")) {
            if (parameter.startsWith("lar")) {
                groupLeaderSelector.setBySize(GroupLeaderSelector.MIN_MAX.MAX);
            } else if (parameter.startsWith("sma")) {
                groupLeaderSelector.setBySize(GroupLeaderSelector.MIN_MAX.MIN);
            } else {
                throw new IllegalArgumentException("Invalid parameter for size: " + parameter);
            }
        } else if (qualifier.startsWith("ext")) {
            groupLeaderSelector.setByExtension(parameter);
        } else {
            throw new IllegalArgumentException("Invalid qualifier for groupLeaderSelector: " + qualifier);
        }
    }

    private AttributeSelector parseAttributeSelector(Iterator<String> iterator) {
        if (!iterator.hasNext()) throw new IllegalArgumentException("Missing qualifier for attribute selector");
        String qualifier = iterator.next();
        AttributeSelector attributeSelector = new AttributeSelector();

        if (qualifier.startsWith("lea")) {
            attributeSelector.setAttribute(Attribute.LEADER);
        } else if (qualifier.startsWith("int")) {
            attributeSelector.setAttribute(Attribute.INTERSECTION);
        } else if (qualifier.startsWith("uni")) {
            attributeSelector.setAttribute(Attribute.UNION);
        } else {
            throw new IllegalArgumentException("Invalid qualifier for attribute selector: " + qualifier);
        }
        return attributeSelector;
    }

    // Getters
    public String getDbPath() {
        return dbPath;
    }

    public Action getAction() {
        return action;
    }

    public GroupSelector getGroupSelector() {
        return groupSelector;
    }

    public GroupLeaderSelector getGroupLeaderSelector() {
        return groupLeaderSelector;
    }

    public AttributeSelector getTagSelector() {
        return tagSelector;
    }

    public AttributeSelector getLabelSelector() {
        return labelSelector;
    }
}
