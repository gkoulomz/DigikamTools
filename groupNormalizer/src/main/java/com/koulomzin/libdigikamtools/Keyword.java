/*
 * Copyright (c) 2025.  George Koulomzin
 * This source code is licensed under the MIT license found in the
 * LICENSE file in the root directory of this source tree.
 *
 */

package com.koulomzin.libdigikamtools;

public enum Keyword
  { COUNT_GROUPS("count", "cou"),
    GROUP_SELECTOR_BY_ALBUM("album", "alb"),
    GROUP_SELECTOR_BY_SIZE("size", "siz"),
    GROUP_SELECTOR_BY_SIZE_MAX("maximum", "max"), // qualifier for filtering groups by maximum size */
    GROUP_SELECTOR_BY_SIZE_MIN("minimum", "min"), /** qualifier for filtering groups by minimum size */
    LABELS_UNIFIED_BY("labelsunifiedby", "lab"), //leader, intersection, union /** Holds Label unification criteria */
    LEADER_SELECTED_BY("leaderelectedby", "lea"), // extension, age, size
    LEADER_SELECTOR_BY_AGE("age", "age"),
    LEADER_SELECTOR_BY_AGE_NEWEST("newest", "new"),  // A leader selection criterio which picks the newest image file to be leader */
    LEADER_SELECTOR_BY_AGE_OLDEST("oldest", "old"), // A leader selection criterio which picks the oldest image file to be leader */
    LEADER_SELECTOR_BY_EXTENSION("extension", "ext"), // Selects Leader by extension precedence *//** A tag/label unification criterion indicating tags/labels for group are intersection  of all group member tags/labels */
    LEADER_SELECTOR_BY_SIZE("size", "siz"),// Criterion indicates size is used group leader */
    LEADER_SELECTOR_BY_SIZE_LARGEST("largest", "lar"),// Leader Unifica      * tion criterion selects the largest image file to be leader *//** holds criteria for leader selection */
    LEADER_SELECTOR_BY_SIZE_SMALLEST("smallest", "sma"),// A leader selection criterio which picks the smallest image file to be leader */
    LIST_GROUPS("listGroups","lis"),//
    MARK_MODIFIED("markModified","mar"),
    RATINGS_MIXED("ratingsMixed","rat"),
    RATINGS_UNIFIED_BY("ratingsUnifiedby","rat"),
    RATINGS_UNIFIED_BY_HIGHEST("highest", "hig"),
    RATINGS_UNIFIED_BY_LEADER("leaderRating", "lea"), /** Tag unification criterion make all images have leader's tags */
    RATINGS_UNIFIED_BY_LOWEST("lowest", "low"),
    SELECT(           "select",           "sel"),/** Begins a selection criterion */
    TAGS_MIXED("tagsMixed","tag"),
    TAGS_UNIFIED_BY(  "tagsunifiedby",    "tag"), //leader, intersection, union /** Introduces tag unification criteria */
    TAG_UNIFIED_BY_INTERSECTION("intersection", "int"),
    TAGS_UNIFIED_BY_LEADER("leader","lead"),
    TAGS_UNIFIED_BY_UNION("union", "uni"),    /** A tag unification criterion indicating tags for group are union of all group member tags */
    WHERE("where","whe");
    //    boolean matches(Keyword text)
    //      { return matches(text.keywordText);
    //      }
    boolean matches(String value)
      {
        if (value == null || value.isEmpty())
          throw new IllegalArgumentException("expected " + text + "  is null or empty");
        String lcValue = value.toLowerCase();
        return (lcValue.startsWith(prefix));
      }
    final String text, prefix;
    Keyword(String keywordText, String uniquePrefix)
      {
        this.text = keywordText.toLowerCase();
        this.prefix = uniquePrefix.toLowerCase();
      }
  }
