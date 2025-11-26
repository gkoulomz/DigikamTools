package com.koulomzin.libdigikamtools;

public enum Keyword
  {
    AGE(              "age",            "age"),
    ALBUM(            "album",          "alb"),
    COUNT(            "count",          "cou"),
    EXTENSION(        "extension",        "ext"),
    INTERSECTION(     "intersection",     "int"),
    LABELS_UNIFIED_BY("labelsunifiedby", "lab"), //leader, intersection, union
    LARGEST(          "largest",          "lar"),
    LEADER_SELECTED_BY("leaderelectedby", "lea"), // extension, age, size
    LEADER_TAGS(      "leadertags",       "lea"), //todo: not unique
    MAX(              "maximum",          "max"),
    MIN(              "minimum",          "min"),
    NEWEST(           "newest",           "new"),
    NONE(             "none",             "non"),
    OLDEST(           "oldest",           "old"),
    SELECT(           "select",           "sel"),
    SIZE(             "size",             "siz"),
    SMALLEST(         "smallest",         "sma"),
    TAGS_UNIFIED_BY(  "tagsunifiedby",    "tag"), //leader, intersection, union
    UNION(            "union",            "uni");

    //    boolean matches(Keyword text)
    //      { return matches(text.keywordText);
    //      }
    boolean matches(String value)
      {
        if (value == null || value.isEmpty())
          throw new IllegalArgumentException("expected " + keywordText + "  is null or empty");
        String lcValue = value.toLowerCase();
        return (lcValue.startsWith(uniquePrefix));
      }
    final String keywordText, uniquePrefix;
    Keyword(String keywordText, String uniquePrefix)
      {
        this.keywordText = keywordText.toLowerCase();
        this.uniquePrefix = uniquePrefix.toLowerCase();
      }
  }
