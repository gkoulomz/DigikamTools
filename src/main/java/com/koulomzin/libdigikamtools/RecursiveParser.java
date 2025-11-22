package com.koulomzin.libdigikamtools;

import java.security.Key;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.Locale;

public class RecursiveParser
  {
    enum Keyword
      {
        SELECT(           "select",       "sel"),
        SET_LEADERS_BY(   "setleadersby", "set"), // extension, age, size
        UNIFIY_TAGS_BY(   "unifiytagsby", "uni"),//leader, intersection, union
        LABELS_UNIFIED_BY("labelsunifiedby","lab"),//leader, intersection, union
        SIZE(       "size",     "siz"),
        MIN(        "minimum",  "min"),
        MAX(        "maximum",  "max"),
        OLDEST(     "oldest",   "old"),
        SMALLEST(   "smallest", "sma"),
        LARGEST(    "largest",  "lar"),
        NEWEST(     "newest",   "new"),
        COUNT(      "count",    "cou"),
        AGE(        "age",      "age"),
        EXTENSION(  "extension","ext"),
        LEADER_TAGS("leadertags","lea"),
        ALBUM(      "album",      "alb");

        boolean matches(String value)
          { if (value == null || value.isEmpty())
              throw new IllegalArgumentException("expected "+keywordText+"  is null or empty");
            String lcValue = value.toLowerCase();
            return (lcValue.startsWith(uniquePrefix));
          }
        String keywordText;
        String uniquePrefix;
        Keyword(String keywordText,String uniquePrefix)
          {
            this.keywordText = keywordText;
            this.uniquePrefix = uniquePrefix;
          }
      }
    LinkedList<String> consumed = new LinkedList<>();
    /**
     * remove one item from arll and adds it to the consumed list.
     * @throws IllegalArgumentException if argll is empty
     */
    private String consume1()
      { String item = null;
        consumed.add(item = argll.removeFirst());
        return item;
      }


    LinkedList<String> argll = null;
    class Command
      {
        SelectClause selectClause;
        ActionClause actionClause;
        String dbPath = null;

        Command(String[] args)
          { argll =  new LinkedList<>(Arrays.asList(args));
            dbPath = consume1();
            selectClause = new SelectClause();
            actionClause = new ActionClause();
          }
        SelectClause getSelectClause() { return selectClause; }
        ActionClause getActionClause() { return actionClause; }
        String getDbPath() { return dbPath; }
      }
    class ActionClause
      {

      }
    class SelectClause
      {
        SizeClause sizeClause;
        AlbumClause albumClause;
        /**
         * on entry, "select" is first in argll.  following it can be 'size' or 'album'.
         * consumes 'select' and 'size' or 'album'
         */
        SelectClause()
          {if (argll.isEmpty()) throw new IllegalArgumentException("contract violation: select not next in args");
           if (!Keyword.SELECT.matches(argll.getFirst()))
             throw new IllegalArgumentException("Expecting 'select' but got '"+argll.getFirst()+"'");
           consume1(); //consumes select
           if (argll.isEmpty()) throw new IllegalArgumentException("Select clause has no arguments");
           //we don't know the order they come in, but this will cover all cases:
           if (Keyword.SIZE.matches(argll.getFirst()))
             { sizeClause = new SizeClause();}
           if (!argll.isEmpty() && Keyword.ALBUM.matches(argll.getFirst()))
             {  albumClause = new AlbumClause();}
           if (!argll.isEmpty() && Keyword.SIZE.matches(argll.getFirst()))
                  { if (sizeClause != null) throw new IllegalArgumentException("only one size clause is allowed");
                    sizeClause = new SizeClause();
                  }
          }

            //consume should put consumed args on a list, so can show parse position



          }

    class AlbumClause
      { String path=null;
        AlbumClause()
          { if (argll.isEmpty() || !Keyword.ALBUM.matches(argll.getFirst()))
              throw new IllegalArgumentException("Contract violation:  'album' should be first in argll");
            consume1(); //consumes album
            if (argll.isEmpty()) throw new IllegalArgumentException("Album clause has no arguments");
            path = consume1(); //consumes path
          }
      }
    class SizeClause
      { int min;
        int max;
        /** Expects 'size' to be first in argll. can be followed by min=nnn or max=nnn in any order.
         *
         */
        SizeClause()
          { if (argll.isEmpty() || !Keyword.SIZE.matches(argll.getFirst()))
              throw new IllegalArgumentException("Contract Violation: size should be first on argll");
            consume1(); //consumes size
            if (argll.isEmpty()) throw new IllegalArgumentException("Size clause has no arguments");
            // since there may be one or 2, this trick will get them all since they are distinguished by
            // the prefix Min or Max
            if (Keyword.MIN.matches(argll.getFirst()))
              { String[] parts = argll.getFirst().split("=");
                min=Integer.parseInt(parts[1]);
                consume1();
              }
            if (Keyword.MAX.matches(argll.getFirst()))
              { String[] parts = argll.getFirst().split("=");
                max=Integer.parseInt(parts[1]);
                consume1();
              }
            //this one could overwrite the first.  Tough shit.
            if (Keyword.MIN.matches(argll.getFirst()))
              { String[] parts = argll.getFirst().split("=");
                min=Integer.parseInt(parts[1]);
                consume1();
              }
          }
      }

  }
