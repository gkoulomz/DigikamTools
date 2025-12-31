/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

import java.util.Arrays;

/**
 * This class contains all input required by {@link GroupNormalizer} and dictates its behaviour.
 * For example, {@link RecursiveParser} parses a command line, converts it to a {@link ParsedArguments} instance,
 * and passes that instance to {@link GroupNormalizer}.
 *
 */
public class ParsedArguments
  {
    private final String[]                            args;
    private       RecursiveParser.SelectGroupsClause  selectClause = null;
    private final RecursiveParser.ActionClause        actionClause;

    private final String                              dbPath;

    ParsedArguments(RecursiveParser recursiveParser, String[] args)
      {
        this.args = args;
        recursiveParser.argll = new Argll(args);
        dbPath = recursiveParser.argll.consume();

        if (recursiveParser.argll.matchesFirst(Keyword.SELECT))
          selectClause =  recursiveParser.new SelectGroupsClause();

        actionClause =  recursiveParser.new ActionClause();

      }

    // the rest are basically convenience methods to extract info from the
    // abstract tree contained in ParsedArguments
     RecursiveParser.SelectGroupsClause getSelectClause() {return selectClause;}
     RecursiveParser.ActionClause getActionClause() {return actionClause;}
    String getDbPath() {return dbPath;}

    // some convenience methods:
    RangeInt getSizeRange()
      {
        RangeInt range = null;
        if (selectClause != null && selectClause.getSizeClause() != null)
          range = new RangeInt(selectClause.getSizeClause().min,
                               selectClause.getSizeClause().max);
        return range;
      }
    public String getAlbum()
      {
        String album = null;
        if (selectClause != null && selectClause.getAlbumClause() != null)
          album = selectClause.getAlbumClause().getPath();
        return album;
      }

    public Keyword getLeaderSelector()
      { Keyword keyword = null;

        if (actionClause != null
            && actionClause.getLeaderSelectedClause() != null)
          { RecursiveParser.LeaderSelectedByClause
              leaderSelClause = actionClause.getLeaderSelectedClause();
            if (leaderSelClause.getByAgeClause() != null)
              return leaderSelClause.getByAgeClause().getByAge();
            if (leaderSelClause.getBySizeClause() != null)
              return leaderSelClause.getBySizeClause().getBySize();
            if (leaderSelClause.getByExtClause() != null)
              return leaderSelClause.getByExtClause().keyword;
            //todo: issue with the getByExtClause is that we still need to get the extension....
          }
        //noinspection ConstantValue
        return keyword; //null
      }

    String getExtensions()
      {
        String extensions = null;
        if (getLeaderSelector() == Keyword.LEADER_SELECTOR_BY_EXTENSION)
          {
            extensions = actionClause.getLeaderSelectedClause().getByExtClause().getExtensions();
          }
        return extensions;
      }

    Keyword getTagsUnifyBy()
      {
        Keyword keyword = null;
        if (actionClause != null
            && actionClause.getTagsUnifiedByClause() != null)
          { RecursiveParser.TagsUnifiedByClause unifyClause = actionClause.getTagsUnifiedByClause();
            keyword = unifyClause.getUnifiedBy();
          }
        return keyword;
      }

    Keyword getRatingsUnifyBy()
      {
        Keyword keyword = null;
        if (actionClause != null
            && actionClause.getRatingsUnifiedByClause() != null)
          { RecursiveParser.RatingsUnifiedByClause unifyClause = actionClause.getRatingsUnifiedByClause();
            if (unifyClause.getUnifiedBy() != null)
              return unifyClause.getUnifiedBy();
          }
        //noinspection ConstantValue
        return keyword; //null
      }

    Keyword getLabelUnifyBy()
      {
        Keyword keyword = null;
        if (actionClause != null
            && actionClause.getLabelsUnifiedByClause() != null)
          { RecursiveParser.LabelsUnifiedByClause unifyClause = actionClause.getLabelsUnifiedByClause();
            if (unifyClause.getUnifiedBy() != null)
              return unifyClause.getUnifiedBy();
          }
        //noinspection ConstantValue
        return keyword; //null
      }
    public String toString()
      {
        return "ParsedArguments: " + Arrays.toString(args) + " evaluates to:\n"
               + "ParsedArguments:[dbPath='" + dbPath + "'"
               + ",  [" + selectClause
               + "] , [" + actionClause
               + "]]";
      }
  }
