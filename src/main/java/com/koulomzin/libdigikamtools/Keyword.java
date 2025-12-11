package com.koulomzin.libdigikamtools;

public enum Keyword
  {
    AGE_LEADER_SELECTOR("age", "age"),
    ALBUM_FILTER("album", "alb"),
    COUNT_GROUPS("count", "cou"),
    /** Selects Leader by extension precedence */
    EXTENSION_LEADER_SELECTOR("extension", "ext"),
    /** A tag/label unification criterion indicating tags/labels for group are intersection
     * of all group member tags/labels */
    INTERSECTION_UNIFIER("intersection", "int"),
    /** Holds Label unification criteria */
    LABELS_UNIFIED_BY("labelsunifiedby", "lab"), //leader, intersection, union
    /** Leader Unifica
     * tion criterion selects the largest image file to be leader */
    LARGEST_LEADER_SELECTOR("largest", "lar"),
    /** holds criteria for leader selection */
    LEADER_SELECTED_BY("leaderelectedby", "lea"), // extension, age, size
    /** Tag unification criterion make all images have leader's tags */
    LEADER_TAG_UNIFIER("leadertags", "lea"), //todo: not unique

    LIST_GROUPS("listGroups","lis"),//
    /** qualifier for filtering groups by maximum size */
    MAX(              "maximum",          "max"),
    /** qualifier for filtering groups by minimum size */
    MIN(              "minimum",          "min"),
    /** A leader selection criterio which picks the newest image file to be leader */
    NEWEST_LEADER_SELECTOR("newest", "new"),
    /** Action selector causes a NO-OP */
   // NONE(             "none",             "non"),
    /** A leader selection criterio which picks the oldest image file to be leader */
    OLDEST_LEADER_SELECTOR(           "oldest",           "old"),
    /** Begins a selection criterion */
    SELECT(           "select",           "sel"),
    SIZE_GROUP_SELECTOR("size","siz"),
    /** Criterion indicates size is used group leader */
    SIZE_LEADER_SELECTOR("size", "siz"),
    /** A leader selection criterio which picks the smallest image file to be leader */
    SMALLEST_LEADER_SELECTOR("smallest", "sma"),
   /** Introduces tag unification criteria */
    TAGS_UNIFIED_BY(  "tagsunifiedby",    "tag"), //leader, intersection, union
    /** A tag unification criterion indicating tags for group are union of all group member tags */
    UNION_UNIFIER("union", "uni");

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
